-- ========================================
-- 采购合同审批工作流初始化SQL
-- 执行前请先备份数据库
-- ========================================

-- 1. 新增业务类型：采购合同
INSERT INTO wf_business_type (id, type_code, type_name, type_name_en, parent_code, icon, sort_order, status, deleted)
VALUES (16, 'PURCHASE_CONTRACT', '采购合同', 'Purchase Contract', NULL, NULL, 60, 1, 0);

-- 2. 新增流程定义（参考联营合同审批流程，两级审批：招商经理 → 总经理）
INSERT INTO wf_process_definition (id, process_key, process_name, process_version, category, description, business_type, deployed, deploy_time, sort_order, status, deleted, create_by, remark)
VALUES (2099999999999000003, 'purchase-contract-approval', '采购合同审批流程', 1, NULL, '采购合同审批流程：招商经理审核 → 总经理审核，审批通过后合同自动生效，驳回则退回草稿。', 'PURCHASE_CONTRACT', 1, NOW(), 0, 1, 0, 'system', '自营采购合同审批');

-- 3. 新增流程节点配置（参考联营合同节点结构）
-- 开始节点
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, sort_order, status, deleted, create_by)
VALUES (2099999999999000021, 2099999999999000003, 'node_start', '开始', 'TASK', 'SPECIFIC_USER', NULL, NULL, NULL, 100, 0, 1, 0, 'system');

-- 招商经理审核节点
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, sort_order, status, deleted, create_by)
VALUES (2099999999999000022, 2099999999999000003, 'node_recruitment_mgr', '招商经理审核', 'task', 'ROLE', 'recruitment_manager', '招商经理', NULL, 100, 1, 1, 0, 'system');

-- 总经理审核节点
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, sort_order, status, deleted, create_by)
VALUES (2099999999999000023, 2099999999999000003, 'node_general_mgr', '总经理审核', 'task', 'ROLE', 'admin', '总经理', NULL, 100, 2, 1, 0, 'system');

-- 审批通过结束节点
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, sort_order, status, deleted, create_by)
VALUES (2099999999999000024, 2099999999999000003, 'node_end_approved', '通过', 'TASK', 'SPECIFIC_USER', NULL, NULL, NULL, 100, 3, 1, 0, 'system');

-- 驳回结束节点1（招商经理驳回）
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, sort_order, status, deleted, create_by)
VALUES (2099999999999000025, 2099999999999000003, 'node_end_rejected_1', '退回结束', 'TASK', 'SPECIFIC_USER', NULL, NULL, NULL, 100, 4, 1, 0, 'system');

-- 驳回结束节点2（总经理驳回）
INSERT INTO wf_node_config (id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, sort_order, status, deleted, create_by)
VALUES (2099999999999000026, 2099999999999000003, 'node_end_rejected_2', '退回结束', 'TASK', 'SPECIFIC_USER', NULL, NULL, NULL, 100, 5, 1, 0, 'system');

-- 4. 流程图数据（参考联营合同流程图结构）
UPDATE wf_process_definition SET graph_data = '{"nodes":[{"id":"node_start","type":"circle","x":300,"y":80,"properties":{"name":"开始"},"text":{"x":300,"y":80,"value":"开始"}},{"id":"node_recruitment_mgr","type":"rect","x":300,"y":220,"properties":{"name":"招商经理审核","assigneeType":"ROLE","assigneeIds":"recruitment_manager","assigneeNames":"招商经理","notificationEnabled":true,"notifyAssignee":true,"notificationChannels":["IN_APP"],"rejectStrategy":"INITIATOR","notificationTemplateKey":"PURCHASE_CONTRACT_SUBMITTED"},"text":{"x":300,"y":220,"value":"招商经理审核"}},{"id":"node_general_mgr","type":"rect","x":300,"y":360,"properties":{"name":"总经理审核","assigneeType":"ROLE","assigneeIds":"admin","assigneeNames":"总经理","notificationChannels":["IN_APP"],"rejectStrategy":"INITIATOR","notificationEnabled":true,"notifyAssignee":true,"notificationTemplateKey":"PURCHASE_CONTRACT_SUBMITTED"},"text":{"x":300,"y":360,"value":"总经理审核"}},{"id":"node_end_approved","type":"end","x":300,"y":500,"properties":{"name":"通过"},"text":{"x":300,"y":500,"value":"通过"}},{"id":"node_end_rejected_1","type":"end","x":520,"y":220,"properties":{"name":"退回结束"},"text":{"x":520,"y":220,"value":"退回结束"}},{"id":"node_end_rejected_2","type":"end","x":520,"y":360,"properties":{"name":"退回结束"},"text":{"x":520,"y":360,"value":"退回结束"}}],"edges":[{"id":"edge_start_to_recruitment","type":"polyline","sourceNodeId":"node_start","targetNodeId":"node_recruitment_mgr","properties":{},"pointsList":[{"x":300,"y":130},{"x":300,"y":180}]},{"id":"edge_recruitment_to_gm","type":"polyline","sourceNodeId":"node_recruitment_mgr","targetNodeId":"node_general_mgr","properties":{"conditionExpression":"approved"},"text":{"x":300,"y":290,"value":"通过"},"pointsList":[{"x":300,"y":260},{"x":300,"y":320}]},{"id":"edge_recruitment_rejected","type":"polyline","sourceNodeId":"node_recruitment_mgr","targetNodeId":"node_end_rejected_1","properties":{"conditionExpression":"rejected"},"text":{"x":422.5,"y":220,"value":"驳回"},"pointsList":[{"x":350,"y":220},{"x":495,"y":220}]},{"id":"edge_gm_to_end","type":"polyline","sourceNodeId":"node_general_mgr","targetNodeId":"node_end_approved","properties":{"conditionExpression":"approved"},"text":{"x":300,"y":437.5,"value":"通过"},"pointsList":[{"x":300,"y":400},{"x":300,"y":475}]},{"id":"edge_gm_rejected","type":"polyline","sourceNodeId":"node_general_mgr","targetNodeId":"node_end_rejected_2","properties":{"conditionExpression":"rejected"},"text":{"x":422.5,"y":360,"value":"驳回"},"pointsList":[{"x":350,"y":360},{"x":495,"y":360}]}]}' WHERE id = 2099999999999000003;
