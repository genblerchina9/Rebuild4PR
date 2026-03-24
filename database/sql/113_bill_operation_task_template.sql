-- 为账单营运审批节点添加通知模板
INSERT INTO sys_notification_template (template_key, template_name, type, biz_type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, channels, status, create_time, update_time)
VALUES ('BILL_OPERATION_TASK', '账单待营运审批', 'APPROVAL', 'BILLING', '账单待营运审批 - {bizNo}', '您有一个账单待营运审批，请及时处理。', '/billing/bill-approval', NULL, 0, 'NORMAL', 'IN_APP', 1, NOW(), NOW());
