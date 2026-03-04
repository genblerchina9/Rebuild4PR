-- =====================================================
-- 38_contract_workflow_init.sql
-- 合同审批接入工作流引擎 - 注册业务类型 + 默认审批流程
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 创建默认合同审批流程定义
--
-- 流程结构：
--   开始 → 招商经理审批 → 总经理审批 → 结束
--                ↓(驳回)          ↓(驳回)
--              结束              结束
--
-- 审批人配置使用 ROLE 模式：
--   - 招商经理审批节点：recruitment_manager 角色
--   - 总经理审批节点：admin 角色
--
-- 注意：审批人使用角色名（role_key），实际审批人由
--       系统根据角色自动解析。如需指定具体用户，
--       可在前端"流程定义管理"页面修改节点配置。
-- ----------------------------

INSERT INTO wf_process_definition
(id, process_key, process_name, process_version, business_type, deployed, deploy_time, status, sort_order, description, graph_data, deleted)
VALUES (
  38001,
  'contract-approval',
  '合同审批流程',
  1,
  'CONTRACT',
  1,
  NOW(),
  1,
  0,
  '默认合同审批流程：招商经理审批 → 总经理审批。审批通过后合同自动生效，驳回则退回草稿。',
  '{
  "nodes": [
    {
      "id": "node_start",
      "type": "circle",
      "text": "开始",
      "x": 300,
      "y": 80,
      "properties": {"name": "开始"}
    },
    {
      "id": "node_recruitment_mgr",
      "type": "rect",
      "text": "招商经理审批",
      "x": 300,
      "y": 220,
      "properties": {
        "name": "招商经理审批",
        "assigneeType": "ROLE",
        "assigneeIds": "recruitment_manager",
        "assigneeNames": "招商经理"
      }
    },
    {
      "id": "node_general_mgr",
      "type": "rect",
      "text": "总经理审批",
      "x": 300,
      "y": 360,
      "properties": {
        "name": "总经理审批",
        "assigneeType": "ROLE",
        "assigneeIds": "admin",
        "assigneeNames": "总经理"
      }
    },
    {
      "id": "node_end_approved",
      "type": "end",
      "text": "结束",
      "x": 300,
      "y": 500,
      "properties": {"name": "结束"}
    },
    {
      "id": "node_end_rejected_1",
      "type": "end",
      "text": "驳回结束",
      "x": 520,
      "y": 220,
      "properties": {"name": "驳回结束"}
    },
    {
      "id": "node_end_rejected_2",
      "type": "end",
      "text": "驳回结束",
      "x": 520,
      "y": 360,
      "properties": {"name": "驳回结束"}
    }
  ],
  "edges": [
    {
      "id": "edge_start_to_recruitment",
      "type": "polyline",
      "sourceNodeId": "node_start",
      "targetNodeId": "node_recruitment_mgr"
    },
    {
      "id": "edge_recruitment_to_gm",
      "type": "polyline",
      "sourceNodeId": "node_recruitment_mgr",
      "targetNodeId": "node_general_mgr",
      "text": "通过",
      "properties": {"conditionExpression": "approved"}
    },
    {
      "id": "edge_recruitment_rejected",
      "type": "polyline",
      "sourceNodeId": "node_recruitment_mgr",
      "targetNodeId": "node_end_rejected_1",
      "text": "驳回",
      "properties": {"conditionExpression": "rejected"}
    },
    {
      "id": "edge_gm_to_end",
      "type": "polyline",
      "sourceNodeId": "node_general_mgr",
      "targetNodeId": "node_end_approved",
      "text": "通过",
      "properties": {"conditionExpression": "approved"}
    },
    {
      "id": "edge_gm_rejected",
      "type": "polyline",
      "sourceNodeId": "node_general_mgr",
      "targetNodeId": "node_end_rejected_2",
      "text": "驳回",
      "properties": {"conditionExpression": "rejected"}
    }
  ]
}',
  0
);

-- ----------------------------
-- 2. 创建节点配置（审批人分配）
-- ----------------------------

-- 招商经理审批节点配置
INSERT INTO wf_node_config
(id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, status)
VALUES (38002, 38001, 'node_recruitment_mgr', '招商经理审批', 'task', 'ROLE', 'recruitment_manager', '招商经理', 1);

-- 总经理审批节点配置
INSERT INTO wf_node_config
(id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, status)
VALUES (38003, 38001, 'node_general_mgr', '总经理审批', 'task', 'ROLE', 'admin', '总经理', 1);

-- ----------------------------
-- 3. 注册 CONTRACT 业务类型并关联流程定义
-- ----------------------------

INSERT INTO wf_business_process
(id, business_type, business_type_name, process_definition_id, process_key, process_name, auto_start, callback_class, status)
VALUES (38004, 'CONTRACT', '合同审批', 38001, 'contract-approval', '合同审批流程', 0, 'contractWorkflowCallback', 1);

-- ----------------------------
-- 验证（执行后取消注释检查）
-- ----------------------------
-- SELECT id, process_key, process_name, business_type, deployed, status FROM wf_process_definition WHERE id = 38001;
-- SELECT id, node_id, node_name, assignee_type, assignee_ids FROM wf_node_config WHERE process_definition_id = 38001;
-- SELECT id, business_type, process_key, callback_class FROM wf_business_process WHERE business_type = 'CONTRACT';

-- =====================================================
-- 流程说明
-- =====================================================
--
-- 【流程结构图】
--
--     ┌──────┐
--     │ 开始  │
--     └──┬───┘
--        │
--  ┌─────▼──────┐     ┌──────────┐
--  │招商经理审批 │──→──│ 驳回结束  │
--  └─────┬──────┘     └──────────┘
--        │(通过)
--  ┌─────▼──────┐     ┌──────────┐
--  │ 总经理审批  │──→──│ 驳回结束  │
--  └─────┬──────┘     └──────────┘
--        │(通过)
--     ┌──▼───┐
--     │ 结束  │  → 合同自动生效(ACTIVE)
--     └──────┘
--
-- 【状态变化】
--   提交审批 → contractStatus=PENDING, approvalStatus=PENDING
--   审批通过 → contractStatus=ACTIVE,  approvalStatus=APPROVED
--   审批驳回 → contractStatus=DRAFT,   approvalStatus=REJECTED
--   撤回审批 → contractStatus=DRAFT,   approvalStatus=null
--
-- 【审批人配置】
--   - 招商经理节点：recruitment_manager 角色的用户
--   - 总经理节点：admin 角色的用户
--   - 可在前端"流程定义管理"页面修改审批人
--
-- 【通知触发】
--   - CONTRACT_SUBMITTED: 提交时通知 admin 角色
--   - CONTRACT_APPROVED: 通过时通知 finance_manager + 发起人
--   - CONTRACT_REJECTED: 驳回时通知发起人
--
-- =====================================================
