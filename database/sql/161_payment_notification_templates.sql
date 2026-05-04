-- =============================================================
-- Phase 1-A · Task 2
-- PAYMENT_* 系列通知模板
-- 联营付款流程各环节的通知
-- =============================================================

-- Delete all existing payment templates
DELETE FROM sys_notification_template WHERE template_key LIKE 'PAYMENT_%';

-- Insert with a working template structure copied
INSERT INTO sys_notification_template (template_key, template_name, type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, biz_type, channels, description, status, is_system, sort_order, create_by, create_time, update_by, update_time, deleted) VALUES
('PAYMENT_SUBMITTED', '付款申请待审批', 'APPROVAL', '付款申请待审批 - {bizNo}', '有一笔供应商付款申请（{bizNo}）待审批，请及时处理', '/finance/payment/detail?id={bizId}', 'finance_manager', 0, 'BILLING', 'IN_APP', '供应商付款申请待审批通知', 1, 1, 12, NULL, NOW(), NULL, NOW(), 0);