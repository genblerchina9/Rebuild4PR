-- =====================================================
-- 采购模块编码规则 + 通知模板
-- Version: 1.0.0
-- Date: 2026-05-04
-- =====================================================

-- ----------------------------
-- 1. 编码规则 (sys_code_rule)
-- ----------------------------

INSERT INTO sys_code_rule
  (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, `separator`,
   date_format, seq_length, reset_cycle, pattern_desc, example, status, is_system)
VALUES
  ('SELF_PURCHASE_CONTRACT', '自营采购合同编号', 'SELF_PURCHASE_CONTRACT', 'AUTO', 'PRE_DATE_SEQ',
   'PCG', '', 'yyyyMMdd', 4, 'DAILY',
   '采购合同编号: PCG + yyyyMMdd + 4位序号', 'PCG202605040001', 1, 0),
  ('SELF_PURCHASE_ORDER', '自营采购订单编号', 'SELF_PURCHASE_ORDER', 'AUTO', 'PRE_DATE_SEQ',
   'POD', '', 'yyyyMMdd', 4, 'DAILY',
   '采购订单编号: POD + yyyyMMdd + 4位序号', 'POD202605040001', 1, 0),
  ('SELF_PURCHASE_INBOUND', '自营采购入库单编号', 'SELF_PURCHASE_INBOUND', 'AUTO', 'PRE_DATE_SEQ',
   'INB', '', 'yyyyMMdd', 4, 'DAILY',
   '采购入库单编号: INB + yyyyMMdd + 4位序号', 'INB202605040001', 1, 0),
  ('SELF_PURCHASE_RETURN', '自营采购退货单编号', 'SELF_PURCHASE_RETURN', 'AUTO', 'PRE_DATE_SEQ',
   'RTN', '', 'yyyyMMdd', 4, 'DAILY',
   '采购退货单编号: RTN + yyyyMMdd + 4位序号', 'RTN202605040001', 1, 0);

-- ----------------------------
-- 2. 通知模板 (sys_notification_template)
-- ----------------------------

INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, description, status, is_system, sort_order)
VALUES
  ('PURCHASE_CONTRACT_SUBMITTED', '采购合同提交审批', 'APPROVAL',
   '采购合同提交审批 - {bizNo}', '采购合同 {bizNo} 已提交审批，请及时处理',
   '/self/purchase-contract?id={bizId}', 'admin', 0, 'NORMAL', 'CONTRACT', 'IN_APP',
   '采购合同提交审批通知', 1, 0, 1),

  ('PURCHASE_CONTRACT_APPROVED', '采购合同审批通过', 'BUSINESS',
   '采购合同审批通过 - {bizNo}', '采购合同 {bizNo} 已审批通过',
   '/self/purchase-contract?id={bizId}', 'finance_manager', 1, 'NORMAL', 'CONTRACT', 'IN_APP',
   '采购合同审批通过通知', 1, 0, 2),

  ('PURCHASE_CONTRACT_REJECTED', '采购合同审批驳回', 'APPROVAL',
   '采购合同审批驳回 - {bizNo}', '采购合同 {bizNo} 已被驳回',
   '/self/purchase-contract?id={bizId}', '', 1, 'HIGH', 'CONTRACT', 'IN_APP',
   '采购合同审批驳回通知', 1, 0, 3),

  ('SELF_INBOUND_CONFIRMED', '采购入库确认', 'BUSINESS',
   '采购入库确认 - {bizNo}', '采购入库单 {bizNo} 已确认，请安排付款',
   '/self/purchase-inbound?id={bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP',
   '采购入库确认通知（触发应付）', 1, 0, 4);
