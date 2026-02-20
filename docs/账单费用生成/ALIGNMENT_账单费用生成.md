# ALIGNMENT - 账单费用生成功能

## 一、项目上下文分析

### 1.1 现有技术栈

| 层面 | 技术 | 版本 |
|------|------|------|
| 后端框架 | Spring Boot | 3.2 |
| ORM | MyBatis-Plus | 3.5.x |
| 前端框架 | Vue 3 + Vite | 3.4 |
| UI 组件 | Element Plus + VxeTable | Latest |
| 状态管理 | Pinia | Latest |
| 数据库 | MySQL | 8.x |

### 1.2 现有合同模块架构

```
MerchantContract (合同主表)
  ├── ContractPeriod (分段配置) [1:N]
  │   ├── ContractPeriodCommission (阶梯扣率) [1:N]
  │   ├── ContractFeeItem (费用项) [1:N]
  │   └── ContractFreePeriod (免租段) [1:N]
  │
  ├── ContractMonthlyFee (月度费用分解) [1:N]
  │   └── 按月按费用项展开，记录每月每项费用的原金额、实际金额、免租标记等
  │
  └── ContractPaymentPlan (应收应付计划) [1:N]
      └── 按期数汇总月度费用，形成应收账单
```

### 1.3 现有数据流

```
合同创建(草稿) → 分段配置 → 费用项设置 → 免租段设置
                                        ↓
                              [生成] 月度费用分解表
                                        ↓
                              [生成] 应收应付计划(账单)
                                        ↓
                              登记收款 → 逾期管理 → 滞纳金计算
```

---

## 二、现状详细分析

### 2.1 已实现的功能

#### 后端 Service 层 — 已实现

| 功能 | 类 | 方法 | 状态 |
|------|------|------|------|
| 月度费用生成 | ContractMonthlyFeeServiceImpl | generateMonthlyFee() | ✅ 已实现 |
| 月度费用查询 | ContractMonthlyFeeServiceImpl | getByContractId/getByPeriodId | ✅ 已实现 |
| 月度汇总 | ContractMonthlyFeeServiceImpl | getMonthlySummary() | ✅ 已实现 |
| 费用项汇总 | ContractMonthlyFeeServiceImpl | getFeeItemSummary() | ✅ 已实现 |
| 应付计划生成 | ContractPaymentPlanServiceImpl | generatePaymentPlan() | ✅ 已实现 |
| 收款登记 | ContractPaymentPlanServiceImpl | registerPayment() | ✅ 已实现 |
| 逾期更新 | ContractPaymentPlanServiceImpl | updateOverdueStatus() | ✅ 已实现 |
| 滞纳金计算 | ContractPaymentPlanServiceImpl | calculateLateFee() | ✅ 已实现 |
| 计划汇总 | ContractPaymentPlanServiceImpl | getPlanSummary() | ✅ 已实现 |

#### 后端 Controller 层 — 已实现

| API | 路径 | 状态 |
|-----|------|------|
| 月度费用列表 | GET /merchant/monthly-fee/contract/{id} | ✅ |
| 生成月度费用 | POST /merchant/monthly-fee/generate/{id} | ✅ |
| 月度汇总 | GET /merchant/monthly-fee/summary/monthly/{id} | ✅ |
| 费用项汇总 | GET /merchant/monthly-fee/summary/fee-item/{id} | ✅ |
| 应付计划列表 | GET /merchant/payment-plan/contract/{id} | ✅ |
| 生成应付计划 | POST /merchant/payment-plan/generate/{id} | ✅ |
| 登记收款 | PUT /merchant/payment-plan/pay/{id} | ✅ |
| 逾期列表 | GET /merchant/payment-plan/overdue | ✅ |
| 更新逾期状态 | POST /merchant/payment-plan/update-overdue | ✅ |
| 滞纳金计算 | GET /merchant/payment-plan/late-fee/{id} | ✅ |
| 计划汇总 | GET /merchant/payment-plan/summary/{id} | ✅ |

#### 前端 — 已有 UI 框架

| 组件 | 文件 | 状态 |
|------|------|------|
| 合同主页面 | contract/index.vue | ✅ 完整 |
| 分段配置 | PeriodConfig.vue + PeriodCard.vue | ✅ 完整 |
| 月度费用表 | MonthlyFeeTable.vue | ✅ 已有骨架 |
| 应付计划表 | PaymentPlanTable.vue + PaymentPlanTab.vue | ✅ 已有骨架 |
| API 封装 | contractMonthlyFee.js / paymentPlan.js | ✅ 已有 |

#### 数据库表 — 已创建

| 表名 | 记录数 | 状态 |
|------|--------|------|
| merchant_contract | 0 | 空表 |
| contract_period | 0 | 空表 |
| contract_period_commission | 0 | 空表 |
| contract_fee_item | 0 | 空表 |
| contract_free_period | 0 | 空表 |
| contract_monthly_fee | 0 | 空表 |
| contract_payment_plan | 0 | 空表 |
| base_fee_item | 12 | 已初始化 |
| base_payment_method | 5 | 已初始化 |
| base_bill_cycle | 3 | 已初始化 |

### 2.2 基础数据

#### 费用项目配置 (base_fee_item)

| 编码 | 名称 | 类别 | 计费方式 | 单位 |
|------|------|------|----------|------|
| RENT | 租金 | RENTAL | PER_AREA | 元/㎡/月 |
| PROPERTY_FEE | 物业管理费 | PROPERTY | PER_AREA | 元/㎡/月 |
| PROMOTION_FEE | 推广费 | MARKETING | PERCENT | % |
| DEPOSIT | 履约保证金 | DEPOSIT | FIXED | 元 |
| UTILITY_DEPOSIT | 水电押金 | DEPOSIT | FIXED | 元 |
| DECORATION_DEPOSIT | 装修押金 | DEPOSIT | FIXED | 元 |
| AIRCON_FEE | 空调费 | UTILITY | PER_AREA | 元/㎡/月 |
| WATER_FEE | 水费 | UTILITY | FIXED | 元 |
| ELEC_FEE | 电费 | UTILITY | FIXED | 元 |
| PARKING_FEE | 停车位费 | OTHER | FIXED | 元/月 |
| AD_FEE | 广告位费 | MARKETING | FIXED | 元/月 |
| TEMP_STORE_FEE | 临时仓库费 | OTHER | FIXED | 元/月 |

#### 付款方式配置 (base_payment_method)

| 编码 | 名称 | 周期 | 出单类型 | 出单日 | 付款期限 | 滞纳金率 | 宽限天数 |
|------|------|------|----------|--------|----------|----------|----------|
| MONTHLY | 月付 | 30天 | ADVANCE | 25号 | 5天 | 0.05% | 3天 |
| QUARTERLY | 季付 | 90天 | ADVANCE | 25号 | 10天 | 0.05% | 5天 |
| HALF_YEARLY | 半年付 | 180天 | ADVANCE | 25号 | 15天 | 0.03% | 7天 |
| YEARLY | 年付 | 365天 | ADVANCE | 25号 | 30天 | 0.03% | 10天 |
| ONE_TIME | 一次性付清 | 0天 | CURRENT | 1号 | 30天 | 无 | 0天 |

### 2.3 现有计算逻辑分析

#### 月度费用生成算法 (generateMonthlyFee)

```
对每个分段 {
  获取费用项列表
  获取免租段列表
  计算付款周期月数

  从分段起始日到结束日逐月迭代 {
    计算当月实际计费天数（处理首尾非完整月）
    计算期数编号（每N个月为一期）
    计算出单日（根据PREPAID/CURRENT和billGenerateDay）
    计算应付截止日（出单日 + paymentDueDays）

    对每个费用项 {
      计算原金额 = f(计费方式, 金额, 天数, 面积)
      检查是否在免租期 → 是 → actualAmount = 0
      非免租时应用递增 → actualAmount = original × (1 + increaseRate%)
      生成 ContractMonthlyFee 记录
    }
  }
}
```

**金额计算规则**：

| 计费方式 | 算法 | 示例 |
|----------|------|------|
| SQM_MONTHLY | 单价 × 面积 | 80元/㎡/月 × 100㎡ = 8000元 |
| SQM_DAILY | 单价 × 面积 × 实际天数 | 3元/㎡/日 × 100㎡ × 30天 = 9000元 |
| FIXED_MONTHLY | 固定金额（非整月按天折算） | 5000元/月 × 20/30 = 3333.33元 |
| FIXED_YEARLY | 年金额/365 × 实际天数 | 60000元/年 / 365 × 30 = 4931.51元 |
| DAILY | 日固定 × 实际天数 | 100元/日 × 30天 = 3000元 |

#### 应付计划生成算法 (generatePaymentPlan)

```
获取月度费用数据
过滤掉免租费用（isFree=1）
按期数(periodNum)分组

对每期 {
  汇总该期所有费用项的 actualAmount → planAmount
  取该期第一条记录的 billDate 和 dueDate
  计算 periodStart/periodEnd（最早和最晚的 yearMonth）
  创建 ContractPaymentPlan（status=PENDING, paidAmount=0）
}
```

### 2.4 发现的问题和缺陷

#### P1 - 面积参数未传入

**位置**：`ContractMonthlyFeeServiceImpl.java:162`

```java
BigDecimal originalAmount = calculateAmount(feeItem, daysInMonth, actualDays, BigDecimal.ONE);
//                                                                           ^^^^^^^^^^^^^^^^
// 面积参数固定传入 BigDecimal.ONE，导致 SQM_MONTHLY 和 SQM_DAILY 计费方式的金额计算错误
```

**影响**：所有按面积计费的费用项（租金、物业费、空调费），计算时面积为1，金额只是单价本身，未乘以实际租赁面积。

**修复**：需要从合同主表获取 `leaseArea`，传入 `calculateAmount` 方法。

#### P2 - 递增计算不分年度

**位置**：`ContractMonthlyFeeServiceImpl.java:138-141`

当前递增逻辑：整个分段使用相同的递增率。但业务上递增是"每年递增X%"或"每N个月递增一次"，需要根据月份距离分段起始的年数来应用递增倍数。

**示例**：
- 分段：2024-01 到 2026-12，年递增 5%
- 当前实现：所有月份统一 × 1.05
- 正确实现：第1年 × 1.0，第2年 × 1.05，第3年 × 1.1025

#### P3 - 滞纳金计算未读取分段配置

**位置**：`ContractPaymentPlanServiceImpl.java:259-260`

```java
// 默认滞纳金计算：每日0.05%
BigDecimal rate = BigDecimal.valueOf(0.0005);
```

当前使用硬编码默认值，未从 `ContractPeriod` 或 `BasePaymentMethod` 中读取实际配置的滞纳金规则。

#### P4 - 销售额扣点未实现

后端定义了 `ContractPeriodCommission`（阶梯扣率表），但月度费用生成中未实现扣点计算逻辑。扣点需要外部销售数据输入，当前无此数据来源。

#### P5 - 前端月度费用表/应付计划表可能只有框架

前端 `MonthlyFeeTable.vue` 和 `PaymentPlanTable.vue` 需要确认是否有完整的 UI 逻辑，包括：
- 数据加载和渲染
- 生成按钮触发
- 收款登记弹窗
- 逾期标记和滞纳金展示

---

## 三、需求理解

### 3.1 原始需求

> 检查和分析一下合同功能及处理逻辑 http://localhost:5003/contract/rent，准备做账单费用的生成，针对这一块功能做一个完整详实的设计，先检查分析，不做具体修改操作。

### 3.2 需求边界

**核心需求**：基于现有合同分段配置，实现完整的账单费用生成与管理功能。

**功能范围**：

| 功能 | 是否在范围内 | 说明 |
|------|-------------|------|
| 修复月度费用生成算法缺陷 | ✅ | P1-P3 必须修复 |
| 月度费用表完整 UI | ✅ | 展示、生成、导出 |
| 应收应付计划完整 UI | ✅ | 展示、生成、收款登记 |
| 逾期管理 | ✅ | 逾期标记、滞纳金计算 |
| 账单汇总看板 | ✅ | 合同维度的应收/已收/欠款汇总 |
| 销售额扣点计算 | ❌ | 需外部销售数据，暂不实现 |
| 独立账单管理页面 | ❓ | 待确认：是在合同详情内管理，还是需要独立的账单管理页面 |
| 批量逾期处理 | ❓ | 待确认：是否需要定时任务自动更新逾期状态 |

### 3.3 疑问澄清

#### Q1: 账单管理的入口和独立性

**现状**：月度费用和应付计划都嵌套在合同详情页的 Tab 内。

**可选方案**：
- **方案A**：仅在合同详情页内管理（当前架构）
- **方案B**：增加独立的"账单管理"菜单页面，可跨合同查看所有应收/逾期账单
- **方案C**：两者都做 — 合同详情内看单合同账单，独立页面看全局账单

**建议**：方案C，因为财务人员需要全局视角查看所有待收/逾期账单。

#### Q2: 逾期状态更新时机

**现状**：有 `updateOverdueStatus()` API，但无自动触发机制。

**可选方案**：
- **方案A**：前端每次打开页面时调用更新
- **方案B**：后端定时任务（如每日凌晨2点）自动更新
- **方案C**：两者结合

**建议**：方案C，定时任务保证数据一致性，前端刷新保证实时性。

#### Q3: 账单编号规则

**现状**：应付计划无独立编号，仅有自增 ID。

**需要设计**：账单编号生成规则，如 `BILL-{合同号}-{期数}-{年月}`。

#### Q4: 已生效合同的重新生成

**现状**：生成月度费用/应付计划时会先删除旧数据再重新生成。

**问题**：如果合同已生效且部分账单已收款（PAID/PARTIAL），重新生成会丢失收款记录。

**建议**：已有收款记录的账单不允许重新生成，或者只允许对未来账单重新生成。

---

## 四、现有代码质量评估

### 4.1 后端代码质量

| 维度 | 评分 | 说明 |
|------|------|------|
| 架构设计 | ⭐⭐⭐⭐ | 分层清晰：Entity → Mapper → Service → Controller |
| 事务管理 | ⭐⭐⭐⭐ | 关键操作都有 @Transactional |
| 异常处理 | ⭐⭐⭐ | 使用 BusinessException，但部分场景缺少校验 |
| 计算逻辑 | ⭐⭐ | 有算法框架，但有明显 BUG（面积未传入、递增不分年） |
| 数据模型 | ⭐⭐⭐⭐ | 表结构设计合理，支持灵活的分段配置 |
| 扩展性 | ⭐⭐⭐⭐ | 基于分段制设计，便于扩展不同计费方式 |

### 4.2 前端代码质量

| 维度 | 评分 | 说明 |
|------|------|------|
| 组件拆分 | ⭐⭐⭐⭐ | Tab 分组清晰，组件职责明确 |
| 状态管理 | ⭐⭐⭐ | 使用 Pinia，但部分状态在组件内部管理 |
| i18n 支持 | ⭐⭐⭐ | 已有 i18n 键值（period/monthlyFee），需完善 |
| API 封装 | ⭐⭐⭐⭐ | 独立 API 文件，统一 request 封装 |
| 数据展示 | ⭐⭐⭐ | 月度费用和应付计划表有框架，需完善交互 |

---

## 五、技术约束

1. **后端不改架构**：保持现有 MyBatis-Plus + Spring Boot 模式
2. **数据库兼容**：在现有表结构基础上扩展，不破坏已有数据
3. **前端组件规范**：按项目规范选型（简单列表 el-table，复杂表格 vxe-table）
4. **i18n 规范**：所有新增文本必须走 i18n
5. **权限控制**：所有接口需配置权限标识
