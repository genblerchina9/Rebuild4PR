# 联营合同功能模块 - 架构设计文档

> 版本: v1.1
> 日期: 2026-03-28
> 基于共识文档: CONSENSUS_联营合同.md
> UI原型: prototype/joint-contract.html

---

## 〇、UI设计要点

### 0.1 结算标准Tab - 核心交互设计

#### 结算模式
三种模式通过下拉选择：
- `COMMISSION` - 纯扣率
- `SALES_GUARANTEE` - 销售保底
- `GROSS_PROFIT_GUARANTEE` - 毛利保底

#### 保底/目标档数设置
- **保底档数**: 0-5档可选
- **目标档数**: 0-5档可选
- 档数选择后，时间段分解表格动态生成对应列（保底1、保底2...、目标1、目标2...）

#### 时间段分解
- 按年度拆分，每个年度可设置开始/结束日期
- 根据档数动态生成保底/目标列
- 每档包含：月销售额 + 扣率%
- 支持自动分解到月度

#### 扣率设置（重点）
**设计原则**：用户自定义扣率名称，不与品牌绑定

| 列名 | 说明 |
|------|------|
| 扣率名称 | 用户自定义，如"扣率1-主品牌"、"扣率2-副品牌"、"扣率3-促销品" |
| 适用阶段 | 下拉选择，显示具体时间段："全部阶段" / "第1年 (2024-01-01~2024-12-31)" / ... |
| 阶梯金额 | 文本输入，如"≤50万"、">50万"、"全额" |
| 扣率 | 数字输入 + % 后缀 |

**交互方式**：
- 直接在表格中行内编辑，不使用弹窗
- 同一扣率名称可有多行（表示阶梯扣率）
- 扣率名称相同的行在视觉上合并显示（首行加粗显示名称）

**示例数据**：
```
| 扣率1-主品牌 | 全部阶段         | ≤50万  | 15% |
|              |                  | >50万  | 13% |
| 扣率2-副品牌 | 全部阶段         | 全额   | 12% |
| 扣率3-促销品 | 第1年 (2024-...) | 全额   | 8%  |
```

#### 月度分解明细
- 按月展示保底/目标值
- 区间清算：年末清算勾选
- 累计清算：合同终止时清算勾选

---

## 一、系统架构图

```mermaid
flowchart TB
    subgraph Frontend["前端 - Vue3 + Element Plus"]
        A1[联营合同列表页]
        A2[合同创建/编辑页]
        A3[结算标准Tab(含阶梯扣率)]
        A4[收费信息Tab]
        A6[结算单列表页]
        A7[结算单详情页]
        A8[销售数据录入弹窗]
    end

    subgraph Backend["后端 - Spring Boot"]
        B1[JointContractController]
        B2[JointContractService]
        B3[JointSettlementService]
        B4[JointSalesService]
        B5[JointCommissionCalculator]
    end

    subgraph Database["数据库 - MySQL"]
        D1[(joint_contract)]
        D2[(joint_contract_shop)]
        D3[(joint_guarantee_period)]
        D4[(joint_guarantee_monthly)]
        D5[(joint_commission_tier)]
        D6[(joint_payment_fee)]
        D7[(joint_settlement)]
        D8[(merchant_deposit<br/>复用)]
    end

    subgraph Workflow["工作流引擎"]
        W1[ProcessEngine]
        W2[WorkflowNotificationListener]
    end

    A1 --> B1
    A2 --> B1
    A3 --> B2
    A4 --> B2
    A5 --> B2
    A6 --> B3
    A7 --> B3
    A8 --> B4

    B1 --> B2
    B2 --> D1
    B2 --> D2
    B2 --> D3
    B2 --> D4
    B2 --> D5
    B2 --> D6
    B3 --> D7
    B4 --> D4
    B5 --> D5

    B2 --> W1
    W1 --> W2
```

---

## 二、模块依赖关系

```mermaid
graph LR
    A[联营合同模块] --> B[商户模块]
    A --> C[品牌模块]
    A --> D[铺位模块]
    A --> E[保证金模块]
    A --> F[工作流模块]
    A --> G[通知模块]

    H[结算单模块] --> A
    H --> I[销售数据服务]
    H --> J[扣率计算器]
```

---

## 三、核心类设计

### 3.1 包结构

```
com.mallmanagesystem.joint
├── controller
│   ├── JointContractController.java
│   └── JointSettlementController.java
├── service
│   ├── JointContractService.java
│   ├── JointContractServiceImpl.java
│   ├── JointSettlementService.java
│   ├── JointSettlementServiceImpl.java
│   ├── JointSalesService.java
│   └── JointSalesServiceImpl.java
├── mapper
│   ├── JointContractMapper.java
│   ├── JointContractShopMapper.java
│   ├── JointGuaranteePeriodMapper.java
│   ├── JointGuaranteeMonthlyMapper.java
│   ├── JointCommissionRateMapper.java
│   ├── JointPaymentFeeMapper.java
│   └── JointSettlementMapper.java
├── entity
│   ├── JointContract.java
│   ├── JointContractShop.java
│   ├── JointGuaranteePeriod.java
│   ├── JointGuaranteeMonthly.java
│   ├── JointCommissionRate.java        // 扣率设置（用户自定义）
│   ├── JointPaymentFee.java
│   └── JointSettlement.java
├── dto
│   ├── JointContractCreateDTO.java
│   ├── JointContractUpdateDTO.java
│   ├── JointContractDetailVO.java
│   ├── JointContractListVO.java
│   ├── JointGuaranteePeriodDTO.java
│   ├── JointGuaranteeMonthlyDTO.java
│   ├── JointCommissionRateDTO.java
│   ├── JointPaymentFeeDTO.java
│   ├── JointSettlementCreateDTO.java
│   ├── JointSettlementDetailVO.java
│   └── SalesDataInputDTO.java
└── calculator
    └── JointCommissionCalculator.java
```

### 3.2 核心服务接口

#### JointContractService

```java
public interface JointContractService extends IService<JointContract> {

    // 分页查询
    PageResult<JointContractListVO> getPage(JointContractQueryDTO query);

    // 创建合同
    Long createContract(JointContractCreateDTO dto);

    // 更新合同
    void updateContract(JointContractUpdateDTO dto);

    // 删除合同（草稿状态）
    void deleteContract(Long id);

    // 获取详情
    JointContractDetailVO getDetail(Long id);

    // 提交审批
    void submitForApproval(Long id);

    // 续签合同
    Long renewContract(Long sourceId, JointContractCreateDTO dto);

    // 变更合同
    Long changeContract(Long sourceId, JointContractUpdateDTO dto);

    // 终止合同
    void terminateContract(Long id, String reason);

    // 获取合同关联的铺位列表
    List<JointContractShop> getContractShops(Long contractId);

    // 保存合同铺位关联
    void saveContractShops(Long contractId, List<Long> shopIds);

    // 获取保底区段列表
    List<JointGuaranteePeriod> getGuaranteePeriods(Long contractId);

    // 保存保底区段
    void saveGuaranteePeriods(Long contractId, List<JointGuaranteePeriodDTO> periods);

    // 生成月度分解
    void generateMonthlyBreakdown(Long contractId);

    // 获取月度分解列表
    List<JointGuaranteeMonthly> getMonthlyBreakdown(Long contractId);

    // 获取扣率设置列表
    List<JointCommissionRate> getCommissionRates(Long contractId);

    // 保存扣率设置
    void saveCommissionRates(Long contractId, List<JointCommissionRateDTO> rates);

    // 获取支付手续费配置
    List<JointPaymentFee> getPaymentFees(Long contractId);

    // 保存支付手续费
    void savePaymentFees(Long contractId, List<JointPaymentFeeDTO> fees);
}
```

#### JointSettlementService

```java
public interface JointSettlementService extends IService<JointSettlement> {

    // 分页查询结算单
    PageResult<JointSettlementListVO> getPage(JointSettlementQueryDTO query);

    // 生成月度结算单
    void generateMonthlySettlement(String yearMonth);

    // 手动生成单个合同结算单
    Long generateSettlement(Long contractId, String yearMonth);

    // 获取结算单详情
    JointSettlementDetailVO getDetail(Long id);

    // 确认结算单
    void confirmSettlement(Long id);

    // 执行清算
    void executeSettlement(Long id, BigDecimal adjustmentAmount, String remark);

    // 标记已支付
    void markAsPaid(Long id, String paymentVoucher);

    // 获取待清算列表
    List<JointSettlement> getPendingSettlements(Long contractId);
}
```

#### JointSalesService

```java
public interface JointSalesService {

    // 录入销售数据
    void inputSalesData(SalesDataInputDTO dto);

    // 批量录入销售数据
    void batchInputSalesData(List<SalesDataInputDTO> dtoList);

    // 获取月度销售数据
    JointGuaranteeMonthly getMonthlySales(Long contractId, String yearMonth);

    // 获取合同年度销售汇总
    SalesSummaryVO getAnnualSalesSummary(Long contractId, Integer year);
}
```

#### JointCommissionCalculator

```java
@Component
public class JointCommissionCalculator {

    // 计算单月分成
    public CommissionResult calculate(
        JointContract contract,
        JointGuaranteeMonthly monthly,
        BigDecimal actualSales
    );

    // 应用阶梯扣率
    public BigDecimal applyTieredRate(
        List<JointCommissionRate> rates,
        BigDecimal sales
    );

    // 计算清算金额
    public SettlementResult calculateSettlement(
        Long contractId,
        String periodType,
        Integer periodIndex
    );
}
```

---

## 三点五、核心实体定义

### JointCommissionRate（扣率设置）

```java
/**
 * 扣率设置实体
 * 支持用户自定义扣率名称，不绑定品牌
 */
@Data
@TableName("joint_commission_rate")
public class JointCommissionRate implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 合同ID */
    private Long contractId;

    /** 扣率名称（如：扣率1-主品牌、扣率2-副品牌、扣率3-促销品） */
    private String rateName;

    /** 扣率分组（用于关联同一扣率的不同阶梯） */
    private Integer rateGroup;

    /** 适用阶段（"全部阶段" 或 "第1年 (2024-01-01~2024-12-31)"） */
    private String applicableStage;

    /** 阶梯金额描述（≤50万、>50万、全额） */
    private String tierAmount;

    /** 阶梯序号（同一rateName内的排序） */
    private Integer tierIndex;

    /** 扣率（%） */
    private BigDecimal commissionRate;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

### JointCommissionRateDTO（扣率设置DTO）

```java
/**
 * 扣率设置DTO - 前端提交
 */
@Data
public class JointCommissionRateDTO {

    /** 扣率名称 */
    @NotBlank(message = "扣率名称不能为空")
    private String rateName;

    /** 扣率分组 */
    private Integer rateGroup;

    /** 适用阶段 */
    @NotBlank(message = "适用阶段不能为空")
    private String applicableStage;

    /** 阶梯金额描述 */
    private String tierAmount;

    /** 阶梯序号 */
    private Integer tierIndex;

    /** 扣率（%） */
    @NotNull(message = "扣率不能为空")
    @DecimalMin(value = "0", message = "扣率不能小于0")
    @DecimalMax(value = "100", message = "扣率不能大于100")
    private BigDecimal commissionRate;
}
```

---

## 四、接口契约定义

### 4.1 联营合同接口

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | `/api/joint-contract/page` | 分页查询 | `joint:contract:list` |
| GET | `/api/joint-contract/{id}` | 获取详情 | `joint:contract:query` |
| POST | `/api/joint-contract/create` | 创建合同 | `joint:contract:add` |
| PUT | `/api/joint-contract/update` | 更新合同 | `joint:contract:edit` |
| DELETE | `/api/joint-contract/{id}` | 删除合同 | `joint:contract:delete` |
| POST | `/api/joint-contract/{id}/submit` | 提交审批 | `joint:contract:submit` |
| POST | `/api/joint-contract/{id}/renew` | 续签合同 | `joint:contract:renew` |
| POST | `/api/joint-contract/{id}/change` | 变更合同 | `joint:contract:change` |
| POST | `/api/joint-contract/{id}/terminate` | 终止合同 | `joint:contract:terminate` |
| GET | `/api/joint-contract/{id}/shops` | 获取关联铺位 | `joint:contract:query` |
| POST | `/api/joint-contract/{id}/shops` | 保存关联铺位 | `joint:contract:edit` |
| GET | `/api/joint-contract/{id}/periods` | 获取保底区段 | `joint:contract:query` |
| POST | `/api/joint-contract/{id}/periods` | 保存保底区段 | `joint:contract:edit` |
| POST | `/api/joint-contract/{id}/generate-monthly` | 生成月度分解 | `joint:contract:edit` |
| GET | `/api/joint-contract/{id}/monthly` | 获取月度分解 | `joint:contract:query` |
| GET | `/api/joint-contract/{id}/rates` | 获取扣率设置 | `joint:contract:query` |
| POST | `/api/joint-contract/{id}/rates` | 保存扣率设置 | `joint:contract:edit` |
| GET | `/api/joint-contract/{id}/payment-fees` | 获取支付手续费 | `joint:contract:query` |
| POST | `/api/joint-contract/{id}/payment-fees` | 保存支付手续费 | `joint:contract:edit` |

### 4.2 结算单接口

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | `/api/joint-settlement/page` | 分页查询 | `joint:settlement:list` |
| GET | `/api/joint-settlement/{id}` | 获取详情 | `joint:settlement:query` |
| POST | `/api/joint-settlement/generate` | 生成月度结算单 | `joint:settlement:generate` |
| POST | `/api/joint-settlement/{id}/confirm` | 确认结算单 | `joint:settlement:confirm` |
| POST | `/api/joint-settlement/{id}/settle` | 执行清算 | `joint:settlement:settle` |
| POST | `/api/joint-settlement/{id}/pay` | 标记已支付 | `joint:settlement:pay` |

### 4.3 销售数据接口

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | `/api/joint-sales/input` | 录入销售数据 | `joint:sales:input` |
| POST | `/api/joint-sales/batch-input` | 批量录入 | `joint:sales:input` |
| GET | `/api/joint-sales/monthly/{contractId}/{yearMonth}` | 获取月度数据 | `joint:sales:query` |

---

## 五、数据流图

### 5.1 合同创建流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant F as 前端
    participant B as 后端
    participant DB as 数据库
    participant W as 工作流

    U->>F: 填写合同信息
    F->>B: POST /api/joint-contract/create
    B->>DB: 保存 joint_contract
    B->>DB: 保存 joint_contract_shop (多铺位)
    B->>DB: 保存 joint_guarantee_period (保底区段)
    B->>B: generateMonthlyBreakdown()
    B->>DB: 保存 joint_guarantee_monthly (月度分解)
    B->>DB: 保存 joint_commission_rate (扣率设置)
    B->>DB: 保存 joint_payment_fee (支付手续费)
    B-->>F: 返回合同ID
    F-->>U: 创建成功
```

### 5.2 结算单生成流程

```mermaid
sequenceDiagram
    participant S as 定时任务/手动触发
    participant B as 后端
    participant DB as 数据库
    participant C as 计算器

    S->>B: generateMonthlySettlement(yearMonth)
    B->>DB: 查询生效中的联营合同
    loop 每个合同
        B->>DB: 查询 joint_guarantee_monthly (获取actual_sales)
        B->>C: calculate() 计算分成
        C->>C: applyTieredRate() 应用阶梯扣率
        C-->>B: 返回计算结果
        B->>DB: 保存 joint_settlement
    end
```

---

## 六、异常处理策略

| 异常类型 | 处理方式 | HTTP状态码 |
|---------|---------|-----------|
| 合同不存在 | 抛出 BusinessException | 404 |
| 合同状态不允许操作 | 抛出 BusinessException | 400 |
| 保底区段时间重叠 | 抛出 BusinessException | 400 |
| 销售数据缺失 | 抛出 BusinessException | 400 |
| 结算单已存在 | 抛出 BusinessException | 409 |
| 权限不足 | Spring Security 自动处理 | 403 |

---

## 七、前端路由配置

```javascript
// router/modules/joint.js
{
  path: '/joint',
  component: Layout,
  meta: { title: '联营管理', icon: 'briefcase' },
  children: [
    {
      path: 'contract',
      name: 'JointContract',
      component: () => import('@/views/joint/contract/index.vue'),
      meta: { title: '联营合同', icon: 'file-text' }
    },
    {
      path: 'settlement',
      name: 'JointSettlement',
      component: () => import('@/views/joint/settlement/index.vue'),
      meta: { title: '联营结算', icon: 'calculator' }
    }
  ]
}
```

---

## 八、通知模板注册

在 `NotificationTemplateRegistry.init()` 中新增：

```java
// 联营合同审批通知
register(NotificationTemplate.builder()
    .key("JOINT_CONTRACT_SUBMITTED")
    .type("APPROVAL")
    .titlePattern("联营合同审批 - {bizNo}")
    .contentPattern("联营合同 {bizNo} 已提交审批，请及时处理")
    .linkPattern("/joint/contract?id={bizId}")
    .recipientRoles(Arrays.asList("admin", "recruitment_manager"))
    .notifyCreator(false)
    .priority("HIGH")
    .bizType("JOINT_CONTRACT")
    .build());

register(NotificationTemplate.builder()
    .key("JOINT_CONTRACT_APPROVED")
    .type("BUSINESS")
    .titlePattern("联营合同审批通过 - {bizNo}")
    .contentPattern("联营合同 {bizNo} 已审批通过")
    .linkPattern("/joint/contract?id={bizId}")
    .recipientRoles(Arrays.asList("finance_manager"))
    .notifyCreator(true)
    .priority("NORMAL")
    .bizType("JOINT_CONTRACT")
    .build());

register(NotificationTemplate.builder()
    .key("JOINT_CONTRACT_REJECTED")
    .type("APPROVAL")
    .titlePattern("联营合同审批驳回 - {bizNo}")
    .contentPattern("联营合同 {bizNo} 已被驳回，请查看原因并修改")
    .linkPattern("/joint/contract?id={bizId}")
    .recipientRoles(Collections.emptyList())
    .notifyCreator(true)
    .priority("HIGH")
    .bizType("JOINT_CONTRACT")
    .build());
```

---

## 九、操作日志配置

在 Controller 中添加 `@Log` 注解：

```java
// 合同操作
@Log(module = "联营合同", function = "创建合同", description = "创建联营合同",
     businessType = Log.BusinessType.INSERT, operationType = "ADD")
@PostMapping("/create")
public Result<Long> create(@RequestBody JointContractCreateDTO dto) { ... }

@Log(module = "联营合同", function = "更新合同", description = "更新联营合同",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
@PutMapping("/update")
public Result<Void> update(@RequestBody JointContractUpdateDTO dto) { ... }

@Log(module = "联营合同", function = "删除合同", description = "删除联营合同",
     businessType = Log.BusinessType.DELETE, operationType = "DELETE")
@DeleteMapping("/{id}")
public Result<Void> delete(@PathVariable Long id) { ... }

@Log(module = "联营合同", function = "提交审批", description = "提交联营合同审批",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
@PostMapping("/{id}/submit")
public Result<Void> submit(@PathVariable Long id) { ... }

// 结算操作
@Log(module = "联营结算", function = "生成结算单", description = "生成月度结算单",
     businessType = Log.BusinessType.INSERT, operationType = "ADD")
@PostMapping("/generate")
public Result<Void> generate(@RequestParam String yearMonth) { ... }

@Log(module = "联营结算", function = "确认结算", description = "确认结算单",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
@PostMapping("/{id}/confirm")
public Result<Void> confirm(@PathVariable Long id) { ... }
```

---

## 十、关键算法

### 10.1 扣率匹配算法

```java
/**
 * 根据合同、当前阶段、销售额匹配最合适的扣率
 * @param contractId 合同ID
 * @param currentPeriod 当前结算阶段（如：第1年）
 * @param sales 销售额
 * @return 匹配的扣率
 */
public BigDecimal findMatchingRate(Long contractId, String currentPeriod, BigDecimal sales) {
    // 1. 获取所有扣率设置
    List<JointCommissionRate> rates = getCommissionRates(contractId);

    // 2. 按优先级筛选匹配当前阶段的扣率
    List<JointCommissionRate> matchedRates = rates.stream()
        .filter(r -> "全部阶段".equals(r.getApplicableStage())
                 || r.getApplicableStage().contains(currentPeriod))
        .collect(Collectors.toList());

    // 3. 如果没有匹配的扣率，使用默认扣率
    if (matchedRates.isEmpty()) {
        return contract.getDefaultCommissionRate();
    }

    // 4. 取第一个匹配的扣率组（假设同一名称的扣率按金额阶梯排列）
    String rateName = matchedRates.get(0).getRateName();
    List<JointCommissionRate> sameRateGroup = matchedRates.stream()
        .filter(r -> r.getRateName().equals(rateName))
        .collect(Collectors.toList());

    // 5. 根据销售额匹配阶梯金额
    return applyTieredRate(sameRateGroup, sales);
}

/**
 * 应用阶梯扣率
 */
public BigDecimal applyTieredRate(List<JointCommissionRate> rates, BigDecimal sales) {
    // 解析阶梯金额并排序
    List<RateTier> tiers = rates.stream()
        .map(r -> parseTierAmount(r.getTierAmount(), r.getCommissionRate()))
        .sorted(Comparator.comparing(RateTier::getMinSales))
        .collect(Collectors.toList());

    for (RateTier tier : tiers) {
        if (tier.getMaxSales() == null) {
            // "全额" 或无上限
            if (sales.compareTo(tier.getMinSales()) >= 0) {
                return tier.getRate();
            }
        } else {
            // 有上下限（如 "≤50万" 或 ">50万"）
            if (sales.compareTo(tier.getMinSales()) >= 0
                && sales.compareTo(tier.getMaxSales()) < 0) {
                return tier.getRate();
            }
        }
    }

    // 默认返回最后一档扣率
    return tiers.get(tiers.size() - 1).getRate();
}

/**
 * 解析阶梯金额字符串
 * 支持格式："<50万"、">50万"、"全额"、"≤50万"
 */
private RateTier parseTierAmount(String tierAmount, BigDecimal rate) {
    RateTier tier = new RateTier();
    tier.setRate(rate);

    if ("全额".equals(tierAmount)) {
        tier.setMinSales(BigDecimal.ZERO);
        tier.setMaxSales(null);
        return tier;
    }

    // 解析金额（单位：万）
    String numStr = tierAmount.replaceAll("[^0-9.]", "");
    BigDecimal amount = new BigDecimal(numStr).multiply(BigDecimal.valueOf(10000));

    if (tierAmount.contains(">") || tierAmount.contains("＞")) {
        tier.setMinSales(amount);
        tier.setMaxSales(null);
    } else {
        tier.setMinSales(BigDecimal.ZERO);
        tier.setMaxSales(amount);
    }

    return tier;
}
```

### 10.2 分成计算算法

```java
public CommissionResult calculate(
    JointContract contract,
    JointGuaranteeMonthly monthly,
    BigDecimal actualSales,
    String currentPeriod  // 当前阶段，如 "第1年"
) {
    CommissionResult result = new CommissionResult();

    // 1. 获取匹配的扣率
    BigDecimal effectiveRate = findMatchingRate(
        contract.getId(), currentPeriod, actualSales);

    // 2. 根据结算模式计算
    switch (contract.getSettlementMode()) {
        case "COMMISSION":
            // 纯扣率：实际销售额 × 扣率
            result.setTotalCommission(actualSales.multiply(effectiveRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
            break;

        case "SALES_GUARANTEE":
        case "GROSS_PROFIT_GUARANTEE":
            // 销售保底/毛利保底
            BigDecimal guaranteeSales = monthly.getGuaranteeSales();
            BigDecimal guaranteeRate = monthly.getGuaranteeRate();

            if (actualSales.compareTo(guaranteeSales) >= 0) {
                // 达成保底：实际销售额 × 扣率
                result.setTotalCommission(actualSales.multiply(effectiveRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
                result.setGuaranteeMet(true);
            } else {
                // 未达成保底：保底销售额 × 保底扣率
                result.setTotalCommission(guaranteeSales.multiply(guaranteeRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
                result.setGuaranteeMet(false);
                result.setSalesShortfall(guaranteeSales.subtract(actualSales));
            }
            break;
    }

    return result;
}
```

---

## 十一、扩展点预留

### 11.1 POS数据同步接口

```java
// 预留接口，待POS系统对接后实现
public interface JointSalesSyncService {
    void syncMonthlySales(String yearMonth);
}
```

### 11.2 报表扩展

预留报表数据结构：
- `joint_sales_report` - 销售月报
- `joint_settlement_report` - 结算月报

---

**文档状态**：✅ 架构设计完成 → ✅ 任务拆解完成 → 🚀 准备进入开发阶段

**最近更新**：
- 2026-03-28: 完成任务拆解 TASK_联营合同.md（20个子任务）
- 2026-03-28: 更新扣率设置设计（用户自定义扣率名称，支持阶段选择和阶梯金额）
- 2026-03-28: 完成UI原型确认（prototype/joint-contract.html）
- 2026-03-28: 更新数据库表结构 `joint_commission_rate`

