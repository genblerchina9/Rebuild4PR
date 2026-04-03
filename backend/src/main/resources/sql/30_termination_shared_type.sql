-- =====================================================
-- 30_termination_shared_type.sql
-- 1. 将退场流程从租赁合同子组移出，变为独立的公用"商户退场"类型
-- 2. 补充缺失的账单审批业务类型
-- 3. 复制租赁合同审批流程为联营合同审批流程，并绑定三个子类型
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. wf_business_type: 将 CONTRACT_TERMINATION 从 CONTRACT 子组移出
--    改为顶级类型，名称改为"商户退场"
-- ----------------------------
UPDATE wf_business_type
SET type_name = '商户退场',
    parent_code = NULL,
    sort_order = 20
WHERE type_code = 'CONTRACT_TERMINATION';

-- ----------------------------
-- 2. wf_business_process: 同步更新退场名称
-- ----------------------------
UPDATE wf_business_process
SET business_type_name = '商户退场审批'
WHERE business_type = 'CONTRACT_TERMINATION';

-- ----------------------------
-- 3. wf_business_type: 补充缺失的账单审批业务类型
--    wf_business_process 中已有 BILL 绑定，但字典表缺少对应条目
-- ----------------------------
INSERT INTO wf_business_type (type_code, type_name, parent_code, sort_order, status)
SELECT 'BILL', '账单审批', NULL, 30, 1
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM wf_business_type WHERE type_code = 'BILL'
);

-- ----------------------------
-- 4. 复制租赁合同审批流程定义为联营合同审批流程
-- ----------------------------

-- 4.1 复制流程定义（从 id=38001 租赁合同审批流程）
INSERT INTO wf_process_definition (process_key, process_name, category, description, graph_data, business_type, form_config, sort_order, status, create_by)
SELECT 'joint-contract-approval', '联营合同审批流程', category, '联营合同审批流程（复制自租赁合同审批流程）', graph_data, 'JOINT_CONTRACT', form_config, 0, 1, 'system'
FROM wf_process_definition WHERE id = 38001;

-- 获取新插入的流程定义ID（用于绑定节点和业务类型）
SET @joint_def_id = LAST_INSERT_ID();

-- 4.2 复制节点配置
INSERT INTO wf_node_config (process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, timeout_hours, timeout_action, node_properties, sort_order, status, create_by)
SELECT @joint_def_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, multi_instance_type, pass_ratio, timeout_hours, timeout_action, node_properties, sort_order, 1, 'system'
FROM wf_node_config WHERE process_definition_id = 38001 AND status = 1;

-- 4.3 将联营合同三个子类型的 wf_business_process 绑定到新流程定义
UPDATE wf_business_process SET process_definition_id = @joint_def_id WHERE business_type = 'JOINT_CONTRACT_NEW';
UPDATE wf_business_process SET process_definition_id = @joint_def_id WHERE business_type = 'JOINT_CONTRACT_RENEW';
UPDATE wf_business_process SET process_definition_id = @joint_def_id WHERE business_type = 'JOINT_CONTRACT_CHANGE';
