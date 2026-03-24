-- ============================================================
-- 账单两级审批工作流配置
-- 执行时间: 2026-03-20
-- 功能: 为账单确认添加营运-财务两级审批流程
-- ============================================================

-- 1. 扩展账单表字段
ALTER TABLE contract_payment_plan
ADD COLUMN approval_instance_id BIGINT NULL COMMENT '审批流程实例ID' AFTER status;

ALTER TABLE contract_payment_plan
ADD COLUMN approval_status VARCHAR(20) NULL COMMENT '审批状态(PENDING/APPROVING/APPROVED/REJECTED)' AFTER approval_instance_id;

-- 添加索引以提升查询性能
ALTER TABLE contract_payment_plan
ADD INDEX idx_approval_status (approval_status);

-- 2. 注册流程定义（两级串行审批：营运经理 → 财务经理）
-- 使用与现有系统一致的graph_data格式
INSERT INTO wf_process_definition (id, process_key, process_name, business_type, description, graph_data, status, deleted, create_time, update_time)
VALUES (
    2099999999999000001,
    'BILL_CONFIRM_TWO_LEVEL',
    '账单两级确认审批',
    'BILL',
    '营运经理→财务经理串行审批',
    '{"nodes":[{"id":"start_1","type":"circle","x":60,"y":200,"properties":{"name":"开始","nodeType":"START"},"text":{"x":60,"y":200,"value":"开始"}},{"id":"operation_approve","type":"rect","x":260,"y":200,"properties":{"name":"营运审批","nodeType":"TASK","assigneeType":"ROLE","multiInstanceType":"SEQUENTIAL","assigneeIds":"operation_manager","rejectStrategy":"INITIATOR"},"text":{"x":260,"y":200,"value":"营运审批"}},{"id":"finance_approve","type":"rect","x":460,"y":200,"properties":{"name":"财务审批","nodeType":"TASK","assigneeType":"ROLE","multiInstanceType":"SEQUENTIAL","assigneeIds":"finance_manager","rejectStrategy":"INITIATOR"},"text":{"x":460,"y":200,"value":"财务审批"}},{"id":"end_1","type":"end","x":660,"y":200,"properties":{"name":"结束","nodeType":"END"},"text":{"x":660,"y":200,"value":"结束"}}],"edges":[{"id":"edge_1","type":"polyline","sourceNodeId":"start_1","targetNodeId":"operation_approve","startPoint":{"x":110,"y":200},"endPoint":{"x":210,"y":200},"properties":{},"pointsList":[{"x":110,"y":200},{"x":210,"y":200}]},{"id":"edge_2","type":"polyline","sourceNodeId":"operation_approve","targetNodeId":"finance_approve","startPoint":{"x":310,"y":200},"endPoint":{"x":410,"y":200},"properties":{},"pointsList":[{"x":310,"y":200},{"x":410,"y":200}]},{"id":"edge_3","type":"polyline","sourceNodeId":"finance_approve","targetNodeId":"end_1","startPoint":{"x":510,"y":200},"endPoint":{"x":635,"y":200},"properties":{},"pointsList":[{"x":510,"y":200},{"x":635,"y":200}]}]}',
    1, 0, NOW(), NOW()
)
ON DUPLICATE KEY UPDATE
    process_name = '账单两级确认审批',
    graph_data = VALUES(graph_data),
    update_time = NOW();

-- 3. 配置审批节点（营运审批节点）
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, multi_instance_type, sort_order, status, deleted, create_time, update_time)
VALUES
(2099999999999000011, 2099999999999000001, 'operation_approve', '营运审批', 'TASK', 'ROLE', 'operation_manager', 'SEQUENTIAL', 1, 1, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    node_name = '营运审批',
    assignee_type = 'ROLE',
    assignee_ids = 'operation_manager',
    update_time = NOW();

-- 财务审批节点
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, multi_instance_type, sort_order, status, deleted, create_time, update_time)
VALUES
(2099999999999000012, 2099999999999000001, 'finance_approve', '财务审批', 'TASK', 'ROLE', 'finance_manager', 'SEQUENTIAL', 2, 1, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    node_name = '财务审批',
    assignee_type = 'ROLE',
    assignee_ids = 'finance_manager',
    update_time = NOW();

-- 4. 绑定业务类型（需要包含 process_definition_id）
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, auto_start, callback_class, status, deleted, create_time, update_time)
VALUES (2099999999999000021, 'BILL', '账单审批', 2099999999999000001, 'BILL_CONFIRM_TWO_LEVEL', '账单两级确认审批', 'SUBMIT', 1, 'com.mallmanagesystem.workflow.handler.BillWorkflowCallback', 1, 0, NOW(), NOW())
ON DUPLICATE KEY UPDATE
    process_definition_id = 2099999999999000001,
    process_key = 'BILL_CONFIRM_TWO_LEVEL',
    process_name = '账单两级确认审批',
    callback_class = 'com.mallmanagesystem.workflow.handler.BillWorkflowCallback',
    update_time = NOW();
