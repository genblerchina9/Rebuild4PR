-- =====================================================
-- 33_fix_joint_template_biztype.sql
-- 修复联营合同审批模板的 biz_type：TASK → CONTRACT
-- 与租赁合同模板保持一致
-- =====================================================

UPDATE sys_notification_template
SET biz_type = 'CONTRACT'
WHERE template_key = 'JOINT_CONTRACT_SUBMITTED'
  AND biz_type != 'CONTRACT';
