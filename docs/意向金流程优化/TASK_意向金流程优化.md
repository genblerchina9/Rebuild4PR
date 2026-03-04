# TASK - 意向金收取流程优化

## 任务依赖图

```mermaid
graph TD
    T1[T1: SQL迁移脚本] --> T2[T2: 后端Bug修复]
    T2 --> T3[T3: 后端创建流程改造]
    T3 --> T4[T4: 前端意向表单改造]
    T4 --> T5[T5: 前端押金面板改造]
    T2 --> T6[T6: 打印模板]
    T4 --> T7[T7: i18n国际化]
```

## T1: SQL迁移脚本
- 新建 `backend/sql/49_intention_fee_upgrade.sql`
- ALTER TABLE intention_deposit_fee ADD sort_order

## T2: 后端Bug修复
- IntentionDepositFee 实体：新增 sortOrder 字段
- IntentionDepositFeeDTO：加 @NoArgsConstructor @AllArgsConstructor
- IntentionDepositFeeServiceImpl.getFeeItemList()：改为全量启用项
- IntentionDepositFeeMapper.xml：resultMap 加 sort_order
- IIntentionDepositFeeService 接口注释更新

## T3: 后端创建流程改造
- MerchantIntention 实体：加 @TableField(exist=false) feeItems
- MerchantIntentionServiceImpl.createIntention()：创建后自动保存费用
- MerchantIntentionController：加 @Log 注解

## T4: 前端意向表单改造（意向页版本）
- 替换费用区域为动态费用表格
- 加载 BaseFeeItem 列表
- 提交后调用 saveFees API
- 编辑模式加载已配置费用

## T5: 前端押金面板改造
- 费用配置区可编辑（增删改 + 保存）
- 修复字段名 bug
- 取消类别过滤

## T6: 打印模板
- 新建 IntentionPrintTemplate.vue
- 新建 intentionMapper.js
- 注册 dataMappers/index.js
- SQL插入默认模板

## T7: i18n 国际化
- zh-CN/merchant.js 新增费用表格相关 key
- en-US/merchant.js 同步
