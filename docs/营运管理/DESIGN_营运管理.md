# DESIGN - 营运管理工作台

## 一、整体架构

```mermaid
graph TB
    subgraph 前端 - Vue3 + Element Plus
        A1[开业筹备工作台<br/>/operation/renovation]
        A2[销售数据管理<br/>/operation/sales]
    end

    subgraph 后端 - Spring Boot
        B1[RenovationController<br/>改造]
        B2[SalesReportController<br/>新建 - 上报+审核统一]
    end

    subgraph 数据库
        C1[merchant_renovation<br/>改造]
        C2[merchant_sales_report<br/>新建]
    end

    subgraph 联动模块
        D1[merchant_contract<br/>回写opening_date]
        D2[asset_shop<br/>更新status]
    end

    A1 --> B1 --> C1
    A2 --> B2 --> C2
    B1 -->|开业确认| D1
    B1 -->|开业确认| D2
```

## 二、模块1：开业筹备管理（改造）

### 2.1 状态流设计

```mermaid
stateDiagram-v2
    [*] --> PENDING_ENTRY: 创建/合同生效
    PENDING_ENTRY --> RENOVATING: 核准进场
    RENOVATING --> PENDING_OPENING: 完工验收通过
    RENOVATING --> RENOVATING: 验收驳回(重新装修)
    PENDING_OPENING --> OPENED: 确认开业
    OPENED --> [*]
```

**状态定义**：

| 状态码 | 中文 | 可执行操作 |
|-------|------|-----------|
| PENDING_ENTRY | 待进场 | 编辑、核准进场、删除 |
| RENOVATING | 装修中 | 填写装修公司、上传图纸、完工验收申请 |
| PENDING_OPENING | 待开业 | 确认开业 |
| OPENED | 已开业 | 仅查看 |

**与现有状态映射**：

| 现有状态 | 新状态 | 说明 |
|---------|--------|------|
| APPLIED | PENDING_ENTRY | 待进场 |
| PERMITTED | _(合并)_ | 核准进场直接进入RENOVATING |
| IN_PROGRESS | RENOVATING | 装修中 |
| COMPLETED | _(合并)_ | 完工验收合为一步 |
| ACCEPTED | PENDING_OPENING | 验收通过→待开业 |
| REJECTED | _(回退)_ | 验收驳回→回到RENOVATING |
| _(新增)_ | OPENED | 已开业 |

### 2.2 数据库变更 (merchant_renovation)

**新增字段**：

| 字段 | 类型 | 说明 |
|------|------|------|
| renovation_manager | VARCHAR(64) | 装修负责人 |
| renovation_manager_phone | VARCHAR(32) | 装修负责人电话 |
| renovation_company | VARCHAR(128) | 装修公司名称 |
| opening_date | DATE | 实际开业日期 |
| opening_by | VARCHAR(64) | 开业确认人 |
| reject_reason | TEXT | 验收驳回原因（替代acceptance_remark的语义） |

**保留字段**（语义不变）：
- id, contract_id, shop_id, brand_id, merchant_id
- apply_date, planned_start_date, planned_end_date
- renovation_description, attachments
- permit_date → 改语义为"进场核准日期"（entry_date）
- permit_by → 改语义为"核准人"（entry_by）
- actual_start_date → 装修实际开始日期
- actual_end_date → 装修实际完工日期
- acceptance_date → 验收日期
- acceptance_by → 验收人
- acceptance_result → 验收结果 PASSED/FAILED
- status → 改为新状态值

**废弃字段**（status变更使其不再需要）：
- acceptance_remark → 用 reject_reason 替代

**数据迁移**：需要将现有数据的status值映射到新值：
- APPLIED → PENDING_ENTRY
- PERMITTED → RENOVATING（已核准的直接进入装修中）
- IN_PROGRESS → RENOVATING
- COMPLETED → PENDING_OPENING（已完工等同待开业）
- ACCEPTED → PENDING_OPENING
- REJECTED → RENOVATING（驳回回到装修中）

### 2.3 后端接口设计

**Controller: RenovationController** (`/api/operation/renovation`)

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | /page | operation:renovation:list | 分页查询（保留） |
| GET | /{id} | operation:renovation:query | 详情查询（保留） |
| POST | /create | operation:renovation:add | 创建记录（保留） |
| PUT | /update | operation:renovation:edit | 编辑（仅PENDING_ENTRY状态） |
| PUT | /{id}/entry | operation:renovation:edit | **核准进场**（PENDING_ENTRY→RENOVATING） |
| PUT | /{id}/complete-accept | operation:renovation:edit | **完工验收**（RENOVATING→PENDING_OPENING 或驳回） |
| PUT | /{id}/confirm-opening | operation:renovation:edit | **确认开业**（PENDING_OPENING→OPENED） |
| DELETE | /{id} | operation:renovation:remove | 删除（仅PENDING_ENTRY状态） |
| GET | /statistics | operation:renovation:list | 统计数据 |

**废弃接口**：
- PUT /{id}/permit → 替换为 /{id}/entry
- PUT /{id}/start → 合并到 entry
- PUT /{id}/complete → 合并到 complete-accept
- PUT /{id}/accept → 替换为 /{id}/complete-accept

**核准进场请求体**：
```json
{
  "renovationManager": "张三",
  "renovationManagerPhone": "13800138000",
  "plannedStartDate": "2026-03-01",
  "plannedEndDate": "2026-04-30"
}
```

**完工验收请求体**：
```json
{
  "result": "PASSED",          // PASSED or FAILED
  "rejectReason": "XX不合格",   // FAILED时必填
  "renovationCompany": "XX装修公司",  // 可选
  "actualEndDate": "2026-04-25"       // 可选
}
```

**确认开业请求体**：
```json
{
  "openingDate": "2026-05-01"
}
```

**开业联动逻辑**：
```java
// 1. 更新 merchant_contract.opening_date
contractMapper.updateOpeningDate(renovation.getContractId(), openingDate);

// 2. 更新 asset_shop.status（如适用）
shopMapper.updateStatus(renovation.getShopId(), "OPERATING");
```

### 2.4 前端改造设计

**保持当前页面路由** `/operation/renovation` 不变，重构内部实现。

**页面结构**：
```
┌─────────────────────────────────────────────────┐
│ 统计卡片：待进场 | 装修中 | 待开业 | 已开业       │
├─────────────────────────────────────────────────┤
│ 搜索栏：关键词 | 状态筛选 | 搜索 | 重置           │
├─────────────────────────────────────────────────┤
│ 操作按钮：+ 新增筹备                              │
├─────────────────────────────────────────────────┤
│ el-table 列表                                    │
│ 铺位 | 商户 | 品牌 | 合同号 | 装修负责人 | 状态 | 操作│
│ ──────────────────────────────────────────────── │
│ 操作：详情 | 更多（核准进场/完工验收/确认开业/编辑/删除）│
├─────────────────────────────────────────────────┤
│ 分页                                             │
└─────────────────────────────────────────────────┘
```

**弹窗改造**：
1. **新建/编辑弹窗**：增加"装修负责人"、"负责人电话"字段
2. **详情弹窗**：时间线改为4步（进场→装修→待开业→已开业）
3. **核准进场弹窗**（新增）：确认装修负责人+预计周期后核准
4. **完工验收弹窗**（改造）：保留通过/驳回，驳回需填原因
5. **确认开业弹窗**（新增）：填写实际开业日期后确认

---

## 三、模块2：销售上报与审核（新建）

### 3.1 数据库设计

**新建表**: `merchant_sales_report`

```sql
CREATE TABLE merchant_sales_report (
    id BIGINT NOT NULL COMMENT '主键ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',
    shop_id BIGINT NOT NULL COMMENT '铺位ID',
    contract_id BIGINT DEFAULT NULL COMMENT '合同ID',
    report_month VARCHAR(7) NOT NULL COMMENT '上报月份（格式：YYYY-MM）',
    sales_amount DECIMAL(14,2) NOT NULL COMMENT '销售金额',
    report_type VARCHAR(20) NOT NULL DEFAULT 'OPERATION_PROXY' COMMENT '上报方式：OPERATION_PROXY营运代报/MERCHANT_SELF商户自报',
    reported_by VARCHAR(64) DEFAULT NULL COMMENT '上报人',
    report_time DATETIME DEFAULT NULL COMMENT '上报时间',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING待审核/APPROVED已通过/REJECTED已驳回',
    reviewer VARCHAR(64) DEFAULT NULL COMMENT '审核人',
    review_time DATETIME DEFAULT NULL COMMENT '审核时间',
    reject_reason TEXT COMMENT '驳回原因',
    remark TEXT COMMENT '备注',
    status_flag TINYINT DEFAULT 1 COMMENT '启用状态：0停用 1正常',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_merchant_month (merchant_id, report_month, deleted) COMMENT '同一商户同一月份唯一',
    KEY idx_shop_id (shop_id),
    KEY idx_report_month (report_month),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户销售上报表';
```

**唯一约束**：`(merchant_id, report_month, deleted)` 保证同一商户同一月份只能有一条有效记录。

### 3.2 后端接口设计

**Controller: SalesReportController** (`/api/operation/sales-report`)

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | /page | operation:sales:list | 分页查询（通用，支持按状态筛选） |
| GET | /{id} | operation:sales:query | 详情 |
| POST | /submit | operation:sales:add | 提交上报（营运代报） |
| PUT | /update | operation:sales:edit | 修改上报（仅PENDING状态） |
| PUT | /{id}/withdraw | operation:sales:edit | 撤回上报（PENDING→删除或标记撤回） |
| PUT | /{id}/approve | operation:sales:audit | 审核通过 |
| PUT | /{id}/reject | operation:sales:audit | 审核驳回 |
| PUT | /batch-approve | operation:sales:audit | 批量通过 |
| GET | /export | operation:sales:export | Excel导出 |
| GET | /statistics | operation:sales:list | 统计概览 |

**提交上报请求体**：
```json
{
  "merchantId": "123",
  "shopId": "456",
  "contractId": "789",
  "reportMonth": "2026-02",
  "salesAmount": 158000.00,
  "remark": "备注（可选）"
}
```

**审核驳回请求体**：
```json
{
  "rejectReason": "金额与POS数据差异较大，请核实"
}
```

**批量通过请求体**：
```json
{
  "ids": ["id1", "id2", "id3"]
}
```

### 3.3 前端页面设计

**方案**：上报与审核合并为一个页面 `/operation/sales`（销售数据管理），通过权限控制操作按钮可见性。

**权限与操作对应**：
- `operation:sales:add` → 显示"代报上报"按钮 + 编辑/撤回操作
- `operation:sales:audit` → 显示"批量通过"按钮 + 通过/驳回操作
- `operation:sales:export` → 显示"导出Excel"按钮

```
┌─────────────────────────────────────────────────────────┐
│ 统计卡片：待审核 | 已通过 | 已驳回 | 本月未上报            │
├─────────────────────────────────────────────────────────┤
│ 搜索：商户名称 | 上报月份 | 审核状态 | 搜索 | 重置          │
├─────────────────────────────────────────────────────────┤
│ 工具栏左：+代报上报[add] | 批量通过[audit] | 导出[export]  │
│ 工具栏右：销售额合计 ¥xxx                                 │
├─────────────────────────────────────────────────────────┤
│ el-table（支持多选，仅PENDING行可选）                       │
│ ☐ | 商户 | 铺位 | 月份 | 金额 | 方式 | 上报人 | 时间 | 状态│
│ 操作：详情 | 编辑[add] | 撤回[add] | 通过[audit] | 驳回[audit]│
├─────────────────────────────────────────────────────────┤
│ 汇总条：当前页条数 / 总条数 | 页金额合计                    │
├─────────────────────────────────────────────────────────┤
│ 分页                                                     │
└─────────────────────────────────────────────────────────┘
```

**表格选型**：el-table（多选+后端导出，不需要vxe-table高级功能）

### 3.4 状态流

```mermaid
stateDiagram-v2
    [*] --> PENDING: 提交上报
    PENDING --> APPROVED: 审核通过
    PENDING --> REJECTED: 审核驳回
    PENDING --> [*]: 撤回
    REJECTED --> PENDING: 重新提交
    APPROVED --> [*]: 归档
```

---

## 四、权限设计

### 新增权限点

| 权限标识 | 说明 | 菜单层级 |
|---------|------|---------|
| operation:renovation:list | 开业筹备-查看 | 保留 |
| operation:renovation:query | 开业筹备-详情 | 保留 |
| operation:renovation:add | 开业筹备-新增 | 保留 |
| operation:renovation:edit | 开业筹备-编辑/操作 | 保留 |
| operation:renovation:remove | 开业筹备-删除 | 保留 |
| operation:sales:list | 销售上报-查看 | 新增 |
| operation:sales:query | 销售上报-详情 | 新增 |
| operation:sales:add | 销售上报-代报 | 新增 |
| operation:sales:edit | 销售上报-修改/撤回 | 新增 |
| operation:sales:audit | 销售审核-审核 | 新增 |
| operation:sales:export | 销售数据-导出 | 新增 |

### 菜单变更

| 操作 | 菜单项 | 路径 |
|------|-------|------|
| 重命名 | 装修管理 → 开业筹备 | /operation/renovation (路由不变) |
| 新增 | 销售数据管理 | /operation/sales |

---

## 五、i18n 设计

扩展 `operation.js` 语言包，新增 key 前缀：

| 前缀 | 模块 |
|------|------|
| `operation.renovation.*` | 开业筹备（改造已有key + 新增key） |
| `operation.sales.*` | 销售数据管理（上报+审核） |
