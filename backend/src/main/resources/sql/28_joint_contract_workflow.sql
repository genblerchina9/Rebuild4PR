-- =====================================================
-- 28_joint_contract_workflow.sql
-- 联营合同审批工作流业务类型注册
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 注册联营合同审批业务类型
-- callback_class 使用 Spring Bean 名称，与 JointContractWorkflowCallback 的 @Component 匹配
-- process_definition_id 暂不绑定，管理员在后台绑定流程定义后启用
-- ----------------------------

INSERT IGNORE INTO wf_business_process (
    business_type, business_type_name, process_definition_id, process_key,
    process_name, trigger_event, auto_start, callback_class, priority, sort_order, status, deleted
) VALUES (
    'JOINT_CONTRACT', '联营合同审批', NULL, 'joint-contract-approval',
    '联营合同审批流程', 'SUBMIT', 0, 'jointContractWorkflowCallback', 0, 0, 1, 0
);

-- ----------------------------
-- 2. 注册联营合同审批业务类型字典（父类型回退用）
-- ----------------------------

INSERT IGNORE INTO wf_business_type (type_code, type_name, parent_code, sort_order, status)
VALUES ('JOINT_CONTRACT', '联营合同审批', NULL, 50, 1);
