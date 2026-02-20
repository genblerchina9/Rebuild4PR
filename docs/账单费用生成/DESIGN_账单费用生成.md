# DESIGN - 账单费用生成功能

> 基于 CONSENSUS 文档的系统架构设计与模块设计。

---

## 一、整体架构图

```mermaid
graph TB
    subgraph 前端 Frontend
        A1[合同详情页<br/>contract/index.vue]
        A2[月度费用Tab<br/>MonthlyFeeTable.vue]
        A3[收付计划Tab<br/>PaymentPlanTab.vue]
        A4[收款弹窗<br/>PaymentDialog.vue]
        A5[独立账单页面<br/>billing/index.vue]
        A1 --> A2
        A1 --> A3
        A3 --> A4
    end

    subgraph API层
        B1[ContractMonthlyFeeController]
        B2[ContractPaymentPlanController]
    end

    subgraph Service层
        C1[ContractMonthlyFeeServiceImpl<br/>月度费用生成引擎]
        C2[ContractPaymentPlanServiceImpl<br/>应付计划生成引擎]
        C3[BillNoGenerator<br/>账单编号生成器]
    end

    subgraph 数据层
        D1[(contract_monthly_fee)]
        D2[(contract_payment_plan)]
        D3[(contract_period + 子表)]
        D4[(merchant_contract)]
    end

    A2 --> B1
    A3 --> B2
    A5 --> B2
    B1 --> C1
    B2 --> C2
    C2 --> C3
    C1 --> D1
    C1 --> D3
    C1 --> D4
    C2 --> D2
    C2 --> D1
```

---

## 二、核心模块设计

### 2.1 月度费用生成引擎（修复版）

#### 类图

```mermaid
classDiagram
    class ContractMonthlyFeeServiceImpl {
        -IContractPeriodService periodService
        -IContractFeeItemService feeItemService
        -IContractFreePeriodService freePeriodService
        -IMerchantContractService contractService
        +generateMonthlyFee(contractId): boolean
        +getByContractId(contractId): List
        +getMonthlySummary(contractId): List
        +getFeeItemSummary(contractId): List
        -calculateAmount(feeItem, daysInMonth, actualDays, leaseArea): BigDecimal
        -calculateCompoundIncrease(period, currentDate): BigDecimal
        -calculateActualDays(currentDate, endDate, monthStart, monthEnd): int
        -calculateBillDate(period, yearMonth): LocalDate
        -calculateDueDate(period, billDate): LocalDate
        -isFeeItemFree(freePeriod, feeItemId, date): boolean
    }
```

#### 修复后的生成算法

```
generateMonthlyFee(contractId):
  1. 获取合同信息 → leaseArea
  2. 删除旧数据
  3. 获取分段配置（含子表）
  4. globalPeriodNum = 0

  5. FOR EACH period IN periods:
     a. 获取费用项列表 feeItems
     b. 获取免租段列表 freePeriods
     c. cycleMonths = getCycleMonths(period.paymentCycle)
     d. periodMonthCount = 0

     e. FOR currentDate FROM period.startDate TO period.endDate BY MONTH:
        i.   yearMonth = YearMonth.from(currentDate)
        ii.  daysInMonth = yearMonth.lengthOfMonth()
        iii. actualDays = calculateActualDays(...)
        iv.  IF periodMonthCount % cycleMonths == 0 THEN globalPeriodNum++
        v.   periodMonthCount++
        vi.  billDate = calculateBillDate(period, yearMonth)
        vii. dueDate = calculateDueDate(period, billDate)

        viii. 【修复】计算年度递增倍数
              yearsFromStart = YEARS_BETWEEN(period.startDate, currentDate)
              compoundRate = (1 + increaseRate/100) ^ yearsFromStart

        ix.  FOR EACH feeItem IN feeItems:
             - originalAmount = calculateAmount(feeItem, daysInMonth, actualDays, leaseArea)
                                                                              【修复: 传入实际面积】
             - freePeriod = findFreePeriod(freePeriods, currentDate)
             - isFree = isFeeItemFree(freePeriod, feeItem.feeItemId, currentDate)

             - IF isFree:
                 actualAmount = 0
               ELSE IF feeItem.isIncreaseEnabled AND compoundRate > 1:
                 actualAmount = originalAmount × compoundRate  【修复: 累计递增】
               ELSE:
                 actualAmount = originalAmount

             - CREATE ContractMonthlyFee record

  6. 批量保存所有记录
```

#### calculateAmount 修复

```java
private BigDecimal calculateAmount(ContractFeeItem feeItem, int daysInMonth, int actualDays, BigDecimal leaseArea) {
    BigDecimal calcValue = feeItem.getCalcValue();
    String calcType = feeItem.getCalcType();

    switch (calcType) {
        case "SQM_MONTHLY":
            // 每月每平米 → 单价 × 面积 × (实际天/总天)
            amount = calcValue.multiply(leaseArea);
            if (actualDays < daysInMonth) {
                amount = amount.multiply(BigDecimal.valueOf(actualDays))
                         .divide(BigDecimal.valueOf(daysInMonth), 4, HALF_UP);
            }
            break;

        case "SQM_DAILY":
            // 每天每平米 → 单价 × 面积 × 实际天数
            amount = calcValue.multiply(leaseArea).multiply(BigDecimal.valueOf(actualDays));
            break;

        case "FIXED_MONTHLY":
            // 月固定 → 非整月按天折算
            if (actualDays < daysInMonth) {
                amount = calcValue.multiply(BigDecimal.valueOf(actualDays))
                         .divide(BigDecimal.valueOf(daysInMonth), 4, HALF_UP);
            } else {
                amount = calcValue;
            }
            break;

        case "FIXED_YEARLY":
            // 年固定 → 按天折算
            amount = calcValue.divide(BigDecimal.valueOf(365), 4, HALF_UP)
                     .multiply(BigDecimal.valueOf(actualDays));
            break;

        case "DAILY":
            // 按天计费
            amount = calcValue.multiply(BigDecimal.valueOf(actualDays));
            break;
    }

    return amount.setScale(2, HALF_UP);
}
```

#### 递增计算修复

```java
/**
 * 计算累计递增倍数
 * 例如：年递增5%，第1年=1.0, 第2年=1.05, 第3年=1.1025
 */
private BigDecimal calculateCompoundIncrease(ContractPeriod period, LocalDate currentDate) {
    if (!"PERCENT".equals(period.getIncreaseType()) || period.getIncreaseValue() == null) {
        return BigDecimal.ONE;
    }

    BigDecimal rate = period.getIncreaseValue().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
    int yearsFromStart = (int) ChronoUnit.YEARS.between(period.getStartDate(), currentDate);

    if (yearsFromStart <= 0) {
        return BigDecimal.ONE;
    }

    BigDecimal compound = BigDecimal.ONE;
    for (int y = 0; y < yearsFromStart; y++) {
        compound = compound.multiply(BigDecimal.ONE.add(rate));
    }
    return compound.setScale(6, RoundingMode.HALF_UP);
}
```

### 2.2 应付计划生成引擎（增强版）

#### 生成算法（增强）

```
generatePaymentPlan(contractId):
  1. 校验是否有已收款账单 → 有则拦截
  2. 删除旧计划
  3. 获取合同信息（合同号、商户名、铺位名，用于冗余）
  4. 获取月度费用数据
  5. 过滤免租费用（isFree=1）
  6. 按 periodNum 分组

  7. FOR EACH periodNum GROUP:
     - planAmount = SUM(actualAmount)  // 跳过 planAmount=0 的空期
     - billDate = 该组第一条的 billDate
     - dueDate = 该组第一条的 dueDate
     - periodStart/End = 最早/最晚 yearMonth

     - billNo = BillNoGenerator.generate()

     - CREATE ContractPaymentPlan {
         billNo, contractId, contractNo(冗余),
         merchantName(冗余), assetName(冗余),
         periodNum, billDate, dueDate,
         periodStart, periodEnd,
         planAmount, paidAmount=0, status="PENDING"
       }

  8. 批量保存
```

#### 账单编号生成器

```java
public class BillNoGenerator {
    /**
     * 生成账单编号：BILL-YYYYMM-NNNN
     * 使用数据库自增或 Redis 原子操作保证唯一性
     */
    public static String generate() {
        String prefix = "BILL-" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        // 查询当月最大序号
        int seq = getNextSequence(prefix);
        return prefix + "-" + String.format("%04d", seq);
    }
}
```

### 2.3 滞纳金计算引擎（修复版）

```java
public BigDecimal calculateLateFee(ContractPaymentPlan plan) {
    if (plan == null || plan.getDueDate() == null) return ZERO;

    LocalDate today = LocalDate.now();
    if (!today.isAfter(plan.getDueDate())) return ZERO;

    // 从分段配置读取滞纳金规则
    ContractPeriod period = findPeriodForDate(plan.getContractId(), plan.getPeriodStart());

    int graceDays = 3;           // 默认宽限3天
    String feeType = "PERCENT";  // 默认按比例
    BigDecimal feeValue = BigDecimal.valueOf(0.0005); // 默认0.05%/天
    BigDecimal feeCap = null;    // 默认无上限

    if (period != null && period.getLateFeeEnabled() == 1) {
        graceDays = period.getGraceDays() != null ? period.getGraceDays() : 3;
        feeType = period.getLateFeeType() != null ? period.getLateFeeType() : "PERCENT_DAILY";
        feeValue = period.getLateFeeValue() != null ? period.getLateFeeValue() : BigDecimal.valueOf(0.0005);
        feeCap = period.getLateFeeCap();
    }

    int rawOverdueDays = (int) ChronoUnit.DAYS.between(plan.getDueDate(), today);
    int overdueDays = Math.max(0, rawOverdueDays - graceDays);
    if (overdueDays <= 0) return ZERO;

    BigDecimal planAmount = plan.getPlanAmount();
    BigDecimal lateFee;

    switch (feeType) {
        case "FIXED":
            lateFee = feeValue;
            break;
        case "PERCENT_DAILY":
            lateFee = planAmount.multiply(feeValue).multiply(BigDecimal.valueOf(overdueDays));
            break;
        case "PERCENT_ONCE":
            lateFee = planAmount.multiply(feeValue);
            break;
        default:
            lateFee = planAmount.multiply(feeValue).multiply(BigDecimal.valueOf(overdueDays));
    }

    // 应用上限
    if (feeCap != null && lateFee.compareTo(feeCap) > 0) {
        lateFee = feeCap;
    }

    return lateFee.setScale(2, HALF_UP);
}
```

---

## 2.4 合同生效自动生成首期账单（新增）

### 触发时机

当合同审批通过，状态变更为 `ACTIVE`（生效）时，自动触发首期账单生成。

### 状态流转

```
┌──────────────────────────────────────────────────────────────────────┐
│                       合同状态流转与账单生成                           │
└──────────────────────────────────────────────────────────────────────┘

  ┌────────┐   提交审批   ┌────────┐   审批通过   ┌────────┐
  │ DRAFT  │ ──────────▶ │ PENDING│ ──────────▶ │ ACTIVE │
  │ 草稿   │             │ 待审批 │             │ 生效   │
  └────────┘             └────────┘             └────┬───┘
                                                     │
                         ┌───────────────────────────┘
                         │ 自动触发
                         ▼
              ┌─────────────────────────┐
              │ 1. 生成首期月度费用      │
              │ 2. 生成首期应付计划(账单)│
              └─────────────────────────┘
                         │
                         ▼
                   立即可收款
```

### 代码变更

#### ContractApprovalServiceImpl.approve() 修改

```java
@Override
@Transactional(rollbackFor = Exception.class)
public boolean approve(Long contractId, Long approverId, String remark) {
    MerchantContract contract = getContractOrThrow(contractId);

    // 校验：仅待审批状态可审批通过
    if (!"PENDING".equals(contract.getContractStatus())) {
        throw BusinessException.badRequest("仅待审批状态的合同可以审批通过");
    }

    // 更新合同状态为生效
    contract.setContractStatus("ACTIVE");
    contract.setApprovalStatus("APPROVED");
    boolean result = merchantContractService.updateById(contract);

    // ========== 新增：自动生成首期账单 ==========
    if (result) {
        try {
            generateFirstPeriodBilling(contractId);
            log.info("合同生效，首期账单自动生成成功, contractId={}", contractId);
        } catch (Exception e) {
            // 账单生成失败不影响合同生效，记录日志
            log.error("首期账单自动生成失败, contractId={}, error={}", contractId, e.getMessage());
            // 可选：发送通知给相关人员处理
        }
    }

    log.info("合同审批通过, contractId={}, contractNo={}, approverId={}",
            contractId, contract.getContractNo(), approverId);
    return result;
}

/**
 * 生成首期账单（首期月度费用 + 首期应付计划）
 */
private void generateFirstPeriodBilling(Long contractId) {
    // 1. 生成首期月度费用
    monthlyFeeService.generateMonthlyFee(contractId);

    // 2. 生成首期应付计划
    paymentPlanService.generateFirstPeriodPlan(contractId);
}
```

#### ContractPaymentPlanServiceImpl 新增方法

```java
/**
 * 仅生成首期应付计划
 * 用于合同生效时自动触发，只生成 periodNum=1 的账单
 */
@Transactional(rollbackFor = Exception.class)
public boolean generateFirstPeriodPlan(Long contractId) {
    // 获取月度费用数据
    List<ContractMonthlyFee> monthlyFees = monthlyFeeMapper.selectByContractId(contractId);

    if (monthlyFees.isEmpty()) {
        log.warn("合同无月度费用数据，无法生成首期账单, contractId={}", contractId);
        return false;
    }

    // 过滤免租费用，只取 periodNum=1 的数据
    List<ContractMonthlyFee> firstPeriodFees = monthlyFees.stream()
        .filter(f -> f.getPeriodNum() == 1 && f.getIsFree() == 0)
        .collect(Collectors.toList());

    if (firstPeriodFees.isEmpty()) {
        log.info("首期全部免租，无需生成账单, contractId={}", contractId);
        return true;
    }

    // 获取合同信息（冗余字段）
    MerchantContract contract = contractService.getById(contractId);

    // 汇总首期费用
    BigDecimal planAmount = firstPeriodFees.stream()
        .map(ContractMonthlyFee::getActualAmount)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    // 取首期的出单日和截止日
    ContractMonthlyFee firstFee = firstPeriodFees.get(0);

    // 生成账单编号
    String billNo = BillNoGenerator.generate();

    // 创建首期应付计划
    ContractPaymentPlan plan = new ContractPaymentPlan();
    plan.setBillNo(billNo);
    plan.setContractId(contractId);
    plan.setContractNo(contract.getContractNo());
    plan.setMerchantName(contract.getMerchantName());
    plan.setAssetName(contract.getAssetName());
    plan.setPeriodNum(1);
    plan.setBillDate(firstFee.getBillDate());
    plan.setDueDate(firstFee.getDueDate());
    plan.setPeriodStart(firstFee.getYearMonth());
    plan.setPeriodEnd(firstFee.getYearMonth()); // 首期可能只有一个月
    plan.setPlanAmount(planAmount);
    plan.setPaidAmount(BigDecimal.ZERO);
    plan.setLateFeeAmount(BigDecimal.ZERO);
    plan.setStatus("PENDING");

    return this.save(plan);
}
```

### 首期账单 vs 全量账单

| 场景 | 生成方式 | 生成范围 |
|------|----------|----------|
| 合同生效时 | **自动触发** | 仅首期（periodNum=1） |
| 手动点击"生成" | 手动触发 | 全量（所有期数） |
| 后续期数账单 | 定时任务或手动 | 未生成的期数 |

### 后续期数账单生成策略

首期账单在合同生效时自动生成，后续期数的账单生成策略：

| 策略 | 说明 | 适用场景 |
|------|------|----------|
| **定时任务（推荐）** | 每日检查，根据 `billDate` 自动生成到期账单 | 自动化程度高 |
| 手动触发 | 财务人员手动点击"生成下期账单" | 灵活，适合特殊处理 |
| 预生成 | 合同时一次性生成所有期数的账单 | 适合短期合同 |

**定时任务逻辑**：

```java
@Scheduled(cron = "0 0 2 * * ?")  // 每日凌晨2点执行
public void generateDuePaymentPlans() {
    LocalDate today = LocalDate.now();

    // 查询所有已生效合同
    List<MerchantContract> activeContracts = contractService.listActiveContracts();

    for (MerchantContract contract : activeContracts) {
        // 获取该合同已生成的月度费用，找出未生成账单的期数
        List<Integer> generatedPeriodNums = paymentPlanService.getGeneratedPeriodNums(contract.getId());
        List<Integer> allPeriodNums = monthlyFeeService.getAllPeriodNums(contract.getId());

        for (Integer periodNum : allPeriodNums) {
            if (!generatedPeriodNums.contains(periodNum)) {
                // 获取该期的出单日
                LocalDate billDate = monthlyFeeService.getBillDate(contract.getId(), periodNum);

                // 如果当前日期 >= 出单日，生成该期账单
                if (!today.isBefore(billDate)) {
                    paymentPlanService.generatePeriodPlan(contract.getId(), periodNum);
                    log.info("自动生成账单: contractId={}, periodNum={}", contract.getId(), periodNum);
                }
            }
        }
    }
}
```

### 出单日计算规则

| 出单类型 | 说明 | 出单日计算 | 示例 |
|----------|------|-----------|------|
| **ADVANCE**（预付） | 提前出单 | 费用周期首月的前 N 天 | 费用周期3月，出单日25号 → billDate=2月25日 |
| **CURRENT**（现付） | 当月出单 | 费用周期首月的出单日 | 费用周期3月，出单日1号 → billDate=3月1日 |

---

## 2.5 费用录入功能（新增）

### 功能概述

除了合同自动生成的费用外，支持手动录入临时费用，用于：
- **费用调整**：如租金调整、物业费调整
- **费用减免**：特殊优惠、疫情减免等
- **补录费用**：历史费用补录
- **临时费用**：一次性收费（如活动费、广告位费）

### 数据模型变更

#### contract_monthly_fee 表新增字段

```sql
ALTER TABLE contract_monthly_fee
ADD COLUMN fee_source VARCHAR(20) DEFAULT 'CONTRACT' COMMENT '费用来源: CONTRACT-合同生成, MANUAL-手动录入' AFTER contract_id,
ADD COLUMN fee_type VARCHAR(20) DEFAULT 'NORMAL' COMMENT '费用类型: NORMAL-正常, ADJUST-调整, REDUCE-减免, SUPPLEMENT-补录' AFTER fee_source,
ADD COLUMN remark VARCHAR(500) DEFAULT NULL COMMENT '备注' AFTER fee_type,
ADD COLUMN created_by VARCHAR(50) DEFAULT NULL COMMENT '创建人' AFTER remark;
```

#### Entity 变更

```java
// ContractMonthlyFee.java 新增字段
@TableField("fee_source")
private String feeSource;  // CONTRACT / MANUAL

@TableField("fee_type")
private String feeType;    // NORMAL / ADJUST / REDUCE / SUPPLEMENT

@TableField("remark")
private String remark;

@TableField("created_by")
private String createdBy;
```

### 费用录入流程

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           费用录入流程                                    │
└─────────────────────────────────────────────────────────────────────────┘

  ┌──────────────┐
  │ 点击"费用录入"│
  └──────┬───────┘
         │
         ▼
  ┌──────────────────────────────────────────┐
  │           费用录入表单                    │
  │                                          │
  │  合同：[自动带出，不可改]                │
  │  费用项目：[下拉选择]                    │
  │  费用类型：○正常 ○调整 ○减免 ○补录      │
  │  计入月份：[2024-03]                     │
  │  出单日期：[2024-02-25]                  │
  │  应付截止：[2024-03-05]                  │
  │  费用金额：[      ] 元                   │
  │  备注：    [                              ]│
  └──────────────────────────────────────────┘
         │
         ▼
  ┌──────────────┐     ┌──────────────┐
  │ 保存并关闭   │ OR  │ 保存并生成账单│
  └──────┬───────┘     └──────┬───────┘
         │                    │
         ▼                    ▼
  仅保存费用记录      保存费用 + 立即生成账单
```

### 费用录入 API

```
POST /merchant/monthly-fee/manual

Request Body:
{
  "contractId": 123,
  "feeItemId": 1,           // 费用项目ID（关联 base_fee_item）
  "feeType": "ADJUST",      // NORMAL/ADJUST/REDUCE/SUPPLEMENT
  "yearMonth": "2024-03",   // 计入月份
  "billDate": "2024-02-25", // 出单日期
  "dueDate": "2024-03-05",  // 应付截止日
  "amount": 5000.00,        // 金额（正数=增收，负数=减免）
  "remark": "租金调整，补差价"
}

Response:
{
  "code": 200,
  "message": "费用录入成功",
  "data": {
    "id": 456,
    "feeSource": "MANUAL",
    "feeType": "ADJUST",
    ...
  }
}
```

### 费用来源标识

| 来源 | 标识 | 说明 |
|------|------|------|
| 合同生成 | `CONTRACT` | 根据合同分段配置自动生成 |
| 手动录入 | `MANUAL` | 财务人员手动录入 |

### 费用类型标识

| 类型 | 标识 | 金额方向 | 说明 |
|------|------|----------|------|
| 正常 | `NORMAL` | 正数 | 正常费用 |
| 调整 | `ADJUST` | 正数/负数 | 费用调整（可为增或减） |
| 减免 | `REDUCE` | 负数 | 费用减免 |
| 补录 | `SUPPLEMENT` | 正数 | 历史费用补录 |

---

## 2.6 手动生成账单（新增）

### 功能概述

费用录入后，可立即手动触发生成账单，使其参与收款。

### 触发场景

1. **费用录入后立即生成**：点击"保存并生成账单"
2. **批量生成**：在月度费用列表中选择多条，点击"生成账单"
3. **补录历史账单**：选择已有费用，生成对应的账单

### 手动生成账单 API

```
POST /merchant/payment-plan/generate-manual

Request Body:
{
  "contractId": 123,
  "monthlyFeeIds": [456, 457, 458],  // 指定要生成账单的费用ID
  // 或者
  "periodNum": 2,                     // 指定期数
  "yearMonth": "2024-03"              // 或者指定月份
}

Response:
{
  "code": 200,
  "message": "账单生成成功",
  "data": {
    "billNo": "BILL-202403-0012",
    "planAmount": 8500.00,
    "feeCount": 3
  }
}
```

### 生成逻辑

```
generateManualPlan(contractId, monthlyFeeIds):
│
├─ 1. 获取指定的月度费用记录
│
├─ 2. 校验：
│   ├─ 费用是否属于同一合同
│   ├─ 费用是否已生成账单（通过 monthlyFeeId 关联）
│   └─ 费用是否已收款（部分/全部）
│
├─ 3. 判断生成模式：
│   │
│   ├─ 模式A：追加到已有账单
│   │   IF 存在同一期数的未付款账单 THEN
│   │       更新账单金额 = 原金额 + 新费用
│   │       标记费用已关联该账单
│   │
│   └─ 模式B：创建新账单
│       创建新的 ContractPaymentPlan
│       billNo = BillNoGenerator.generate()
│       planAmount = SUM(费用金额)
│       status = PENDING
│
└─ 4. 返回生成结果
```

### 费用与账单关联

```
┌──────────────────┐         ┌──────────────────┐
│ ContractMonthlyFee│ ──N:1──│ContractPaymentPlan│
├──────────────────┤         ├──────────────────┤
│ id               │         │ id               │
│ contractId       │         │ planAmount       │
│ feeItemName      │         │ paidAmount       │
│ actualAmount     │         │ status           │
│ paymentPlanId ───┼────────▶│ ...              │
│ ...              │         └──────────────────┘
└──────────────────┘
```

新增字段：
```sql
ALTER TABLE contract_monthly_fee
ADD COLUMN payment_plan_id BIGINT DEFAULT NULL COMMENT '关联的应付计划ID' AFTER period_num;

ALTER TABLE contract_payment_plan
ADD COLUMN fee_source VARCHAR(20) DEFAULT 'CONTRACT' COMMENT '账单来源: CONTRACT-合同生成, MANUAL-手动生成, MIXED-混合' AFTER bill_no;
```

---

## 2.7 批量费用录入（新增）

### 功能概述

支持批量为多个商户/合同录入费用，适用于：
- **批量减免**：如疫情减免、节假日优惠
- **批量调整**：如租金普调
- **批量补录**：历史数据批量导入

### 界面设计

```
┌─────────────────────────────────────────────────────────────────────────────┐
│ 批量费用录入                                                                 │
├─────────────────────────────────────────────────────────────────────────────┤
│ 步骤1：选择合同/商户                                                         │
│ ┌─────────────────────────────────────────────────────────────────────────┐ │
│ │ 筛选：[楼层▼] [业态▼] [商户名称] [搜索]                                  │ │
│ ├─────────────────────────────────────────────────────────────────────────┤ │
│ │ □ 全选    合同编号    商户名称    铺位    楼层    业态    月租金         │ │
│ │ ☑         HT-001     星巴克      A-101   1F      餐饮    32,000        │ │
│ │ ☑         HT-002     优衣库      B-205   2F      零售    128,000       │ │
│ │ ☑         HT-003     华为店      C-108   1F      数码    86,000        │ │
│ │ ☐         HT-004     喜茶        A-105   1F      餐饮    52,000        │ │
│ │ ...已选择 3 个合同                                                       │ │
│ └─────────────────────────────────────────────────────────────────────────┘ │
│                                                                              │
│ 步骤2：设置费用信息                                                          │
│ ┌─────────────────────────────────────────────────────────────────────────┐ │
│ │ 费用项目：[租金调整        ▼]    费用类型：○正常 ○调整 ●减免 ○补录     │ │
│ │ 计入月份：[2024-03]                  出单日期：[2024-02-25]             │ │
│ │ 应付截止：[2024-03-05]                                                          │ │
│ │                                                                       │ │
│ │ 金额模式：●统一金额 ○按比例 ○按面积                                    │ │
│ │ 金额/比例：[-1000.00        ] 元  （负数表示减免）                      │ │
│ │                                                                       │ │
│ │ 备注：[春节营业减免                                          ]         │ │
│ └─────────────────────────────────────────────────────────────────────────┘ │
│                                                                              │
│ 预览：将为 3 个合同录入费用，合计金额：-3,000.00 元                           │
│                                                                              │
│                                               [取消]  [确认录入]            │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 批量录入 API

```
POST /merchant/monthly-fee/batch

Request Body:
{
  "contractIds": [1, 2, 3],          // 合同ID列表
  "feeItemId": 1,                    // 费用项目
  "feeType": "REDUCE",               // 费用类型
  "yearMonth": "2024-03",            // 计入月份
  "billDate": "2024-02-25",          // 出单日期
  "dueDate": "2024-03-05",           // 应付截止日
  "amountMode": "FIXED",             // 金额模式: FIXED-固定, RATIO-按比例, AREA-按面积
  "amount": -1000.00,                // 金额（负数=减免）
  "remark": "春节营业减免"
}

Response:
{
  "code": 200,
  "message": "批量录入成功",
  "data": {
    "successCount": 3,
    "failCount": 0,
    "totalAmount": -3000.00
  }
}

权限标识：merchant:monthlyFee:batch
```

### 金额模式说明

| 模式 | 标识 | 计算方式 | 示例 |
|------|------|----------|------|
| 统一金额 | FIXED | 所有合同使用相同金额 | 每户减免1000元 |
| 按比例 | RATIO | 按当前租金 × 比例 | 减免10% |
| 按面积 | AREA | 按面积 × 单价 | 每平米减免5元 |

---

## 2.8 Excel批量导入（新增）

### 功能概述

支持通过Excel模板批量导入费用数据，适用于大批量数据处理。

### 导入流程

```
┌─────────────────────────────────────────────────────────────────────────────┐
│ Excel批量导入                                                                │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ┌───────────────┐    ┌───────────────┐    ┌───────────────┐              │
│  │ 1.下载模板    │ ──▶│ 2.填写数据    │ ──▶│ 3.上传导入    │              │
│  │               │    │               │    │               │              │
│  │ [下载模板]    │    │ 按格式填写    │    │ [选择文件]    │              │
│  └───────────────┘    └───────────────┘    └───────────────┘              │
│                                                      │                      │
│                                                      ▼                      │
│                                            ┌───────────────┐              │
│                                            │ 4.校验结果    │              │
│                                            │               │              │
│                                            │ 成功: 98条    │              │
│                                            │ 失败: 2条     │              │
│                                            │ [查看错误]    │              │
│                                            └───────────────┘              │
│                                                      │                      │
│                                                      ▼                      │
│                                            [取消] [确认导入]               │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Excel模板格式

| 列名 | 字段 | 必填 | 说明 | 示例 |
|------|------|------|------|------|
| A | 合同编号 | 是 | 系统中的合同编号 | HT-20240115-008 |
| B | 商户名称 | 否 | 用于核对 | 星巴克咖啡 |
| C | 费用项目 | 是 | 费用项目名称 | 租金 |
| D | 费用类型 | 是 | 正常/调整/减免/补录 | 减免 |
| E | 计入月份 | 是 | 格式：YYYY-MM | 2024-03 |
| F | 出单日期 | 是 | 格式：YYYY-MM-DD | 2024-02-25 |
| G | 应付截止日 | 是 | 格式：YYYY-MM-DD | 2024-03-05 |
| H | 金额 | 是 | 数字，负数为减免 | -1000.00 |
| I | 备注 | 否 | 备注信息 | 春节减免 |

### 导入 API

#### 下载模板

```
GET /merchant/monthly-fee/template

Response: Excel文件下载
```

#### 校验导入数据

```
POST /merchant/monthly-fee/import/validate
Content-Type: multipart/form-data

Request:
  file: Excel文件

Response:
{
  "code": 200,
  "data": {
    "totalRows": 100,
    "validRows": 98,
    "invalidRows": 2,
    "errors": [
      {
        "row": 5,
        "contractNo": "HT-999",
        "error": "合同编号不存在"
      },
      {
        "row": 23,
        "contractNo": "HT-008",
        "error": "金额格式错误"
      }
    ],
    "preview": [
      {
        "row": 1,
        "contractNo": "HT-001",
        "merchantName": "星巴克",
        "feeItem": "租金",
        "feeType": "REDUCE",
        "yearMonth": "2024-03",
        "amount": -1000.00
      }
      // ... 前10条预览
    ]
  }
}
```

#### 确认导入

```
POST /merchant/monthly-fee/import/confirm

Request Body:
{
  "importId": "temp_uuid_xxx",    // 校验时返回的临时ID
  "generateBill": true            // 是否立即生成账单
}

Response:
{
  "code": 200,
  "message": "导入成功",
  "data": {
    "successCount": 98,
    "failCount": 0,
    "totalAmount": -98000.00,
    "generatedBills": 98          // 生成的账单数
  }
}

权限标识：merchant:monthlyFee:import
```

### 导入校验规则

| 字段 | 校验规则 |
|------|----------|
| 合同编号 | 必须存在且状态为ACTIVE |
| 费用项目 | 必须在 base_fee_item 中存在 |
| 费用类型 | 只能是：正常/调整/减免/补录 |
| 计入月份 | 格式 YYYY-MM |
| 日期 | 格式 YYYY-MM-DD，出单日 < 应付截止日 |
| 金额 | 数字，最多2位小数 |

---

## 三、接口契约

### 3.1 新增/修改的 API

#### 费用录入（新增）

```
POST /merchant/monthly-fee/manual

Request Body:
{
  "contractId": 123,
  "feeItemId": 1,
  "feeType": "ADJUST",
  "yearMonth": "2024-03",
  "billDate": "2024-02-25",
  "dueDate": "2024-03-05",
  "amount": 5000.00,
  "remark": "租金调整"
}

权限标识：merchant:monthlyFee:manual
```

#### 手动生成账单（新增）

```
POST /merchant/payment-plan/generate-manual

Request Body:
{
  "contractId": 123,
  "monthlyFeeIds": [456, 457]
}

权限标识：merchant:paymentPlan:manual
```

#### 全局账单分页查询（新增）

```
GET /merchant/payment-plan/page

Query Params:
  - page: int (默认1)
  - size: int (默认20)
  - status: String (PENDING/PAID/PARTIAL/OVERDUE)
  - contractNo: String (模糊搜索)
  - merchantName: String (模糊搜索)
  - dueDateStart: String (YYYY-MM-DD)
  - dueDateEnd: String (YYYY-MM-DD)

Response:
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": "...",
        "billNo": "BILL-202603-0001",
        "contractId": "...",
        "contractNo": "HT-20260301-001",
        "merchantName": "星巴克",
        "assetName": "A区1F-101",
        "periodNum": 1,
        "billDate": "2026-02-25",
        "dueDate": "2026-03-05",
        "periodStart": "2026-03-01",
        "periodEnd": "2026-05-31",
        "planAmount": 32100.00,
        "paidAmount": 0.00,
        "lateFeeAmount": 0.00,
        "overdueDays": 0,
        "status": "PENDING"
      }
    ],
    "total": 100,
    "page": 1,
    "size": 20
  }
}
```

权限标识：`merchant:paymentPlan:list`

#### 全局逾期汇总（新增）

```
GET /merchant/payment-plan/overdue-summary

Response:
{
  "code": 200,
  "data": {
    "totalOverdueAmount": 150000.00,
    "overdueCount": 12,
    "totalLateFee": 3200.00,
    "topOverdueContracts": [
      { "contractNo": "...", "merchantName": "...", "overdueAmount": 50000 }
    ]
  }
}
```

权限标识：`merchant:paymentPlan:list`

### 3.2 现有接口修改

#### generatePaymentPlan 增强

```
POST /merchant/payment-plan/generate/{contractId}

变更:
  - 增加已收款校验逻辑
  - 生成时填充 billNo、contractNo、merchantName、assetName 冗余字段
  - 跳过 planAmount=0 的空期

错误响应 (新增):
  - 400: "存在已收款的账单，不能重新生成"
```

#### generateMonthlyFee 修复

```
POST /merchant/monthly-fee/generate/{contractId}

变更:
  - 修复面积参数传入
  - 修复递增计算逻辑
  - 无 API 签名变更，仅内部逻辑修复
```

---

## 四、前端组件设计

### 4.1 组件层次

```
contract/index.vue (合同详情)
├── tabs/BasicInfo.vue (基础信息Tab)
├── tabs/RentTerms.vue (租金条款Tab)
├── tabs/PeriodConfig.vue (分段配置Tab)
│   └── PeriodCard.vue (分段卡片)
├── tabs/MonthlyFeeTable.vue (月度费用Tab) ← 完善
│   └── MonthlyFeeSummary.vue (费用汇总卡片) ← 新建
├── tabs/PaymentPlanTab.vue (收付计划Tab) ← 完善
│   ├── PaymentSummaryCards.vue (汇总卡片) ← 新建
│   └── PaymentDialog.vue (收款弹窗) ← 新建
└── tabs/ContractTerms.vue (合同条款Tab)

billing/index.vue (独立账单管理页面) ← 新建
├── BillingSummaryCards.vue (全局汇总) ← 新建
└── PaymentDialog.vue (收款弹窗) ← 复用
```

### 4.2 MonthlyFeeTable.vue 详细设计

**Props:**
```javascript
props: {
  contractId: { type: [String, Number], required: true },
  leaseArea: { type: [String, Number], default: 0 },
  readonly: { type: Boolean, default: false }
}
```

**数据结构:**
```javascript
const tableData = ref([])          // 原始月度费用列表
const groupedData = ref([])        // 按年月分组后的展示数据
const summaryData = ref({
  totalOriginal: 0,
  totalActual: 0,
  totalFree: 0,
  feeItemSummary: []
})
const loading = ref(false)
const hasData = ref(false)
```

**核心方法:**
```javascript
// 加载数据
async function loadData() {
  const res = await getMonthlyFeeByContract(contractId)
  tableData.value = res.data
  hasData.value = tableData.value.length > 0
  computeSummary()
}

// 生成月度费用
async function handleGenerate() {
  await ElMessageBox.confirm(
    hasData.value ? t('merchant.contract.monthlyFee.regenerateConfirm') : t('merchant.contract.monthlyFee.generateConfirm'),
    t('common.tip')
  )
  await generateMonthlyFee(contractId)
  ElMessage.success(t('merchant.contract.monthlyFee.generateSuccess'))
  loadData()
}

// 导出 Excel
async function handleExport() {
  await exportMonthlyFee(contractId)
}
```

**表格列:**
```javascript
const columns = computed(() => [
  { field: 'yearMonth', title: t('merchant.contract.monthlyFee.yearMonth'), width: 100 },
  { field: 'feeItemName', title: t('merchant.contract.monthlyFee.feeItem'), width: 120 },
  { field: 'calcType', title: t('merchant.contract.monthlyFee.calcType'), width: 100 },
  { field: 'originalAmount', title: t('merchant.contract.monthlyFee.originalAmount'), width: 120, align: 'right' },
  { field: 'actualAmount', title: t('merchant.contract.monthlyFee.actualAmount'), width: 120, align: 'right' },
  { field: 'isFree', title: t('merchant.contract.monthlyFee.isFree'), width: 80, slots: 'isFree' },
  { field: 'isIncreaseApplied', title: t('merchant.contract.monthlyFee.increase'), width: 80, slots: 'increase' },
  { field: 'actualDays', title: t('merchant.contract.monthlyFee.days'), width: 80 },
])
```

### 4.3 PaymentPlanTab.vue 详细设计

**数据结构:**
```javascript
const planList = ref([])
const summary = ref({
  totalPlanAmount: 0,
  totalPaidAmount: 0,
  remainingAmount: 0,
  totalLateFee: 0,
  overdueCount: 0,
  totalPlans: 0,
  statusCount: {}
})
const showPaymentDialog = ref(false)
const currentPlan = ref(null)
```

**收款弹窗 PaymentDialog:**
```javascript
// Props
props: {
  visible: Boolean,
  plan: Object
}

// 表单
const form = ref({
  paidAmount: null,
  lateFeeAmount: 0,
  remark: ''
})

// 提交
async function handleSubmit() {
  await registerPayment(plan.id, form.value.paidAmount, form.value.lateFeeAmount)
  ElMessage.success(t('merchant.contract.paymentPlan.paySuccess'))
  emit('success')
}
```

### 4.4 billing/index.vue 详细设计

**页面布局:**
```
┌────────────────────────────────────────────────────────────┐
│ 页面标题: 账单管理                                         │
├────────────────────────────────────────────────────────────┤
│ 搜索区域 (el-form inline)                                  │
│ [合同编号] [商户名称] [状态下拉] [日期范围] [搜索] [重置]  │
├────────────────────────────────────────────────────────────┤
│ 汇总卡片 (4个 el-card)                                     │
│ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐      │
│ │ 应收总额  │ │ 已收金额  │ │ 待收余额  │ │ 逾期金额  │      │
│ │ ¥120,000 │ │ ¥80,000  │ │ ¥40,000  │ │ ¥10,000  │      │
│ └──────────┘ └──────────┘ └──────────┘ └──────────┘      │
├────────────────────────────────────────────────────────────┤
│ vxe-toolbar [导出] [打印] [刷新逾期]                       │
├────────────────────────────────────────────────────────────┤
│ vxe-table                                                  │
│ 账单编号│合同编号│商户│铺位│周期│应付│已付│滞纳金│状态│操作 │
│ ...                                                        │
├────────────────────────────────────────────────────────────┤
│ vxe-pager                                                  │
└────────────────────────────────────────────────────────────┘
```

**技术选型**：使用 `vxe-table`（跨合同查询、数据量大、需要导出/打印功能）

---

## 五、数据模型变更

### 5.1 contract_payment_plan 新增字段

```sql
ALTER TABLE contract_payment_plan
ADD COLUMN bill_no VARCHAR(32) DEFAULT NULL COMMENT '账单编号' AFTER id,
ADD COLUMN contract_no VARCHAR(32) DEFAULT NULL COMMENT '合同编号(冗余)' AFTER contract_id,
ADD COLUMN merchant_name VARCHAR(100) DEFAULT NULL COMMENT '商户名称(冗余)' AFTER contract_no,
ADD COLUMN asset_name VARCHAR(200) DEFAULT NULL COMMENT '铺位名称(冗余)' AFTER merchant_name;

ALTER TABLE contract_payment_plan
ADD UNIQUE INDEX uk_bill_no (bill_no),
ADD INDEX idx_contract_no (contract_no);
```

### 5.2 Entity 变更

```java
// ContractPaymentPlan.java 新增字段
@TableField("bill_no")
private String billNo;

@TableField("contract_no")
private String contractNo;

@TableField("merchant_name")
private String merchantName;

@TableField("asset_name")
private String assetName;
```

---

## 六、异常处理策略

| 场景 | 处理方式 |
|------|----------|
| 合同无分段配置时生成 | 提示"请先配置分段" |
| 合同无费用项时生成 | 提示"请先配置费用项" |
| 已有收款记录时重新生成 | 拦截并提示"存在已收款账单，不能重新生成" |
| 收款金额超出应付金额 | 允许（预收），但给出确认提示 |
| 月度费用为空时生成应付计划 | 提示"请先生成月度费用分解" |
| 合同面积为空 | 使用 1 作为默认值，但日志 warn |

---

## 七、权限设计

### 新增权限标识

| 权限标识 | 说明 | 菜单/按钮 |
|----------|------|-----------|
| `merchant:billing:list` | 账单管理-查看 | 菜单级 |
| `merchant:billing:pay` | 账单管理-收款 | 按钮级 |
| `merchant:billing:export` | 账单管理-导出 | 按钮级 |
| `merchant:monthlyFee:generate` | 月度费用-生成 | 按钮级（已有） |
| `merchant:paymentPlan:generate` | 收付计划-生成 | 按钮级（已有） |
| `merchant:paymentPlan:pay` | 收付计划-收款 | 按钮级（已有） |

### 菜单配置 SQL

```sql
-- 在招商管理下新增"账单管理"菜单
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms)
VALUES ('账单管理', {招商管理parentId}, 8, 'billing', 'merchant/billing/index', 'C', '0', '0', 'merchant:billing:list');
```

---

## 八、i18n 键值规划

### 新增 i18n 命名空间

```
merchant.contract.monthlyFee.*   — 月度费用相关（已有部分）
merchant.contract.paymentPlan.*  — 收付计划相关（已有部分）
merchant.billing.*               — 独立账单管理页面（新增）
```

### 需要新增的 Key 清单

```javascript
// merchant.contract.monthlyFee
generateConfirm: '确认生成月度费用分解表？',
regenerateConfirm: '重新生成将覆盖现有数据，确认继续？',
generateSuccess: '月度费用生成成功',
noPeriodsWarning: '请先配置合同分段',
exportSuccess: '导出成功',

// merchant.contract.paymentPlan
generateConfirm: '确认生成应收应付计划？',
regenerateConfirm: '重新生成将覆盖现有计划数据，确认继续？',
generateSuccess: '应收应付计划生成成功',
hasPaidWarning: '存在已收款的账单，不能重新生成',
noMonthlyFeeWarning: '请先生成月度费用分解',
payTitle: '登记收款',
paySuccess: '收款登记成功',
refreshOverdue: '刷新逾期状态',
overdueUpdated: '逾期状态已更新',

// merchant.billing
title: '账单管理',
billNo: '账单编号',
contractNo: '合同编号',
merchantName: '商户名称',
assetName: '铺位',
planAmount: '应付金额',
paidAmount: '已付金额',
lateFee: '滞纳金',
overdueDays: '逾期天数',
dueDate: '应付截止日',
periodRange: '费用周期',
// ... 汇总卡片
totalPlan: '应收总额',
totalPaid: '已收金额',
remaining: '待收余额',
totalOverdue: '逾期金额',
```
