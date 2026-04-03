-- =====================================================
-- 32_rename_joint_template.sql
-- 将 JOINT_CONTRACT_TASK_ASSIGNED 重命名为 JOINT_CONTRACT_SUBMITTED
-- 与租赁合同命名风格统一（都是"提交审批"语义）
-- =====================================================

-- 1. 重命名模板 key
UPDATE sys_notification_template
SET template_key = 'JOINT_CONTRACT_SUBMITTED',
    title_pattern = '联营合同待审批 - {bizNo}',
    content_pattern = '联营合同 {bizNo} 已提交审批，请及时处理'
WHERE template_key = 'JOINT_CONTRACT_TASK_ASSIGNED';

-- 2. 同步更新联营合同审批节点配置中的 templateKey
UPDATE wf_node_config
SET node_properties = REPLACE(
    node_properties,
    '"templateKey":"JOINT_CONTRACT_TASK_ASSIGNED"',
    '"templateKey":"JOINT_CONTRACT_SUBMITTED"'
)
WHERE process_definition_id = 2099999999999000002
  AND node_properties LIKE '%"templateKey":"JOINT_CONTRACT_TASK_ASSIGNED"%';
