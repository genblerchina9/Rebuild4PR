-- =====================================================
-- 51_contract_renewal_workflow.sql
-- 合同业务子类型注册 - 续签 / 变更
-- =====================================================
--
-- 设计思路：
-- 1. 将合同审批按子类型拆分注册到 wf_business_process
-- 2. 初始状态下所有子类型都指向现有的 contract-approval 流程
-- 3. 用户可在「流程定义管理」页面创建独立审批流程，
--    然后更新 wf_business_process 的关联即可实现差异化审批
-- 4. 若删除子类型的 wf_business_process 记录，系统会通过
--    父类型回退机制自动使用 CONTRACT 的审批流程
--
-- 回调说明：
-- 所有合同子类型统一使用 contractWorkflowCallback，
-- 回调内部已按 contract.contractType 区分续签/变更逻辑。
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 注册合同续签业务类型（初始指向现有 contract-approval 流程）
-- ----------------------------

INSERT INTO wf_business_process
(id, business_type, business_type_name, process_definition_id, process_key, process_name, auto_start, callback_class, status)
VALUES (51001, 'CONTRACT_RENEWAL', '合同续签审批', 38001, 'contract-approval', '合同审批流程', 0, 'contractWorkflowCallback', 1);

-- ----------------------------
-- 2. 注册合同变更业务类型（初始指向现有 contract-approval 流程）
-- ----------------------------

INSERT INTO wf_business_process
(id, business_type, business_type_name, process_definition_id, process_key, process_name, auto_start, callback_class, status)
VALUES (51002, 'CONTRACT_AMENDMENT', '合同变更审批', 38001, 'contract-approval', '合同审批流程', 0, 'contractWorkflowCallback', 1);

-- ----------------------------
-- 验证（执行后取消注释检查）
-- ----------------------------
-- SELECT id, business_type, business_type_name, process_key, callback_class, status
--   FROM wf_business_process
--  WHERE business_type IN ('CONTRACT', 'CONTRACT_RENEWAL', 'CONTRACT_AMENDMENT');

-- =====================================================
-- 使用说明
-- =====================================================
--
-- 【当前效果】
--   新签、续签、变更合同 → 统一走 contract-approval 流程（招商经理→总经理）
--
-- 【自定义续签审批流程】
--   1. 在「工作流 > 流程定义管理」页面，新建流程定义
--      - 业务类型选择「合同续签」
--      - 设计独立的审批链（如：仅招商经理审批）
--      - 发布流程
--   2. 更新业务流程关联：
--      UPDATE wf_business_process
--         SET process_definition_id = <新流程ID>,
--             process_key = '<新流程Key>',
--             process_name = '<新流程名称>'
--       WHERE business_type = 'CONTRACT_RENEWAL';
--   3. 续签合同提交审批时即走新流程
--
-- 【回退到统一流程】
--   方式A：删除子类型记录，系统自动回退到 CONTRACT 流程
--     DELETE FROM wf_business_process WHERE business_type = 'CONTRACT_RENEWAL';
--   方式B：将子类型重新指向 contract-approval
--     UPDATE wf_business_process
--        SET process_definition_id = 38001,
--            process_key = 'contract-approval'
--      WHERE business_type = 'CONTRACT_RENEWAL';
--
-- =====================================================
