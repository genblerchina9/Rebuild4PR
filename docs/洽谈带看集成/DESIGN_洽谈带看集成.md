# 洽谈带看集成 - 设计方案

## 一、现状分析

### 1.1 当前数据库字段 (`merchant_negotiation`)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| merchant_id | bigint | 商户ID |
| brand_id / brand_name | bigint / varchar | 品牌 |
| asset_id | bigint | 关联铺位（单个） |
| task_id | bigint | 关联任务 |
| intention_id | bigint | 关联意向 |
| negotiation_date | datetime | 洽谈日期 |
| negotiation_type | varchar(20) | 洽谈方式 VISIT/PHONE/ONLINE |
| location | varchar(100) | 洽谈地点（纯文本） |
| participants | text | 参与人员 |
| negotiation_content | text | 洽谈内容 |
| merchant_requirements | text | 商户需求 |
| proposed_solution | text | 我方提议 |
| next_steps | text | 下一步计划 |
| result | varchar(20) | 结果 CONTINUE/NEGOTIATE/SIGN/TERMINATE |
| probability | int | 成功概率 |
| negotiator | varchar(50) | 负责人 |
| follow_up_date | date | 跟进日期 |
| status | tinyint | 状态 |
| remark | varchar(500) | 备注 |

### 1.2 当前表单布局

洽谈管理页 `index.vue` 内嵌的编辑弹窗：扁平单列表单，12 个字段一字排开，无分区。

工作台弹窗 `NegotiationFormDialog.vue`：精简版，8 个字段。

### 1.3 关键差距

| 用户需求 | 现有支持 | 差距 |
|----------|----------|------|
| 洽谈轮次（初次/二次/最终） | 无 | **需新增** |
| 地点类型（现场/会议室） | location 是纯文本 | **需新增 location_type** |
| 带看铺位（多选） | asset_id 单个关联 | **需新增 viewing_asset_ids** |
| 带看结果 | 无 | **需新增 viewing_result** |
| 商户现场评价 | 无 | **需新增 site_evaluation** |
| 带看备注 | 无 | **需新增 viewing_remark** |
| 我方报价 | proposed_solution（泛化） | **需新增 our_offer** |
| 分歧点 | 无 | **需新增 disputes** |
| 达成情况 | result（继续/签约/终止） | **需新增 agreement_status** |

---

## 二、方案设计

### 2.1 设计原则

1. **轻量集成**：在现有 `merchant_negotiation` 表上新增字段，不新建表
2. **带看可空**：带看信息区域为可选，非现场洽谈时隐藏
3. **分区表单**：表单分为 4 个区块，结构清晰
4. **向后兼容**：新字段全部 DEFAULT NULL，不影响存量数据

### 2.2 数据库变更

新增 9 个字段到 `merchant_negotiation` 表：

```sql
ALTER TABLE `merchant_negotiation`
  -- 洽谈轮次
  ADD COLUMN `negotiation_round` varchar(20) DEFAULT NULL COMMENT '洽谈轮次：FIRST初次/SECOND二次/FINAL最终' AFTER `negotiation_type`,

  -- 地点类型
  ADD COLUMN `location_type` varchar(20) DEFAULT NULL COMMENT '地点类型：ON_SITE现场/MEETING_ROOM会议室/OTHER其他' AFTER `location`,

  -- 带看信息
  ADD COLUMN `viewing_asset_ids` text DEFAULT NULL COMMENT '带看铺位ID列表（JSON数组）' AFTER `location_type`,
  ADD COLUMN `viewing_result` varchar(20) DEFAULT NULL COMMENT '带看结果：VERY_INTERESTED非常有意向/GENERAL一般/NOT_INTERESTED无意向' AFTER `viewing_asset_ids`,
  ADD COLUMN `site_evaluation` text DEFAULT NULL COMMENT '商户现场评价（位置、面积、工程条件）' AFTER `viewing_result`,
  ADD COLUMN `viewing_remark` varchar(500) DEFAULT NULL COMMENT '带看备注' AFTER `site_evaluation`,

  -- 核心洽谈内容
  ADD COLUMN `our_offer` text DEFAULT NULL COMMENT '我方报价' AFTER `proposed_solution`,
  ADD COLUMN `disputes` text DEFAULT NULL COMMENT '分歧点' AFTER `our_offer`,
  ADD COLUMN `agreement_status` varchar(20) DEFAULT NULL COMMENT '达成情况：NONE未达成/PRELIMINARY初步达成/FULL完全达成' AFTER `disputes`;
```

### 2.3 字段枚举值定义

| 字段 | 枚举值 | 中文 |
|------|--------|------|
| negotiation_round | FIRST / SECOND / FINAL | 初次 / 二次 / 最终 |
| location_type | ON_SITE / MEETING_ROOM / OTHER | 现场 / 会议室 / 其他 |
| viewing_result | VERY_INTERESTED / GENERAL / NOT_INTERESTED | 非常有意向 / 一般 / 无意向 |
| agreement_status | NONE / PRELIMINARY / FULL | 未达成 / 初步达成 / 完全达成 |

### 2.4 后端变更

**Entity (`MerchantNegotiation.java`)** — 新增 9 个字段：

```java
private String negotiationRound;    // 洽谈轮次
private String locationType;        // 地点类型
private String viewingAssetIds;     // 带看铺位ID列表（JSON数组）
private String viewingResult;       // 带看结果
private String siteEvaluation;      // 商户现场评价
private String viewingRemark;       // 带看备注
private String ourOffer;            // 我方报价
private String disputes;            // 分歧点
private String agreementStatus;     // 达成情况
```

**非数据库字段（查询回填）**：

```java
@TableField(exist = false)
private List<String> viewingAssetNames;  // 带看铺位名称列表（用于展示）
```

**Service 层** — 查询时自动回填 `viewingAssetNames`（根据 `viewingAssetIds` JSON 解析后批量查询铺位名称）。

**Controller / Mapper** — 无需变更，MyBatis-Plus 自动处理新字段。

### 2.5 前端变更

#### 2.5.1 表单分区设计

将弹窗宽度从 `700px` 调整为 `900px`，表单分为 4 个 section：

```
┌─────────────────────────────────────────────────┐
│  Section 1: 基本信息                              │
│  ┌──────────────────┬──────────────────┐         │
│  │ 商户 (必填)       │ 品牌             │         │
│  ├──────────────────┼──────────────────┤         │
│  │ 关联铺位(多选)    │ 洽谈方式(必填)    │         │
│  ├──────────────────┼──────────────────┤         │
│  │ 洽谈日期(必填)    │ 洽谈轮次         │         │
│  ├──────────────────┼──────────────────┤         │
│  │ 地点类型         │ 具体地点          │         │
│  ├──────────────────┼──────────────────┤         │
│  │ 负责人           │ 参与人员          │         │
│  └──────────────────┴──────────────────┘         │
│                                                   │
│  Section 2: 带看信息 (当洽谈方式=VISIT时显示)       │
│  ┌──────────────────┬──────────────────┐         │
│  │ 带看铺位(多选)    │ 带看结果         │         │
│  ├──────────────────┴──────────────────┤         │
│  │ 商户现场评价 (textarea 3行)          │         │
│  ├─────────────────────────────────────┤         │
│  │ 带看备注 (textarea 2行)             │         │
│  └─────────────────────────────────────┘         │
│                                                   │
│  Section 3: 洽谈核心内容                           │
│  ┌─────────────────────────────────────┐         │
│  │ 洽谈内容 (textarea 3行, 必填)        │         │
│  ├─────────────────────────────────────┤         │
│  │ 我方报价 (textarea 2行)             │         │
│  ├─────────────────────────────────────┤         │
│  │ 商户期望条件 (textarea 2行)          │         │
│  ├─────────────────────────────────────┤         │
│  │ 分歧点 (textarea 2行)               │         │
│  ├──────────────────┬──────────────────┐         │
│  │ 达成情况         │                   │         │
│  └──────────────────┴──────────────────┘         │
│                                                   │
│  Section 4: 结果与后续                            │
│  ┌──────────────────┬──────────────────┐         │
│  │ 洽谈结果(必填)    │ 成功概率         │         │
│  ├──────────────────┼──────────────────┤         │
│  │ 下次跟进时间      │                  │         │
│  ├──────────────────┴──────────────────┤         │
│  │ 下一步动作 (textarea 2行)            │         │
│  ├─────────────────────────────────────┤         │
│  │ 备注 (textarea 2行)                 │         │
│  └─────────────────────────────────────┘         │
│                                                   │
│                              [取消]  [确定]       │
└─────────────────────────────────────────────────┘
```

#### 2.5.2 带看信息区显隐逻辑

- **始终显示**：当 `negotiationType === 'VISIT'`（现场拜访）时
- **手动切换**：其他洽谈方式时，提供一个开关「本次洽谈包含带看」来控制显示
- 这样电话/线上洽谈偶尔也有带看场景

#### 2.5.3 列表页表格变更

在列表中新增一列「洽谈轮次」，用 tag 展示：

```vue
<el-table-column :label="t('...round')" width="90" align="center">
  <template #default="{ row }">
    <el-tag v-if="row.negotiationRound" size="small" :type="roundTagType(row.negotiationRound)">
      {{ getRoundLabel(row.negotiationRound) }}
    </el-tag>
    <span v-else>-</span>
  </template>
</el-table-column>
```

#### 2.5.4 详情弹窗变更

增加带看信息和核心洽谈内容展示区块，按分区展示。

#### 2.5.5 工作台弹窗 (`NegotiationFormDialog.vue`)

同步更新，增加带看信息区域（简化版：只加带看铺位+带看结果+带看备注 3 个字段）。

### 2.6 i18n 变更

在 `zh-CN/merchant.js` 和 `en-US/merchant.js` 的 negotiation 部分新增约 30 个翻译 key。

### 2.7 文件变更清单

| 序号 | 文件 | 变更类型 |
|------|------|----------|
| 1 | `database/sql/xxx_negotiation_viewing.sql` | 新增 SQL |
| 2 | `backend/.../Entity/MerchantNegotiation.java` | 修改：+9 字段 |
| 3 | `backend/.../service/impl/MerchantNegotiationServiceImpl.java` | 修改：回填带看铺位名 |
| 4 | `frontend/src/views/merchant/negotiation/index.vue` | 修改：表单分区+详情+列表 |
| 5 | `frontend/src/views/merchant/workbench/.../NegotiationFormDialog.vue` | 修改：增加带看区 |
| 6 | `frontend/src/views/merchant/workbench/.../NegotiationDetailDialog.vue` | 修改：展示带看区 |
| 7 | `frontend/src/locales/zh-CN/merchant.js` | 修改：+翻译 |
| 8 | `frontend/src/locales/en-US/merchant.js` | 修改：+翻译 |

---

## 三、影响评估

| 维度 | 评估 |
|------|------|
| 数据库 | 9 个新字段，全部 DEFAULT NULL，零影响存量数据 |
| 后端 | Entity 加字段即可，MyBatis-Plus 自动映射 |
| 前端 | 表单重构为分区布局，功能不变仅 UI 增强 |
| 兼容性 | 完全向后兼容，旧数据新字段为空正常显示 |

---

## 四、执行计划

| 步骤 | 任务 | 预估 |
|------|------|------|
| T1 | 执行 SQL 新增字段 | 1 min |
| T2 | 修改 Entity + Service 回填逻辑 | 10 min |
| T3 | 修改洽谈管理页 index.vue（表单+详情+列表） | 20 min |
| T4 | 修改工作台 NegotiationFormDialog.vue | 10 min |
| T5 | 修改工作台 NegotiationDetailDialog.vue | 5 min |
| T6 | 添加 i18n 翻译 | 5 min |
| T7 | 编译验证 | 3 min |
