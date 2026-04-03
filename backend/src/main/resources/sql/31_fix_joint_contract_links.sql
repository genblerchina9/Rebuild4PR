-- =====================================================
-- 31_fix_joint_contract_links.sql
-- 修复联营合同通知链接和审批节点模板
-- =====================================================

-- 1. 修复联营合同通知模板的链接路径
--    原: /joint-contract?id={bizId} (路由不存在)
--    新: /contract/joint-contract?id={bizId} (正确前端路由)
UPDATE sys_notification_template
SET link_pattern = '/contract/joint-contract?id={bizId}'
WHERE template_key IN ('JOINT_CONTRACT_TASK_ASSIGNED', 'JOINT_CONTRACT_APPROVED', 'JOINT_CONTRACT_REJECTED')
  AND link_pattern != '/contract/joint-contract?id={bizId}';

-- 2. 修复联营合同审批节点配置的 templateKey
--    仅影响 process_definition_id=2099999999999000002（联营合同流程定义）
--    租赁合同流程定义不受影响
UPDATE wf_node_config
SET node_properties = REPLACE(
    node_properties,
    '"templateKey":"CONTRACT_SUBMITTED"',
    '"templateKey":"JOINT_CONTRACT_TASK_ASSIGNED"'
)
WHERE process_definition_id = 2099999999999000002
  AND node_properties LIKE '%"templateKey":"CONTRACT_SUBMITTED"%';
