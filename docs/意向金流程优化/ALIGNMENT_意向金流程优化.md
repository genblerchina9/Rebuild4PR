# ALIGNMENT - 意向金收取流程优化

## 1. 原始需求

来源文档：`docs/招商意向过程中意向金收取流程的调整优化.md`

### 业务流程
1. 客户看上铺位 → 招商员创建意向单
2. 客户交意向金 → 自动生成待收费用 → 登记收款
3. 商场保留铺位 7~15 天，走内部审批
4. 审批通过 → 正式落位；审批未通过 → 退意向金
5. 正式落位时：意向金转为定金/保证金/首期租金（本期不做）

### 优化点
1. **费用灵活化**：意向创建弹窗中的费用信息不再写死（固定的保证金和意向金），改为可灵活定义的费用项（复用 `base_fee_item` 配置）
2. **自动生成待收费用**：创建意向后，自动在意向押金子系统中生成待收费用记录，等待收款
3. **意向单打印**：新增意向单打印模板

## 2. 现有系统分析

### 2.1 已有的意向押金子系统（可复用）

系统中已存在一套 **IntentionDeposit** 子系统，但未与创建流程完全打通：

| 层 | 文件 | 状态 |
|---|------|------|
| 表 `intention_deposit_fee` | 意向费用配置表 | 已建，缺 `sort_order` 列 |
| 表 `intention_deposit_record` | 意向收款记录表 | 已建，结构完整 |
| Entity | `IntentionDepositFee.java` / `IntentionDepositRecord.java` | 已有 |
| Controller | `IntentionDepositController.java` | 已有（费用配置 + 收款记录全套 CRUD） |
| Service | `IntentionDepositFeeServiceImpl` / `IntentionDepositRecordServiceImpl` | 已有 |
| 前端面板 | `IntentionDepositPanel.vue` | 已有（显示费用 + 收款操作） |
| 前端 API | `intentionDeposit.js` | 已有 |

### 2.2 现有问题

| # | 问题 | 详情 |
|---|------|------|
| 1 | **费用项类别不匹配** | 后端 `getFeeItemsByCategory("INTENTION")` 但 `BaseFeeItem` 枚举无 `INTENTION` 值；前端过滤 `item.category === 'DEPOSIT'` 但 JSON 字段名是 `itemCategory` |
| 2 | **DDL 缺 `sort_order` 列** | mapper XML 引用了 `ORDER BY sort_order`，但建表 SQL 未包含该字段 |
| 3 | **创建表单未对接费用子系统** | `IntentionFormDialog.vue` 只保存 legacy 字段 `depositAmount`，不写 `intention_deposit_fee` |
| 4 | **费用面板只读** | `IntentionDepositPanel.vue` 只展示费用，无编辑能力 |
| 5 | **两套押金模型并存** | legacy（`depositAmount` 单字段）和 new（`intention_deposit_fee` 多行明细）并存未统一 |

### 2.3 参考模式

- **装修费用自动生成**：`RenovationFeeServiceImpl.syncToMonthlyFee()` → 将装修费用同步到月度费用表
- **合同灵活费用**：合同月度费用表通过 `BaseFeeItem` 动态配置费用项
- **打印模板**：`PrintTemplate` + `usePrintTemplate` composable + 静态 fallback 组件

## 3. 需求边界

### 本期范围内
- 意向创建表单费用区域改为动态费用项选择（从 BaseFeeItem 选取）
- 创建意向后自动生成 `intention_deposit_fee` 记录
- 修复现有 bug（类别不匹配、sort_order 缺失）
- 统一到新的多行费用模型，废弃 legacy 单字段
- 新增意向单打印模板
- 确认操作仍由人工手动触发，与费用收取无关

### 本期范围外
- 正式落位时的意向金转抵（转定金/保证金/首期租金）→ 下一期
- 费用收款与意向确认的自动联动 → 不做
- 审批流程变更 → 不涉及

## 4. 关键决策记录

| # | 决策点 | 结论 |
|---|--------|------|
| 1 | 新建 intention_fee 表 vs 复用现有 intention_deposit_fee | **复用现有表**，修复 bug 后继续使用 |
| 2 | 费用同步到 contract_monthly_fee vs 走 IntentionDepositRecord | **走 IntentionDepositRecord**，意向阶段不关联合同月度费用 |
| 3 | 收款完成是否自动确认意向 | **否**，人工手动确认，与收款状态无关 |
| 4 | 意向金转抵功能 | **本期不做**，下一期在缴费管理中实现 |
