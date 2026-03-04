# 待办事项 - 意向金流程优化

## 部署前必做

1. **执行SQL迁移脚本**
   - 文件：`backend/sql/49_intention_fee_upgrade.sql`
   - 内容：添加 `sort_order` 列 + 清理无效打印模板
   - 命令：`mysql -u root -p mall_manage < backend/sql/49_intention_fee_upgrade.sql`

2. **配置基础费用项**
   - 确保 `base_fee_item` 表中有适用于意向金的费用项（如保证金、意向金、诚意金等）
   - 通过【系统管理 > 费用项管理】页面配置，状态需为"启用"

## 已完成（数据库已操作）

3. **已删除无效的INTENTION打印模板**
   - 测试环境已通过pymysql直接删除 `template_key = 'INTENTION'` 的记录
   - 意向单打印现在使用前端静态模板 `IntentionPrintTemplate.vue`，无需数据库模板

## 下一期功能（已延后）

4. **意向金转入/抵扣合同**
   - 意向确认后签约时，意向金自动转入合同首期费用
   - 属于缴费管理范畴，需与合同签约流程联动

5. **hiprint自定义打印模板**
   - 如需通过【打印模板管理】自定义意向单模板，需在hiprint设计器中创建
   - 直接通过SQL插入JSON格式不可靠（table元素格式兼容性问题）
   - Provider和DataMapper已就绪，可通过设计器拖拽创建模板

## 注意事项

- 意向费用确认为手动操作，不与收款金额自动联动
- 意向创建时的费用明细会自动写入 `intention_deposit_fee` 表
- 已有意向（无费用明细）不受影响，费用明细页显示为空，可手动添加
- 收款操作统一在【缴费管理 > 费用管理】中进行，意向详情页不提供收款入口
