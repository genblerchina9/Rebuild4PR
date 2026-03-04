# DESIGN - 意向金收取流程优化

## 1. 架构变更图

```mermaid
flowchart TD
    A[IntentionFormDialog] -->|费用明细列表| B[createIntention API]
    B --> C[MerchantIntentionService.create]
    C --> D[保存意向记录]
    D --> E[IntentionDepositFeeService.saveFees]
    E --> F[intention_deposit_fee 表]
    F --> G[更新 totalDepositAmount]

    H[IntentionDepositPanel] -->|编辑费用| E
    H -->|收款/退款| I[IntentionDepositRecordService]
    I --> J[intention_deposit_record 表]

    K[打印按钮] --> L[usePrintTemplate INTENTION]
    L --> M[IntentionPrintTemplate.vue]
```

## 2. 数据库变更

```sql
ALTER TABLE intention_deposit_fee ADD COLUMN sort_order INT DEFAULT 0 COMMENT '排序号';
```

## 3. 后端改动

### 3.1 Entity: IntentionDepositFee
- 新增 `sortOrder` 字段

### 3.2 DTO: IntentionDepositFeeDTO
- 添加 `@NoArgsConstructor` + `@AllArgsConstructor`

### 3.3 Service: IntentionDepositFeeServiceImpl
- `getFeeItemList()`: 改为获取所有启用的费用项（不限类别）

### 3.4 Service: MerchantIntentionServiceImpl
- `createIntention()`: 创建成功后，从 intention 的 transient feeItems 字段调用 saveFees

### 3.5 Entity: MerchantIntention
- 新增 `@TableField(exist = false) List<IntentionDepositFeeDTO> feeItems` 临时字段

### 3.6 打印模板
- PrintTemplate.templateKey 注释更新（新增 INTENTION）

## 4. 前端改动

### 4.1 IntentionFormDialog.vue（两个版本）
- 费用区域：移除固定的 depositAmount/paymentMethod/intentionDepositStatus/depositPaidAmount
- 替换为动态费用表格：费用项选择(el-select from BaseFeeItem) + 金额 + 可退标记 + 备注 + 删除
- 提交后调用 saveFees API

### 4.2 IntentionDepositPanel.vue
- 费用配置区改为可编辑
- 修复 category → itemCategory 字段名
- 取消 DEPOSIT 类别限制

### 4.3 打印模板
- 新建 IntentionPrintTemplate.vue
- 新建 intentionMapper.js
- 注册到 dataMappers/index.js
