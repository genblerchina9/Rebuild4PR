-- ============================================================
-- 联营结算两级审批工作流配置
-- 执行时间: 2026-05-03
-- 功能: 为联营结算确认添加营运-财务两级审批流程
-- ============================================================

-- 1. 扩展结算单表字段
ALTER TABLE joint_settlement
ADD COLUMN approval_status VARCHAR(20) DEFAULT 'PENDING' COMMENT '审批状态(PENDING/APPROVING/APPROVED/REJECTED)' AFTER status;

ALTER TABLE joint_settlement
ADD COLUMN approval_instance_id BIGINT NULL COMMENT '审批流程实例ID' AFTER approval_status;

ALTER TABLE joint_settlement
ADD INDEX idx_approval_status (approval_status);

-- 2. 注册流程定义（两级串行审批：营运经理 → 财务经理）
INSERT INTO wf_process_definition (id, process_key, process_name, business_type, description, graph_data, status, deleted, create_time, update_time)
VALUES (
    2099999999999000002,
    'SETTLEMENT_CONFIRM_TWO_LEVEL',
    '联营结算两级确认审批',
    'SETTLEMENT',
    '营运经理→财务经理串行审批',
    '{"nodes":[{"id":"start_1","type":"circle","x":60,"y":200,"properties":{"name":"开始","nodeType":"START"},"text":{"x":60,"y":200,"value":"开始"}},{"id":"operation_approve","type":"rect","x":260,"y":200,"properties":{"name":"营运审批","nodeType":"TASK","assigneeType":"ROLE","multiInstanceType":"SEQUENTIAL","assigneeIds":"operation_manager","rejectStrategy":"INITIATOR"},"text":{"x":260,"y":200,"value":"营运审批"}},{"id":"finance_approve","type":"rect","x":460,"y":200,"properties":{"name":"财务审批","nodeType":"TASK","assigneeType":"ROLE","multiInstanceType":"SEQUENTIAL","assigneeIds":"finance_manager","rejectStrategy":"INITIATOR"},"text":{"x":460,"y":200,"value":"财务审批"}},{"id":"end_1","type":"end","x":660,"y":200,"properties":{"name":"结束","nodeType":"END"},"text":{"x":660,"y":200,"value":"结束"}}],"edges":[{"id":"edge_1","type":"polyline","sourceNodeId":"start_1","targetNodeId":"operation_approve","startPoint":{"x":110,"y":200},"endPoint":{"x":210,"y":200},"properties":{},"pointsList":[{"x":110,"y":200},{"x":210,"y":200}]},{"id":"edge_2","type":"polyline","sourceNodeId":"operation_approve","targetNodeId":"finance_approve","startPoint":{"x":310,"y":200},"endPoint":{"x":410,"y":200},"properties":{},"pointsList":[{"x":310,"y":200},{"x":410,"y":200}]},{"id":"edge_3","type":"polyline","sourceNodeId":"finance_approve","targetNodeId":"end_1","startPoint":{"x":510,"y":200},"endPoint":{"x":635,"y":200},"properties":{},"pointsList":[{"x":510,"y":200},{"x":635,"y":200}]}]}',
    1, 0, NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
    process_name = '联营结算两级确认审批',
    graph_data = VALUES(graph_data),
    update_time = NOW();

-- 3. 配置审批节点
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, multi_instance_type, sort_order, status, deleted, create_time, update_time)
VALUES
(2099999999999000022, 2099999999999000002, 'operation_approve', '营运审批', 'TASK', 'ROLE', 'operation_manager', 'SEQUENTIAL', 1, 1, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    node_name = '营运审批',
    assignee_type = 'ROLE',
    assignee_ids = 'operation_manager',
    update_time = NOW();

INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, multi_instance_type, sort_order, status, deleted, create_time, update_time)
VALUES
(2099999999999000023, 2099999999999000002, 'finance_approve', '财务审批', 'TASK', 'ROLE', 'finance_manager', 'SEQUENTIAL', 2, 1, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    node_name = '财务审批',
    assignee_type = 'ROLE',
    assignee_ids = 'finance_manager',
    update_time = NOW();

-- 4. 绑定业务类型
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, auto_start, callback_class, status, deleted, create_time, update_time)
VALUES (2099999999999000022, 'SETTLEMENT', '联营结算审批', 2099999999999000002, 'SETTLEMENT_CONFIRM_TWO_LEVEL', '联营结算两级确认审批', 'SUBMIT', 1, 'com.mallmanagesystem.workflow.handler.SettlementWorkflowCallback', 1, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    process_definition_id = 2099999999999000002,
    process_key = 'SETTLEMENT_CONFIRM_TWO_LEVEL',
    process_name = '联营结算两级确认审批',
    callback_class = 'com.mallmanagesystem.workflow.handler.SettlementWorkflowCallback',
    update_time = NOW();

-- 5. 通知模板
INSERT INTO sys_notification_template (template_key, name, type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, biz_type, channels, description, status, deleted, id)
VALUES
('SETTLEMENT_APPROVED', '联营结算审批通过', 'BUSINESS', '联营结算审批通过 - {bizNo}', '联营结算单 {bizNo} 已通过审批', '/payment/joint-settlement?id={bizId}', NULL, 1, 'NORMAL', 'TASK', 'IN_APP', '联营结算审批通过时通知创建人', 1, 1, 120),
('SETTLEMENT_REJECTED', '联营结算审批驳回', 'APPROVAL', '联营结算审批驳回 - {bizNo}', '联营结算单 {bizNo} 审批被驳回，请修改后重新提交', '/payment/joint-settlement?id={bizId}', NULL, 1, 'NORMAL', 'TASK', 'IN_APP', '联营结算审批驳回时通知创建人', 1, 1, 121)
ON DUPLICATE KEY UPDATE
    title_pattern = VALUES(title_pattern),
    content_pattern = VALUES(content_pattern),
    link_pattern = VALUES(link_pattern),
    update_time = NOW();
