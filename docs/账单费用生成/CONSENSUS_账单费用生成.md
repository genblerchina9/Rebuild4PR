# CONSENSUS - 账单费用生成功能

> 基于 ALIGNMENT 文档的分析结果，明确需求、技术方案和验收标准。

---

## 一、明确的需求描述

### 1.1 功能目标

在现有合同分段配置体系基础上，完善"月度费用分解 → 应收应付计划 → 收款管理"的完整闭环，实现购物中心的合同账单费用生成与管理功能。

### 1.2 用户角色与场景

| 角色 | 场景 | 操作 |
|------|------|------|
| 招商人员 | 合同配置完成后 | 在合同详情页生成月度费用分解和应付计划 |
| 招商人员 | 查看合同账单 | 在合同详情页查看各期账单、金额明细 |
| 财务人员 | 日常收款管理 | 在独立账单管理页面查看待收/逾期账单，登记收款 |
| 财务人员 | 逾期催收 | 查看逾期账单，确认滞纳金金额 |
| 管理层 | 经营分析 | 查看应收/已收/欠款汇总数据 |

### 1.3 功能清单

#### 核心功能（必须实现）

| # | 功能 | 说明 |
|---|------|------|
| F1 | 修复月度费用生成算法 | 修复面积参数、递增计算、滞纳金读取配置 |
| F2 | 月度费用分解表 UI | 在合同详情「月度费用」Tab 中展示完整费用表格 |
| F3 | 应收应付计划 UI | 在合同详情「收付计划」Tab 中展示完整账单列表 |
| F4 | 收款登记功能 | 弹窗录入收款金额、收款日期，支持部分收款 |
| F5 | 逾期管理 | 逾期标记、滞纳金计算、逾期天数统计 |
| F6 | 账单汇总卡片 | 合同维度展示：应收总额、已收总额、待收余额、逾期金额 |
| F7 | 独立账单管理页面 | 跨合同查看所有账单，支持筛选、导出 |
| **F8** | **合同生效自动生成首期账单** | **合同审批通过(ACTIVE)时，自动生成首期月度费用+首期应付计划，立即可收款** |
| **F9** | **费用录入功能** | **手动录入临时费用（调整/减免/补录），指定计入月份和出单日** |
| **F10** | **手动生成账单** | **费用录入后可立即手动生成账单，参与收款** |
| **F11** | **批量费用录入** | **批量为多个商户录入费用，支持多选合同** |
| **F12** | **Excel批量导入** | **下载模板 + 上传Excel批量导入费用数据** |

#### 增强功能（建议实现）

| # | 功能 | 说明 |
|---|------|------|
| F11 | 账单编号生成 | 为每笔应付计划生成唯一账单编号 |
| F12 | 重新生成保护 | 已收款账单不允许被重新生成覆盖 |
| F13 | 月度费用导出 Excel | 导出当前合同的月度费用明细 |
| F14 | 后续期数定时生成 | 定时任务按 billDate 自动生成账单 |

#### 暂不实现

| # | 功能 | 原因 |
|---|------|------|
| F13 | 销售额扣点计算 | 需要外部销售数据接入，暂无数据来源 |
| F14 | 账单打印/邮寄 | 超出当前迭代范围 |

---

## 二、技术实现方案

### 2.1 后端修复与增强

#### 2.1.1 修复 generateMonthlyFee() — P1: 面积参数

```java
// 修复前
BigDecimal originalAmount = calculateAmount(feeItem, daysInMonth, actualDays, BigDecimal.ONE);

// 修复后：从合同中获取租赁面积
MerchantContract contract = contractService.getById(contractId);
BigDecimal leaseArea = contract.getLeaseArea() != null ? contract.getLeaseArea() : BigDecimal.ONE;
// ...
BigDecimal originalAmount = calculateAmount(feeItem, daysInMonth, actualDays, leaseArea);
```

#### 2.1.2 修复 generateMonthlyFee() — P2: 递增按年度累计

```java
// 修复前：整个分段统一递增率
BigDecimal increaseRate = period.getIncreaseValue();

// 修复后：根据距分段起始的年数计算累计递增
int yearsFromStart = (int) ChronoUnit.YEARS.between(period.getStartDate(), currentDate);
BigDecimal compoundRate = BigDecimal.ONE;
for (int y = 0; y < yearsFromStart; y++) {
    compoundRate = compoundRate.multiply(BigDecimal.ONE.add(increaseRate.divide(BigDecimal.valueOf(100))));
}
actualAmount = originalAmount.multiply(compoundRate);
```

#### 2.1.3 修复 calculateLateFee() — P3: 读取分段配置

```java
// 修复前：硬编码 0.05%
BigDecimal rate = BigDecimal.valueOf(0.0005);

// 修复后：从分段或付款方式配置中读取
ContractPeriod period = findPeriodForPlan(plan);
if (period != null && period.getLateFeeEnabled() == 1) {
    rate = period.getLateFeeValue();
    graceDays = period.getGraceDays();
    // 应用宽限期
    overdueDays = Math.max(0, overdueDays - graceDays);
}
```

#### 2.1.4 新增账单编号生成

在 `ContractPaymentPlan` 中添加 `billNo` 字段。

编号规则：`BILL-{年份}{月份}-{4位序号}`，如 `BILL-202603-0001`

#### 2.1.5 重新生成保护

在 `generatePaymentPlan()` 中添加校验：
```java
// 检查是否有已收款的账单
List<ContractPaymentPlan> existingPlans = getByContractId(contractId);
boolean hasPaidPlans = existingPlans.stream()
    .anyMatch(p -> "PAID".equals(p.getStatus()) || "PARTIAL".equals(p.getStatus()));
if (hasPaidPlans) {
    throw BusinessException.badRequest("存在已收款的账单，不能重新生成。请清除收款记录后重试。");
}
```

#### 2.1.6 新增独立账单查询接口

```java
// 全局账单分页查询
GET /merchant/payment-plan/page
  ?page=1&size=20
  &status=OVERDUE          // 状态筛选
  &contractNo=xxx          // 合同号筛选
  &merchantName=xxx        // 商户名筛选
  &startDate=2024-01-01    // 应付日期范围
  &endDate=2024-03-31

// 全局逾期汇总
GET /merchant/payment-plan/overdue-summary
  → { totalOverdueAmount, overdueCount, totalLateFee }
```

### 2.2 数据库变更

#### 新增字段

```sql
-- contract_payment_plan 增加账单编号和合同关联信息冗余
ALTER TABLE contract_payment_plan
ADD COLUMN bill_no VARCHAR(32) DEFAULT NULL COMMENT '账单编号' AFTER id,
ADD COLUMN contract_no VARCHAR(32) DEFAULT NULL COMMENT '合同编号(冗余)' AFTER contract_id,
ADD COLUMN merchant_name VARCHAR(100) DEFAULT NULL COMMENT '商户名称(冗余)' AFTER contract_no,
ADD COLUMN asset_name VARCHAR(200) DEFAULT NULL COMMENT '铺位名称(冗余)' AFTER merchant_name,
ADD UNIQUE KEY uk_bill_no (bill_no);
```

#### 新增索引

```sql
-- 全局查询优化索引
CREATE INDEX idx_payment_plan_bill_no ON contract_payment_plan(bill_no);
CREATE INDEX idx_payment_plan_contract_no ON contract_payment_plan(contract_no);
```

### 2.3 前端实现

#### 2.3.1 合同详情内 — 月度费用 Tab

**组件**：`MonthlyFeeTable.vue`（已有骨架，需完善）

**UI 设计**：
```
┌─────────────────────────────────────────────────┐
│ [生成/重新生成] [导出 Excel]    汇总区域:       │
│                                应收总额: ¥xxx   │
│                                免租减免: ¥xxx   │
├─────────────────────────────────────────────────┤
│ 年月 │ 费用项 │ 计费方式│ 原金额 │ 实际金额 │ 免租│ 递增│
│ 2024-01 │ 租金 │ 按面积 │ 8,000 │ 8,000 │  │   │
│ 2024-01 │ 物业费│ 按面积 │ 300   │ 300   │  │   │
│ 2024-02 │ 租金 │ 按面积 │ 8,000 │ 0     │ ✓│   │
│ ...     │      │       │       │       │  │   │
├─────────────────────────────────────────────────┤
│ 合计                    │ ¥xxx  │ ¥xxx  │  │   │
└─────────────────────────────────────────────────┘
```

**交互逻辑**：
1. 页面加载时查询月度费用数据
2. 无数据时显示空状态 + 生成按钮引导
3. 生成前确认提示
4. 已有数据时按钮变为"重新生成"，提示会覆盖旧数据
5. 支持按年月或费用项筛选
6. 免租项以灰色/删除线样式展示
7. 递增项以绿色↑箭头标记

#### 2.3.2 合同详情内 — 收付计划 Tab

**组件**：`PaymentPlanTab.vue`（已有骨架，需完善）

**UI 设计**：
```
┌─────────────────────────────────────────────────────────────┐
│ 汇总卡片区域                                                │
│ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐       │
│ │ 应收总额  │ │ 已收金额  │ │ 待收余额  │ │ 逾期金额  │       │
│ │ ¥120,000 │ │ ¥80,000  │ │ ¥40,000  │ │ ¥10,000  │       │
│ └──────────┘ └──────────┘ └──────────┘ └──────────┘       │
├─────────────────────────────────────────────────────────────┤
│ [生成/重新生成] [刷新逾期]                                   │
├─────────────────────────────────────────────────────────────┤
│ 期数│账单编号│费用周期    │应付金额│已付金额│滞纳金│状态  │操作│
│ 1  │BILL-.. │2024.01-03 │32,100 │32,100 │ 0   │已付  │查看│
│ 2  │BILL-.. │2024.04-06 │32,100 │20,000 │ 0   │部分  │收款│
│ 3  │BILL-.. │2024.07-09 │32,100 │ 0     │ 160 │逾期  │收款│
│ ...│        │           │       │       │     │      │    │
└─────────────────────────────────────────────────────────────┘
```

**交互逻辑**：
1. 页面加载时查询应付计划 + 汇总数据
2. 生成前校验：需要先有月度费用数据
3. 已有收款记录时，"重新生成"按钮禁用或给警告
4. 收款操作弹窗：输入收款金额、滞纳金、备注
5. 逾期行红色高亮
6. 状态 Tag 颜色：待付-默认、已付-成功、部分-警告、逾期-危险

#### 2.3.3 独立账单管理页面

**路由**：`/merchant/billing` 或 `/finance/billing`

**UI 设计**：
```
┌─────────────────────────────────────────────────────────────┐
│ 账单管理                                                    │
├─────────────────────────────────────────────────────────────┤
│ 筛选条件:                                                   │
│ [合同编号] [商户名称] [状态▼] [应付日期范围] [搜索] [重置]   │
├─────────────────────────────────────────────────────────────┤
│ 汇总卡片（同上，但为全局维度）                               │
├─────────────────────────────────────────────────────────────┤
│ 使用 vxe-table（支持导出/打印）                              │
│ 账单编号│合同编号│商户│铺位│费用周期│应付金额│已付│滞纳金│状态│操作│
│ ...                                                        │
├─────────────────────────────────────────────────────────────┤
│ 分页器                                                      │
└─────────────────────────────────────────────────────────────┘
```

**技术选型**：使用 `vxe-table`（跨合同大数据量 + 导出需求）

### 2.4 菜单配置

在"招商管理"菜单下新增：
```
招商管理
├── 招商工作台
├── 招商信息
├── 招商品牌
├── 招商意向
├── 招商洽谈
├── 招商政策
├── 合同管理          ← 已有
├── 账单管理          ← 新增
├── 招商任务
└── 招商规划
```

---

## 三、数据流设计

### 3.1 完整业务流（含自动生成首期账单）

```mermaid
graph TB
    A[合同草稿] --> B[配置分段]
    B --> C[设置费用项]
    C --> D[设置免租段]
    D --> E{合同审批}
    E -->|通过| F[合同生效 ACTIVE]
    E -->|驳回| A

    F -->|自动触发| G[生成首期月度费用]
    G --> H[生成首期应付计划]
    H --> I[首期账单就绪]

    I --> J{账单状态管理}
    J -->|到期| K[待收款]
    J -->|逾期| L[逾期 + 滞纳金]
    K --> M[登记收款]
    L --> M
    M -->|全额| N[已付清]
    M -->|部分| O[部分收款]
    O --> J

    style F fill:#22c55e,color:#fff
    style G fill:#3b82f6,color:#fff
    style H fill:#3b82f6,color:#fff
    style I fill:#22c55e,color:#fff
```

### 3.2 合同生效自动触发流程

```mermaid
sequenceDiagram
    participant U as 审批人
    participant CA as ContractApprovalService
    participant C as MerchantContract
    participant MF as MonthlyFeeService
    participant PP as PaymentPlanService

    U->>CA: 审批通过 approve(contractId)
    CA->>C: 更新状态为 ACTIVE
    CA->>MF: generateMonthlyFee(contractId)
    MF-->>CA: 月度费用生成完成
    CA->>PP: generateFirstPeriodPlan(contractId)
    PP-->>CA: 首期账单生成完成
    CA-->>U: 审批成功 + 首期账单已就绪
```

### 3.3 月度费用生成数据流

```mermaid
graph LR
    A[ContractPeriod<br/>分段配置] --> D[generateMonthlyFee]
    B[ContractFeeItem<br/>费用项] --> D
    C[ContractFreePeriod<br/>免租段] --> D
    E[MerchantContract<br/>合同.leaseArea] --> D
    D --> F[ContractMonthlyFee<br/>月度费用记录]
```

### 3.4 应付计划生成数据流

```mermaid
graph LR
    A[ContractMonthlyFee<br/>月度费用] --> B[generatePaymentPlan]
    C[ContractPeriod<br/>付款设置] --> B
    B --> D[ContractPaymentPlan<br/>应付计划/账单]
```

### 3.5 账单生成时机对比

| 生成时机 | 触发方式 | 生成范围 | 说明 |
|----------|----------|----------|------|
| **合同生效时** | 自动触发 | 仅首期(periodNum=1) | 核心流程，确保立即可收款 |
| 后续期数 | 定时任务 | 按账单 billDate 触发 | 根据 `billDate`（出单日）自动生成，非固定日期 |
| 手动点击"生成" | 手动触发 | 全量（需校验） | 用于补录或特殊情况 |

### 3.6 出单日计算规则

根据合同分段配置的付款方式（`BasePaymentMethod`）计算每期账单的出单日：

| 出单类型 | 说明 | 出单日计算 | 示例 |
|----------|------|-----------|------|
| **ADVANCE**（预付） | 上月出单，支付下月费用 | 费用周期的前一个月的 `billGenerateDay` | 25号出2月账单，3月使用 |
| **CURRENT**（现付） | 当月出单，支付当月费用 | 费用周期当月的 `billGenerateDay` | 1号出1月账单，1月使用 |

**定时任务逻辑**：
```
每日凌晨检查：
  FOR EACH 未生成的账单期数:
    IF 当前日期 >= 该期的 billDate THEN
      生成该期应付计划
```

**示例**：
- 季付合同，费用周期 2024.04-2024.06
- 出单类型 ADVANCE，出单日 25号
- 则 billDate = 2024-03-25（提前一个月出单）
- 定时任务在 2024-03-25 自动生成该期账单

### 3.7 费用录入流程

```mermaid
graph TB
    A[点击"费用录入"] --> B[填写费用表单]
    B --> C{选择操作}
    C -->|仅保存| D[保存到月度费用表<br/>feeSource=MANUAL]
    C -->|保存并生成账单| E[保存费用]
    E --> F[立即生成账单]
    F --> G[可立即收款]

    D --> H[等待定时任务<br/>或手动生成账单]
    H --> G

    style G fill:#22c55e,color:#fff
```

### 3.8 费用来源与类型

| 字段 | 值 | 说明 |
|------|------|------|
| feeSource | CONTRACT | 合同自动生成 |
| feeSource | MANUAL | 手动录入 |
| feeType | NORMAL | 正常费用 |
| feeType | ADJUST | 费用调整（可正可负） |
| feeType | REDUCE | 费用减免（负数） |
| feeType | SUPPLEMENT | 历史补录 |

### 3.9 手动生成账单场景

| 场景 | 触发方式 | 说明 |
|------|----------|------|
| 费用录入后 | 点击"保存并生成账单" | 立即生成，参与收款 |
| 批量选择费用 | 点击"生成账单"按钮 | 选中多条费用，合并生成账单 |
| 补录历史账单 | 选择已有费用生成 | 用于历史数据补录 |

---

## 四、验收标准

### 4.1 功能验收

| # | 验收项 | 验证方法 |
|---|--------|----------|
| A1 | 创建合同 → 配置分段 → 设置费用项 → 生成月度费用 | 手动操作，验证数据生成正确 |
| A2 | 月度费用金额 = 单价 × 面积 × 天数比例 | 对比计算公式验证 |
| A3 | 免租期月份 actualAmount = 0 | 配置免租段，验证对应月份 |
| A4 | 年递增按年度累计 | 配置5%递增，验证第2年×1.05，第3年×1.1025 |
| A5 | 生成应付计划 → 按期数汇总月度费用 | 对比月度费用总额与计划金额 |
| A6 | 收款登记 → 状态正确变更 | 全额→已付，部分→部分收款 |
| A7 | 逾期标记 → 滞纳金计算正确 | 根据配置的费率和宽限期验证 |
| A8 | 已收款账单不被重新生成覆盖 | 尝试重新生成，验证拦截 |
| A9 | 独立账单页面可跨合同查询 | 多合同数据下验证筛选 |
| **A10** | **合同生效自动生成首期账单** | **合同审批通过后，验证自动生成首期月度费用+首期应付计划** |
| **A11** | **首期账单立即可收款** | **合同生效后，验证可立即在收付计划Tab中收款** |
| **A12** | **费用录入功能** | **录入调整/减免费用，验证保存到月度费用表，feeSource=MANUAL** |
| **A13** | **费用录入后生成账单** | **点击"保存并生成账单"，验证账单立即生成并可收款** |
| **A14** | **费用金额正负** | **正数增收，负数减免，验证账单金额正确计算** |
| **A15** | **批量费用录入** | **选择多个合同，设置统一费用，验证批量录入成功** |
| **A16** | **批量录入金额模式** | **测试统一金额/按比例/按面积三种模式** |
| **A17** | **Excel模板下载** | **下载模板，验证格式正确** |
| **A18** | **Excel导入校验** | **上传含错误数据的Excel，验证校验提示正确** |
| **A19** | **Excel导入确认** | **确认导入后，验证数据正确写入月度费用表** |
| A20 | 前端 vite build 编译通过 | 执行构建命令 |
| A21 | 后端 Maven 编译通过 | 执行编译命令 |

### 4.2 非功能验收

| # | 验收项 | 标准 |
|---|--------|------|
| N1 | 所有新增文本走 i18n | zh-CN 和 en-US 同步 |
| N2 | 权限控制 | 所有接口配置 perms 标识 |
| N3 | 数据库字段类型正确 | 金额 decimal(12,2)，日期 date |
| N4 | 前端组件规范 | Dialog 内 select 加 teleported=false |
| N5 | 代码风格一致 | 遵循项目现有模式 |
| N6 | 账单生成失败不影响合同生效 | 异常捕获，记录日志，合同状态正常变更 |
| N7 | 手动录入费用可删除 | 未关联账单的费用可删除，已关联的不可删 |

---

## 五、不确定性已解决

| 问题 | 决策 |
|------|------|
| 账单管理入口 | 合同详情Tab + 独立页面（方案C） |
| 逾期更新时机 | 前端打开时触发（定时任务后续做） |
| 账单编号 | BILL-{年月}-{序号} 格式 |
| 已收款重新生成 | 拦截，不允许覆盖 |
| 销售额扣点 | 暂不实现 |
| 表格选型 | 合同内 Tab 用 el-table，独立页面用 vxe-table |
