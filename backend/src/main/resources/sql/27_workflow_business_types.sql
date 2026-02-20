-- =====================================================
-- 27_workflow_business_types.sql
-- 审批业务类型注册 + 业态规划审批字段
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 注册4个新增审批业务类型
-- process_definition_id 为空，表示暂未绑定流程定义
-- 管理员在工作流设计器中创建流程并绑定后自动启用审批
-- ----------------------------

INSERT IGNORE INTO wf_business_process (business_type, business_type_name, auto_start, callback_class, status)
VALUES
('BUSINESS_PLAN_APPROVE', '业态规划审批', 0, 'businessPlanApproveCallback', 1),
('CONTRACT_APPROVE', '合同审批', 0, 'contractApproveCallback', 1),
('RENOVATION_PERMIT', '装修许可审批', 0, 'renovationPermitCallback', 1),
('RENOVATION_ACCEPT', '竣工验收审批', 0, 'renovationAcceptCallback', 1);

-- ----------------------------
-- 2. 业态规划表增加审批状态字段
-- ----------------------------

ALTER TABLE org_business_ratio ADD COLUMN IF NOT EXISTS approval_status VARCHAR(20) DEFAULT NULL
    COMMENT '审批状态：PENDING/APPROVED/REJECTED' AFTER remark;

ALTER TABLE floor_business_ratio ADD COLUMN IF NOT EXISTS approval_status VARCHAR(20) DEFAULT NULL
    COMMENT '审批状态：PENDING/APPROVED/REJECTED' AFTER remark;
