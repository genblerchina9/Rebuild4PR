# CONSENSUS - 意向金收取流程优化

## 1. 明确需求描述

### 需求1：意向费用灵活化
- 改造意向创建弹窗（`IntentionFormDialog.vue`），将固定的 保证金/意向金 字段替换为动态费用表格
- 用户可从 `BaseFeeItem` 费用项配置中选择费用项，填入金额
- 不限制费用项类别（不再硬编码 DEPOSIT，允许选择任意启用的费用项）
- 费用数据保存到 `intention_deposit_fee` 表

### 需求2：创建意向后自动生成待收费用
- 调用 `createIntention` 成功后，将表单中配置的费用项自动写入 `intention_deposit_fee` 表
- 费用状态初始为 `PENDING`（待收款）
- 更新 `merchant_intention.totalDepositAmount` 为费用总额
- 意向确认仍为人工手动操作，不与收款联动

### 需求3：意向单打印
- 新增 `INTENTION` 类型的打印模板
- 意向详情页增加"打印"按钮
- 打印内容包含：意向编号、商户信息、铺位信息、费用明细、创建时间等

## 2. 技术实现方案

### 2.1 数据库变更

```sql
-- 1. intention_deposit_fee 表补充 sort_order 字段
ALTER TABLE intention_deposit_fee
ADD COLUMN sort_order INT DEFAULT 0 COMMENT '排序号';

-- 2. base_fee_item 新增 INTENTION 类别（可选，也可允许选择所有类别）
-- 决策：不新增类别，直接允许选择所有启用的费用项
```

### 2.2 后端改动

#### 修复现有 bug
- `IntentionDepositFeeServiceImpl.getFeeItemList()`：将 `getFeeItemsByCategory("INTENTION")` 改为获取所有启用的费用项
- `BaseFeeItemMapper` 确认 `getFeeItemsByCategory` 方法可正常工作

#### 改造创建流程
- `MerchantIntentionServiceImpl.create()`：新增参数接收费用明细列表
- 创建意向成功后，调用 `IntentionDepositFeeService.saveFees()` 保存费用配置
- `saveFees()` 方法已存在且功能完整（删旧插新 + 更新 totalDepositAmount）

#### DTO 调整
- `MerchantIntentionDTO`（或创建接口的请求体）新增 `List<IntentionDepositFeeDTO> feeItems` 字段
- 或在 Controller 层单独接收，创建后立即调用 fee-save

#### 打印模板
- 在 `PrintTemplate` 的模板类型中确认支持 `INTENTION`
- 插入默认打印模板数据

### 2.3 前端改动

#### IntentionFormDialog.vue（两个版本都需改造）
- **删除**：固定的 `depositAmount`、`intentionDepositStatus`、`depositPaidAmount` 表单字段
- **新增**：动态费用表格组件
  - 「添加费用项」按钮，弹出 BaseFeeItem 选择
  - 表格列：费用项名称（el-select from BaseFeeItem）、金额（el-input-number）、是否可退（自动从费用项读取）、备注、操作（删除）
  - 金额合计行
- 表单提交时，将费用明细列表一并传给后端

#### IntentionDepositPanel.vue
- 费用配置区域从只读改为可编辑（增删改费用项 + 保存）
- 修复前端字段名 `item.category` → `item.itemCategory`
- 取消 DEPOSIT 类别过滤，改为加载所有启用的费用项

#### 打印功能
- 新建 `IntentionPrintTemplate.vue` 静态 fallback 模板
- 在 `usePrintTemplate` 的 `getDataMapper` 中添加 `INTENTION` 映射
- 意向详情页/抽屉中添加「打印意向单」按钮

### 2.4 兼容策略
- legacy 字段（`depositAmount`、`depositPaidAmount`、`intentionDepositStatus`）保留不删，但表单不再使用
- 旧数据仍可正常展示（通过 legacy 字段）
- 新创建的意向全部走 `intention_deposit_fee` 表

## 3. 验收标准

| # | 验收项 | 标准 |
|---|--------|------|
| 1 | 创建意向弹窗 | 费用区域显示动态表格，可添加/删除费用项，可选择任意启用的 BaseFeeItem |
| 2 | 费用项选择 | 下拉选项来自 BaseFeeItem 全部启用项，选择后自动填充名称和可退标记 |
| 3 | 创建后自动生成费用 | 创建意向成功后，`intention_deposit_fee` 表中有对应记录，状态为 PENDING |
| 4 | 总额自动计算 | `merchant_intention.totalDepositAmount` 等于费用明细金额之和 |
| 5 | 意向押金面板 | 可编辑费用配置 + 正常收款/退款操作 |
| 6 | 意向单打印 | 点击打印按钮可预览并打印意向单，内容包含费用明细 |
| 7 | 手动确认 | 确认操作仍为人工点击，不受收款状态影响 |
| 8 | 编译通过 | 前后端均编译无报错 |
| 9 | 兼容性 | 旧意向数据（使用 legacy 字段）仍可正常查看 |

## 4. 技术约束

- Java 8 语法（不使用 List.of 等 Java 9+ API）
- Lucide Icons（不使用 Element Plus Icons）
- Dialog 内弹出组件加 `:teleported="false"`
- ID prop 类型使用 `[String, Number]`
- 写操作 Controller 方法加 `@Log` 注解
