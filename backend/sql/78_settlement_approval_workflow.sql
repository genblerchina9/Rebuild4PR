-- =====================================================
-- 联营结算审批流程初始化
-- 两级审批：运营经理审批 → 财务经理审批
-- 对标 BILL_CONFIRM_TWO_LEVEL 模式
-- =====================================================

-- ----------------------------
-- 1. joint_settlement 表增加审批字段（如已有则忽略）
-- ----------------------------
ALTER TABLE joint_settlement
  ADD COLUMN approval_status VARCHAR(20) DEFAULT 'PENDING' COMMENT '审批状态(PENDING/APPROVING/APPROVED/REJECTED)' AFTER status,
  ADD COLUMN approval_instance_id BIGINT DEFAULT NULL COMMENT '审批流程实例ID' AFTER approval_status;

-- ----------------------------
-- 2. 注册流程定义
-- ----------------------------
INSERT INTO wf_process_definition
(id, process_key, process_name, process_version, business_type, deployed, deploy_time, status, sort_order, description, graph_data, deleted)
VALUES (
  78001,
  'SETTLEMENT_CONFIRM_TWO_LEVEL',
  '联营结算两级审批',
  1,
  'SETTLEMENT',
  1,
  NOW(),
  1,
  0,
  '联营结算两级审批：运营经理审批 → 财务经理审批。审批通过后结算单自动确认，驳回则退回草稿。',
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
      "id": "node_operation_approve",
      "type": "rect",
      "text": "运营经理审批",
      "x": 300,
      "y": 220,
      "properties": {
        "name": "运营经理审批",
        "assigneeType": "ROLE",
        "assigneeIds": "operation_manager",
        "assigneeNames": "运营经理"
      }
    },
    {
      "id": "node_finance_approve",
      "type": "rect",
      "text": "财务经理审批",
      "x": 300,
      "y": 360,
      "properties": {
        "name": "财务经理审批",
        "assigneeType": "ROLE",
        "assigneeIds": "finance_manager",
        "assigneeNames": "财务经理"
      }
    },
    {
      "id": "node_end_approved",
      "type": "end",
      "text": "审批通过",
      "x": 300,
      "y": 500,
      "properties": {"name": "审批通过"}
    },
    {
      "id": "node_end_rejected",
      "type": "end",
      "text": "驳回",
      "x": 500,
      "y": 220,
      "properties": {"name": "驳回"}
    }
  ],
  "edges": [
    {
      "id": "edge_start_op",
      "type": "polyline",
      "sourceNodeId": "node_start",
      "targetNodeId": "node_operation_approve",
      "text": "提交"
    },
    {
      "id": "edge_op_fin",
      "type": "polyline",
      "sourceNodeId": "node_operation_approve",
      "targetNodeId": "node_finance_approve",
      "text": "通过",
      "properties": {"conditionExpression": "approved"}
    },
    {
      "id": "edge_op_rejected",
      "type": "polyline",
      "sourceNodeId": "node_operation_approve",
      "targetNodeId": "node_end_rejected",
      "text": "驳回",
      "properties": {"conditionExpression": "rejected"}
    },
    {
      "id": "edge_fin_approved",
      "type": "polyline",
      "sourceNodeId": "node_finance_approve",
      "targetNodeId": "node_end_approved",
      "text": "通过",
      "properties": {"conditionExpression": "approved"}
    },
    {
      "id": "edge_fin_rejected",
      "type": "polyline",
      "sourceNodeId": "node_finance_approve",
      "targetNodeId": "node_end_rejected",
      "text": "驳回",
      "properties": {"conditionExpression": "rejected"}
    }
  ]
}',
  0
);

-- ----------------------------
-- 3. 创建节点配置（审批人分配）
-- ----------------------------

-- 运营经理审批节点
INSERT INTO wf_node_config
(id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, status)
VALUES (78002, 78001, 'node_operation_approve', '运营经理审批', 'task', 'ROLE', 'operation_manager', '运营经理', 1);

-- 财务经理审批节点
INSERT INTO wf_node_config
(id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, status)
VALUES (78003, 78001, 'node_finance_approve', '财务经理审批', 'task', 'ROLE', 'finance_manager', '财务经理', 1);

-- ----------------------------
-- 4. 注册 SETTLEMENT 业务类型并关联流程定义
-- ----------------------------

INSERT INTO wf_business_process
(id, business_type, business_type_name, process_definition_id, process_key, process_name, auto_start, callback_class, status)
VALUES (78004, 'SETTLEMENT', '联营结算审批', 78001, 'SETTLEMENT_CONFIRM_TWO_LEVEL', '联营结算两级审批', 0, 'settlementWorkflowCallback', 1);

-- ----------------------------
-- 5. 注册通知模板
-- ----------------------------

INSERT INTO sys_notification_template
(template_key, template_name, type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('SETTLEMENT_APPROVED', '联营结算审批通过', 'APPROVAL', '联营结算审批通过 - {bizNo}', '联营结算单 {bizNo} 已审批通过，请查看详情。', '/payment/joint-settlement?id={bizId}', '', 1, 'NORMAL', 'BILLING', 'IN_APP', 1);

INSERT INTO sys_notification_template
(template_key, template_name, type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
  ('SETTLEMENT_REJECTED', '联营结算审批驳回', 'APPROVAL', '联营结算审批驳回 - {bizNo}', '联营结算单 {bizNo} 已被驳回，请查看详情。', '/payment/joint-settlement?id={bizId}', '', 1, 'NORMAL', 'BILLING', 'IN_APP', 1);

-- ----------------------------
-- 验证（执行后取消注释检查）
-- ----------------------------
-- SELECT id, process_key, process_name, business_type, deployed, status FROM wf_process_definition WHERE id = 78001;
-- SELECT id, node_id, node_name, assignee_type, assignee_ids FROM wf_node_config WHERE process_definition_id = 78001;
-- SELECT id, business_type, process_key, callback_class FROM wf_business_process WHERE business_type = 'SETTLEMENT';
-- SELECT template_key, title_pattern FROM sys_notification_template WHERE template_key IN ('SETTLEMENT_APPROVED','SETTLEMENT_REJECTED');
