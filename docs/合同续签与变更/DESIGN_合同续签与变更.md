# 合同续签与变更管理 — 设计方案

## 一、现状分析

### 1.1 已有能力

| 能力 | 现状 | 复用度 |
|------|------|--------|
| 合同新签 CRUD | 完善（DRAFT→PENDING→ACTIVE→EXPIRED/TERMINATED） | 100% 复用 |
| 审批工作流 | 二级审批（招商经理→总经理），含降级机制 | 100% 复用 |
| 分段配置 | 多分段租金、递增、免租、费用项 | 续签复用，变更部分复用 |
| 月度费用分解 | 自然年/合同年模式，行内编辑 | 续签复用，变更需重算 |
| 收付计划 | 按期汇总，逾期管理 | 续签复用，变更需重算 |
| 通知系统 | 异步事件驱动，模板化 | 直接复用 |
| 打印模板 | hiprint 动态模板 + 静态模板混合 | 直接复用 |

### 1.2 现有合同状态机

```
DRAFT → PENDING → ACTIVE → EXPIRED / TERMINATED
         ↓ (驳回/撤回)
        DRAFT
```

### 1.3 需要新增的能力

- 合同续签（基于原合同创建新合同，原合同归档）
- 合同变更（修改生效合同的部分条款，保留历史快照）
- 历史版本追溯（合同链路 + 版本快照）
- 差异对比（原合同 vs 续签/变更内容可视化对比）

---

## 二、核心设计思路

### 2.1 续签 vs 变更的本质区别

| 维度 | 续签 (Renewal) | 变更 (Amendment) |
|------|---------------|-----------------|
| 触发对象 | 到期/即将到期合同 | 履约中(ACTIVE)合同 |
| 结果 | 生成**新合同**，原合同归档 | 更新**原合同**部分条款 |
| 影响范围 | 全量（新租期、新租金、新费用） | 局部（仅变更字段生效） |
| 费用处理 | 全量重新生成 | 从变更生效日起重算 |
| 原合同 | 状态变为 ARCHIVED，只读 | 保留在位，但存历史快照 |
| 合同编号 | 新编号（XQ-原编号-序号） | 编号不变，版本号+1 |

### 2.2 合同链路模型

```
┌──────────────┐     ┌──────────────┐     ┌──────────────┐
│  新签合同     │────→│  续签合同 1   │────→│  续签合同 2   │
│  HT-001 v1   │     │  XQ-001-01   │     │  XQ-001-02   │
│  ARCHIVED    │     │  ARCHIVED    │     │  ACTIVE      │
└──────┬───────┘     └──────┬───────┘     └──────────────┘
       │                    │
  ┌────┴────┐          ┌────┴────┐
  │变更快照v1│          │变更快照v1│
  │(初始存档)│          │(初始存档)│
  └─────────┘          └─────────┘
```

- **root_contract_id**：链路首节点（始终指向第一份合同）
- **parent_contract_id**：直接前序合同（续签时指向原合同）
- **version**：变更版本号（每次变更+1）

---

## 三、数据库设计

### 3.1 merchant_contract 表新增字段

```sql
ALTER TABLE merchant_contract
  ADD COLUMN contract_type VARCHAR(20) NOT NULL DEFAULT 'NEW'
    COMMENT '合同类型: NEW-新签, RENEWAL-续签',
  ADD COLUMN parent_contract_id BIGINT DEFAULT NULL
    COMMENT '原合同ID(续签时指向被续签的合同)',
  ADD COLUMN root_contract_id BIGINT DEFAULT NULL
    COMMENT '根合同ID(合同链路首节点，新签时=自身ID)',
  ADD COLUMN version INT NOT NULL DEFAULT 1
    COMMENT '合同版本号(每次变更+1)';

-- 合同状态枚举新增: ARCHIVED
-- DRAFT / PENDING / ACTIVE / EXPIRED / TERMINATED / ARCHIVED
```

### 3.2 新建 contract_amendment 表（变更申请表）

```sql
CREATE TABLE contract_amendment (
  id                  BIGINT       NOT NULL COMMENT '主键',
  amendment_no        VARCHAR(50)  NOT NULL COMMENT '变更编号(BG-原合同号-序号)',
  contract_id         BIGINT       NOT NULL COMMENT '目标合同ID',
  contract_no         VARCHAR(50)           COMMENT '合同编号(冗余)',

  -- 变更类型
  amendment_type      VARCHAR(30)  NOT NULL COMMENT '变更类型: RENT-租金, RATE-扣率, TERM-租期, FEE-费用, COMPREHENSIVE-综合',
  reason              TEXT                  COMMENT '变更原因',
  effective_date      DATE                  COMMENT '变更生效日期',

  -- 变更数据（JSON）
  before_snapshot     MEDIUMTEXT   NOT NULL COMMENT '变更前合同完整快照(JSON)',
  after_data          MEDIUMTEXT   NOT NULL COMMENT '变更后数据(JSON，仅含变更字段)',
  change_fields       VARCHAR(500)          COMMENT '变更字段列表(逗号分隔)',
  change_summary      TEXT                  COMMENT '变更摘要(系统自动生成)',

  -- 审批状态
  status              VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PENDING/APPROVED/REJECTED',
  approval_instance_id BIGINT               COMMENT '工作流实例ID',

  -- 应用记录
  applied_time        DATETIME              COMMENT '变更应用时间(审批通过后写入)',
  applied_by          VARCHAR(50)           COMMENT '应用人',

  -- 审计字段
  create_by           VARCHAR(50),
  create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by           VARCHAR(50),
  update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted             TINYINT      NOT NULL DEFAULT 0,

  PRIMARY KEY (id),
  INDEX idx_contract_id (contract_id),
  INDEX idx_amendment_no (amendment_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同变更申请表';
```

### 3.3 新建 contract_history 表（历史快照表）

```sql
CREATE TABLE contract_history (
  id                  BIGINT       NOT NULL COMMENT '主键',
  contract_id         BIGINT       NOT NULL COMMENT '合同ID',
  version             INT          NOT NULL COMMENT '版本号',
  action_type         VARCHAR(20)  NOT NULL COMMENT '操作类型: INITIAL-初始存档, AMENDMENT-变更存档, RENEWAL-续签存档',
  action_ref_id       BIGINT                COMMENT '关联记录ID(变更申请ID或续签合同ID)',

  -- 快照数据
  snapshot_json       MEDIUMTEXT   NOT NULL COMMENT '完整合同数据JSON快照(含分段、费用等)',
  change_summary      TEXT                  COMMENT '变更摘要',

  -- 审计
  operator            VARCHAR(50)           COMMENT '操作人',
  create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (id),
  INDEX idx_contract_id (contract_id),
  INDEX idx_contract_version (contract_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同历史版本表';
```

---

## 四、后端 API 设计

### 4.1 续签接口

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| POST | `/merchant/contract/renew/{contractId}` | merchant:contract:add | 发起续签（创建续签合同草稿） |
| GET | `/merchant/contract/renewal-compare/{newId}` | merchant:contract:query | 获取续签对比数据 |
| GET | `/merchant/contract/chain/{contractId}` | merchant:contract:query | 查询合同链路 |

**续签创建逻辑**：
```
1. 校验原合同状态 = ACTIVE 或 EXPIRED
2. 校验无进行中的续签草稿
3. 复制原合同全量数据 → 新合同
   - contract_type = 'RENEWAL'
   - parent_contract_id = 原合同ID
   - root_contract_id = 原合同的root_contract_id
   - contract_status = DRAFT
   - 编号 = XQ-原编号-序号
   - 清空审批相关字段
   - contractStart = 原合同contractEnd + 1天（默认，可编辑）
4. 复制分段配置（调整日期）
5. 返回新合同详情（进入编辑模式）
```

**续签审批通过回调**：
```
1. 新合同 → ACTIVE
2. 原合同 → ARCHIVED（新增状态）
3. 保存原合同历史快照（action_type=RENEWAL）
4. 为新合同生成月度费用和收付计划
5. 发送通知
```

### 4.2 变更接口

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| POST | `/merchant/contract/amendment/create/{contractId}` | merchant:contract:edit | 创建变更申请 |
| PUT | `/merchant/contract/amendment/update` | merchant:contract:edit | 修改变更申请 |
| GET | `/merchant/contract/amendment/{amendmentId}` | merchant:contract:query | 获取变更详情 |
| GET | `/merchant/contract/amendment/list/{contractId}` | merchant:contract:query | 合同的变更记录列表 |
| POST | `/merchant/contract/amendment/submit/{amendmentId}` | merchant:contract:status | 提交变更审批 |
| DELETE | `/merchant/contract/amendment/{amendmentId}` | merchant:contract:delete | 删除变更草稿 |

**变更创建逻辑**：
```
1. 校验合同状态 = ACTIVE
2. 校验无进行中的变更申请（DRAFT/PENDING）
3. 生成变更编号: BG-原合同号-序号
4. 保存当前合同完整快照 → before_snapshot
5. 初始化 after_data = 空（等待用户编辑变更内容）
6. status = DRAFT
```

**变更可修改字段（白名单）**：
```
standardRent       - 标准租金
commissionRate     - 扣率
guaranteedAmount   - 保底金额
managementFee      - 物业管理费
promotionFund      - 推广基金
contractEnd        - 合同到期日（租期延长/缩短）
annualIncreaseRate - 年递增率
increaseCycle      - 递增周期
paymentMethod      - 付款方式
specialTerms       - 特殊条款
```

**变更审批通过回调**：
```
1. 保存历史快照（action_type=AMENDMENT, version=当前版本）
2. 将 after_data 中的字段更新到合同主表
3. 合同 version += 1
4. 变更申请 status → APPROVED, applied_time = now
5. 从 effective_date 起重新生成月度费用（保留之前已确认的费用）
6. 重新生成收付计划
7. 发送通知
```

### 4.3 历史追溯接口

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | `/merchant/contract/history/{contractId}` | merchant:contract:query | 合同历史版本列表 |
| GET | `/merchant/contract/history/detail/{historyId}` | merchant:contract:query | 历史版本详情（只读快照） |
| GET | `/merchant/contract/history/compare/{historyId}` | merchant:contract:query | 与当前版本的差异对比 |

---

## 五、前端 UI 设计

### 5.1 合同列表页改造

```
┌─────────────────────────────────────────────────────────┐
│ 搜索栏: [关键字] [状态 ▾] [合同类型 ▾] [搜索] [重置]   │
│                                    ↑ 新增: NEW/RENEWAL  │
├─────────────────────────────────────────────────────────┤
│ 合同编号 │ 商户 │ 铺位 │ 类型  │ 版本 │ 状态    │ 操作  │
│ HT-001   │ 张三 │ A101 │ 新签  │ v3   │ ACTIVE  │ ···  │
│ XQ-001-01│ 张三 │ A101 │ 续签  │ v1   │ ARCHIVED│ 查看  │
├─────────────────────────────────────────────────────────┤
│ 操作列:                                                │
│  ACTIVE  → [查看] [编辑] [续签] [变更] [历史]          │
│  DRAFT   → [查看] [编辑] [删除] [提交审批]             │
│  ARCHIVED→ [查看] [历史]                                │
│  EXPIRED → [查看] [续签] [历史]                         │
└─────────────────────────────────────────────────────────┘
```

- 「类型」列：新签 / 续签（带标签区分）
- 「版本」列：v1 / v2 / v3（变更次数）
- 新增操作按钮：续签、变更、历史

### 5.2 续签表单页

复用现有合同表单组件，顶部增加对比横幅：

```
┌─────────────────────────────────────────────────────────┐
│ 📋 续签合同  ← 原合同: HT-001 (张三商户 / A101铺位)    │
├─────────────────────────────────────────────────────────┤
│ ⚡ 核心条款变更对比                          [折叠/展开] │
│ ┌───────────────┬──────────┬──────────┬──────┐         │
│ │ 条款          │ 原合同    │ 续签合同  │ 变化 │         │
│ ├───────────────┼──────────┼──────────┼──────┤         │
│ │ 合同期限      │ 2024-2026│ 2026-2028│  --  │         │
│ │ 标准租金      │ ¥10,000  │ ¥12,000  │ +20% │         │
│ │ 管理费        │ ¥2,000   │ ¥2,000   │  --  │         │
│ │ 年递增率      │ 5%       │ 8%       │ +3%  │         │
│ └───────────────┴──────────┴──────────┴──────┘         │
├─────────────────────────────────────────────────────────┤
│ [基本信息] [分段配置] [月度费用] [收付计划] [条款] [审批] │
│  (复用现有 Tab 组件，数据已从原合同回填)                 │
└─────────────────────────────────────────────────────────┘
```

### 5.3 变更申请页

新建轻量级页面，仅展示可变更字段：

```
┌─────────────────────────────────────────────────────────┐
│ 📝 合同变更申请  合同: HT-001 v2 (张三 / A101)         │
├─────────────────────────────────────────────────────────┤
│ 变更类型: [租金调整 ▾]    生效日期: [2026-04-01 📅]     │
│ 变更原因: [________________________________]             │
├─────────────────────────────────────────────────────────┤
│ ⚡ 条款修改 (仅显示可变更字段，左=原值，右=新值)         │
│ ┌─────────────────┬────────────────┬────────────────┐  │
│ │ 字段            │ 原值 (只读)     │ 新值 (可编辑)   │  │
│ ├─────────────────┼────────────────┼────────────────┤  │
│ │ 标准租金(元/月)  │ 10,000.00      │ [12,000.00  ]  │  │
│ │ 扣率(%)         │ 5.00           │ [5.00       ]  │  │
│ │ 保底金额(元)     │ 8,000.00       │ [8,000.00   ]  │  │
│ │ 物业管理费(元/月) │ 2,000.00       │ [2,500.00   ]  │  │
│ │ 推广基金(元/月)  │ 500.00         │ [500.00     ]  │  │
│ │ 合同到期日       │ 2026-12-31     │ [2027-06-30 ]  │  │
│ │ 年递增率(%)      │ 5.00           │ [5.00       ]  │  │
│ │ 付款方式         │ 月付           │ [季付 ▾    ]   │  │
│ │ 特殊条款         │ (原条款内容...) │ [可编辑     ]  │  │
│ └─────────────────┴────────────────┴────────────────┘  │
│                                                        │
│ 变化标记: 修改过的行高亮显示，自动计算变化幅度            │
├─────────────────────────────────────────────────────────┤
│               [保存草稿]  [提交审批]  [取消]             │
└─────────────────────────────────────────────────────────┘
```

### 5.4 历史追溯页

在合同详情内新增「历史版本」Tab：

```
┌─────────────────────────────────────────────────────────┐
│ [基本信息] [分段] [月度费用] [收付计划] [条款] [历史版本] │
├─────────────────────────────────────────────────────────┤
│ 合同链路时间线                                          │
│                                                        │
│ ●─── HT-001 v1 (新签) 2024-01-01                      │
│ │    状态: ARCHIVED                                    │
│ │                                                      │
│ ├─── HT-001 v2 (变更) 2024-06-15                      │
│ │    租金 ¥10,000 → ¥12,000  [查看快照] [对比]         │
│ │                                                      │
│ ├─── HT-001 v3 (变更) 2025-01-01                      │
│ │    扣率 5% → 6%            [查看快照] [对比]         │
│ │                                                      │
│ ●─── XQ-001-01 v1 (续签) 2026-01-01                   │
│      状态: ACTIVE   当前                               │
│                                                        │
│ [查看快照] → 弹窗：只读展示该版本完整合同数据           │
│ [对比]    → 弹窗：左右对比两个版本的差异               │
└─────────────────────────────────────────────────────────┘
```

---

## 六、文件清单与任务分解

### 6.1 后端新增/修改文件

| 文件 | 类型 | 说明 |
|------|------|------|
| `sql/45_contract_renewal_amendment.sql` | 新增 | 建表+字段变更SQL |
| `entity/ContractAmendment.java` | 新增 | 变更申请实体 |
| `mapper/ContractAmendmentMapper.java` + `.xml` | 新增 | 变更Mapper |
| `mapper/ContractHistoryMapper.java` + `.xml` | 新增 | 历史快照Mapper |
| `entity/ContractHistory.java` | 新增 | 历史快照实体 |
| `service/IContractAmendmentService.java` + `impl` | 新增 | 变更业务逻辑 |
| `service/IContractHistoryService.java` + `impl` | 新增 | 历史快照逻辑 |
| `controller/ContractAmendmentController.java` | 新增 | 变更API |
| `vo/ContractCompareVO.java` | 新增 | 对比数据VO |
| `vo/ContractChainVO.java` | 新增 | 合同链路VO |
| `entity/MerchantContract.java` | **修改** | 新增4个字段 |
| `mapper/MerchantContractMapper.java` + `.xml` | **修改** | 新增续签/链路查询 |
| `service/impl/MerchantContractServiceImpl.java` | **修改** | 新增续签逻辑 |
| `controller/MerchantContractController.java` | **修改** | 新增续签/历史接口 |
| `service/impl/ContractApprovalServiceImpl.java` | **修改** | 续签审批回调 |
| `workflow/handler/ContractWorkflowCallback.java` | **修改** | 续签工作流回调 |

### 6.2 前端新增/修改文件

| 文件 | 类型 | 说明 |
|------|------|------|
| `api/merchant/contractAmendment.js` | 新增 | 变更API |
| `views/merchant/contract/components/RenewalCompare.vue` | 新增 | 续签对比横幅 |
| `views/merchant/contract/components/AmendmentForm.vue` | 新增 | 变更申请表单 |
| `views/merchant/contract/components/ContractHistory.vue` | 新增 | 历史版本时间线 |
| `views/merchant/contract/components/HistorySnapshot.vue` | 新增 | 历史快照只读弹窗 |
| `views/merchant/contract/components/VersionCompare.vue` | 新增 | 版本对比弹窗 |
| `views/merchant/contract/components/DataTable.vue` | **修改** | 列表增加类型/版本列、操作按钮 |
| `views/merchant/contract/index.vue` | **修改** | 集成续签/变更/历史入口 |
| `locales/zh-CN/merchant.js` | **修改** | 新增i18n key |
| `locales/en-US/merchant.js` | **修改** | 新增i18n key |

### 6.3 任务依赖图

```mermaid
graph TD
    T1[T1: 数据库建表+字段变更SQL] --> T3[T3: 后端实体+Mapper]
    T3 --> T4[T4: 续签Service+Controller]
    T3 --> T5[T5: 变更Service+Controller]
    T3 --> T6[T6: 历史快照Service+Controller]
    T4 --> T7[T7: 审批回调改造]
    T5 --> T7
    T6 --> T7
    T2[T2: 前端API层+i18n] --> T8[T8: 列表页改造]
    T7 --> T8
    T8 --> T9[T9: 续签表单+对比组件]
    T8 --> T10[T10: 变更申请表单]
    T8 --> T11[T11: 历史版本+快照+对比组件]
    T9 --> T12[T12: 集成测试+构建验证]
    T10 --> T12
    T11 --> T12
```

| 任务 | 内容 | 依赖 | 预估复杂度 |
|------|------|------|-----------|
| T1 | 建表SQL + ALTER语句 + 菜单权限 | 无 | 低 |
| T2 | 前端API层 + i18n keys | 无 | 低 |
| T3 | Entity/Mapper/XML（3个实体） | T1 | 中 |
| T4 | 续签Service + Controller + 编号生成 | T3 | 中 |
| T5 | 变更Service + Controller + 白名单 + 差异计算 | T3 | 高 |
| T6 | 历史快照Service + Controller + 快照序列化 | T3 | 中 |
| T7 | 审批回调改造（续签归档+变更应用+快照触发） | T4,T5,T6 | 高 |
| T8 | 列表页改造（类型列/版本列/操作按钮） | T2,T7 | 低 |
| T9 | 续签表单 + 对比横幅组件 | T8 | 中 |
| T10 | 变更申请表单（左右对比编辑） | T8 | 中 |
| T11 | 历史版本时间线 + 快照弹窗 + 对比弹窗 | T8 | 中 |
| T12 | 端到端测试 + Maven/Vite构建验证 | T9-T11 | 低 |

---

## 七、关键设计决策

### 7.1 快照策略：JSON 全量快照

**选择理由**：
- 合同字段多（40+），逐字段存历史版本表代价太大
- JSON 快照可完整还原任意历史时刻的合同状态
- 快照包含：合同主表字段 + 分段配置 + 费用项（一次性序列化）
- 查询只读展示时直接反序列化渲染，不需要复杂JOIN

**快照格式**：
```json
{
  "contract": { /* 合同主表全部字段 */ },
  "periods": [ /* 分段配置列表 */ ],
  "feeItems": [ /* 分段费用项列表 */ ]
}
```

### 7.2 变更生效策略：白名单 + 增量更新

- 仅允许修改预定义的白名单字段（防止非法篡改）
- `after_data` JSON 只存变更字段的新值（不存未变更字段）
- 审批通过后，逐字段更新到合同主表
- 从 `effective_date` 起重新生成未确认的月度费用和收付计划

### 7.3 费用重算策略

| 场景 | 策略 |
|------|------|
| 续签 | 全量重新生成（新合同、新分段、新费用） |
| 变更-租期延长 | 保留已有费用，追加新期间费用 |
| 变更-租金调整 | 保留 effective_date 前已确认费用，重算之后的 |
| 变更-扣率调整 | 同上，从生效日起重算 |

### 7.4 工作流复用

续签合同和变更申请均复用现有 `contract-approval` 工作流：
- 续签：`businessType = 'CONTRACT'`（与新签完全一致）
- 变更：`businessType = 'CONTRACT_AMENDMENT'`（新增流程定义，审批节点相同）

---

## 八、风险与缓解

| 风险 | 缓解措施 |
|------|---------|
| 快照JSON过大 | MEDIUMTEXT最大16MB，合同数据远小于此；列表接口不返回快照内容 |
| 费用重算影响已收款 | 变更重算仅针对 status=PENDING 的费用，已确认/已收款的不动 |
| 并发变更冲突 | 同一合同同时只允许一个 DRAFT/PENDING 的变更申请 |
| 续签与变更同时进行 | 有进行中的变更时不允许发起续签（反之亦然） |
| 旧数据兼容 | 现有合同 contract_type 默认 NEW，root_contract_id 默认 NULL（视同自身） |
