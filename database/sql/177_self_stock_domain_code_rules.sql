-- =====================================================
-- 自营库存域编码规则 + 通知模板
-- Version: 1.0.0
-- Date: 2026-05-05
-- =====================================================

-- ----------------------------
-- 1. 编码规则 (sys_code_rule)
-- ----------------------------

INSERT INTO sys_code_rule
  (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, `separator`,
   date_format, seq_length, reset_cycle, pattern_desc, example, status, is_system)
VALUES
  ('SELF_TRANSFER', '自营库存调拨编号', 'SELF_TRANSFER', 'AUTO', 'PRE_DATE_SEQ',
   'TRF', '', 'yyyyMMdd', 4, 'DAILY',
   '库存调拨编号: TRF + yyyyMMdd + 4位序号', 'TRF202605040001', 1, 0),
  ('SELF_STOCKTAKING', '自营库存盘点编号', 'SELF_STOCKTAKING', 'AUTO', 'PRE_DATE_SEQ',
   'STK', '', 'yyyyMMdd', 4, 'DAILY',
   '库存盘点编号: STK + yyyyMMdd + 4位序号', 'STK202605040001', 1, 0),
  ('SELF_INVENTORY_LOSS', '自营库存损溢编号', 'SELF_INVENTORY_LOSS', 'AUTO', 'PRE_DATE_SEQ',
   'LOS', '', 'yyyyMMdd', 4, 'DAILY',
   '库存损溢编号: LOS + yyyyMMdd + 4位序号', 'LOS202605040001', 1, 0),
  ('SELF_COST_ADJUSTMENT', '自营暂估成本调整编号', 'SELF_COST_ADJUSTMENT', 'AUTO', 'PRE_DATE_SEQ',
   'CAD', '', 'yyyyMMdd', 4, 'DAILY',
   '暂估成本调整编号: CAD + yyyyMMdd + 4位序号', 'CAD202605040001', 1, 0);

-- ----------------------------
-- 2. 通知模板 (sys_notification_template)
-- ----------------------------

INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, description, status, is_system, sort_order)
VALUES
  ('SELF_STOCKTAKING_SUBMITTED', '盘点提交审批', 'APPROVAL',
   '库存盘点提交审批 - {bizNo}', '库存盘点单 {bizNo} 已提交审批，请及时处理',
   '/self/stocktaking?id={bizId}', 'admin', 0, 'NORMAL', 'TASK', 'IN_APP',
   '库存盘点提交审批通知', 1, 0, 1),

  ('SELF_STOCKTAKING_APPROVED', '盘点审批通过', 'BUSINESS',
   '库存盘点审批通过 - {bizNo}', '库存盘点单 {bizNo} 已审批通过，库存已调整',
   '/self/stocktaking?id={bizId}', 'admin,warehouse_manager', 0, 'NORMAL', 'TASK', 'IN_APP',
   '库存盘点审批通过通知', 1, 0, 2),

  ('SELF_NEGATIVE_STOCK_ALERT', '负库存预警', 'SYSTEM',
   '负库存预警', '检测到负库存，请及时处理',
   '/self/stock/negative', 'admin,warehouse_manager', 0, 'HIGH', 'TASK', 'IN_APP',
   '负库存预警通知', 1, 0, 3);
