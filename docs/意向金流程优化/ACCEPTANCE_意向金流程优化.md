# 验收报告 - 意向金流程优化

## 任务完成状态

| 任务ID | 任务名称 | 状态 | 说明 |
|--------|---------|------|------|
| T1 | SQL迁移脚本 | ✅ 完成 | `49_intention_fee_upgrade.sql` |
| T2 | 后端bug修复 | ✅ 完成 | Entity/DTO/Service/Mapper修复 |
| T3 | 后端创建流程改造 | ✅ 完成 | 意向创建时自动保存费用明细 |
| T4 | 前端意向表单改造（意向页） | ✅ 完成 | IntentionFormDialog动态费用表 |
| T5 | 前端意向表单改造（工作台） | ✅ 完成 | 工作台IntentionFormDialog同步 |
| T5.5 | IntentionDepositPanel改造 | ✅ 完成 | 可编辑费用配置（已剔除收款功能） |
| T6 | 打印模板 | ✅ 完成 | 使用静态Vue模板（已移除hiprint自定义模板） |
| T7 | i18n国际化 | ✅ 完成 | zh-CN + en-US同步 |

## Bug修复记录

| 问题 | 原因 | 修复方案 |
|------|------|---------|
| 费用下拉框无数据 | el-select在el-table内使用`:teleported="false"`被overflow:hidden裁剪 | 改用`popper-class="table-inner-popper"` |
| 打印意向单报错(filter undefined) | hiprint JSON模板中table元素格式不兼容 | 移除DB自定义模板，使用静态IntentionPrintTemplate.vue |
| 意向详情页收款功能不属于此模块 | 收款统一在缴费管理中 | 剔除IntentionDepositPanel中全部收款相关代码 |

## 编译验证

| 检查项 | 结果 |
|--------|------|
| 后端 mvn compile | ✅ 通过 |
| 前端 vite build | ✅ 通过 |

## 变更文件清单

### 后端
- `sql/49_intention_fee_upgrade.sql` - 新建：DDL + 清理无效打印模板
- `entity/IntentionDepositFee.java` - 修改：添加sortOrder字段
- `dto/IntentionDepositFeeDTO.java` - 修改：添加@NoArgsConstructor/@AllArgsConstructor
- `service/impl/IntentionDepositFeeServiceImpl.java` - 修改：getFeeItemList改为getActiveFeeItems
- `mapper/IntentionDepositFeeMapper.xml` - 修改：resultMap添加sort_order
- `entity/MerchantIntention.java` - 修改：添加feeItems transient字段
- `service/impl/MerchantIntentionServiceImpl.java` - 修改：创建意向后自动保存费用
- `controller/MerchantIntentionController.java` - 修改：添加@Log注解

### 前端
- `views/merchant/intention/components/IntentionFormDialog.vue` - 修改：动态费用表 + 修复下拉框裁剪
- `views/merchant/workbench/components/dialogs/IntentionFormDialog.vue` - 修改：同步动态费用 + 修复下拉框裁剪
- `views/merchant/intention/components/IntentionDepositPanel.vue` - 重写：仅保留费用配置，剔除收款功能
- `views/merchant/intention/index.vue` - 修改：添加打印按钮和打印预览
- `components/PrintPreview/dataMappers/intentionMapper.js` - 新建：意向数据映射
- `components/PrintPreview/dataMappers/index.js` - 修改：注册intentionMapper
- `components/PrintPreview/providers/intentionProvider.js` - 新建：意向字段Provider
- `components/PrintPreview/providers/index.js` - 修改：注册intentionProvider
- `components/PrintPreview/templates/IntentionPrintTemplate.vue` - 新建：静态打印模板
- `locales/zh-CN/merchant.js` - 修改：添加费用相关+打印i18n
- `locales/en-US/merchant.js` - 修改：同步英文翻译

## 待执行SQL

部署前需要执行 `backend/sql/49_intention_fee_upgrade.sql`：
1. ALTER TABLE添加sort_order列
2. DELETE清理无效的INTENTION打印模板
