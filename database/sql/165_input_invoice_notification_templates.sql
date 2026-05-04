-- =============================================================
-- Phase 1-B · Task 3
-- 进项发票通知模板
-- =============================================================

-- 发票核验通过
INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('INVOICE_INPUT_VERIFIED', '进项发票核验通过', 'BUSINESS',
   '进项发票核验通过 - {bizNo}',
   '发票 {bizNo} 已通过核验，金额与应付账单匹配',
   '/joint/invoice/verify',
   'finance_manager', 0, 'NORMAL', 'INVOICE', 'IN_APP', 1);

-- 发票核验差异
INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
   recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('INVOICE_INPUT_DISCREPANCY', '进项发票核验差异', 'BUSINESS',
   '进项发票差异提醒 - {bizNo}',
   '发票 {bizNo} 核验发现金额差异，请及时处理',
   '/joint/invoice/verify',
   'finance_manager', 1, 'HIGH', 'INVOICE', 'IN_APP', 1);