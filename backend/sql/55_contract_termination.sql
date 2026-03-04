-- =====================================================
-- 55_contract_termination.sql
-- 合同终止与退场管理 - 建表 + 菜单权限 + 工作流配置
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 创建退场申请表
-- ----------------------------
CREATE TABLE IF NOT EXISTS contract_termination (
    id                    BIGINT PRIMARY KEY COMMENT '主键ID',
    termination_no        VARCHAR(32)    NOT NULL COMMENT '退场编号 TC-YYYYMMDD-NNN',
    contract_id           BIGINT         NOT NULL COMMENT '关联合同ID',
    contract_no           VARCHAR(32)    DEFAULT NULL COMMENT '合同编号(冗余)',
    merchant_id           BIGINT         DEFAULT NULL COMMENT '商户ID',
    merchant_name         VARCHAR(100)   DEFAULT NULL COMMENT '商户名称(冗余)',
    asset_id              BIGINT         DEFAULT NULL COMMENT '铺位ID',
    asset_name            VARCHAR(100)   DEFAULT NULL COMMENT '铺位名称(冗余)',

    -- 退场信息
    termination_type      VARCHAR(20)    NOT NULL COMMENT '退场类型: NORMAL_EXPIRY-正常到期 / EARLY_TERMINATION-提前终止',
    exit_reason           VARCHAR(20)    DEFAULT NULL COMMENT '退场原因: CONTRACT_EXPIRED / BREACH / NEGOTIATED / OTHER',
    exit_date             DATE           NOT NULL COMMENT '实际退场日期',
    contract_end_date     DATE           DEFAULT NULL COMMENT '合同到期日(冗余)',
    remark                TEXT           DEFAULT NULL COMMENT '备注',

    -- 费用结算
    total_outstanding     DECIMAL(12,2)  DEFAULT 0 COMMENT '应收未收',
    total_refundable      DECIMAL(12,2)  DEFAULT 0 COMMENT '应退金额(押金等)',
    penalty_amount        DECIMAL(12,2)  DEFAULT 0 COMMENT '违约金(手动填写)',
    net_settlement        DECIMAL(12,2)  DEFAULT 0 COMMENT '净结算(正=商户欠款,负=商场退款)',
    settlement_remark     TEXT           DEFAULT NULL COMMENT '结算备注',

    -- 流程状态
    status                VARCHAR(20)    DEFAULT 'DRAFT' COMMENT '退场状态: DRAFT/PENDING/COMPLETED/CANCELLED',
    approval_status       VARCHAR(20)    DEFAULT NULL COMMENT '审批状态: PENDING/APPROVED/REJECTED',
    approval_instance_id  BIGINT         DEFAULT NULL COMMENT '审批流程实例ID',

    -- 审计
    deleted               TINYINT        DEFAULT 0 COMMENT '逻辑删除: 0-未删 1-已删',
    create_by             VARCHAR(64)    DEFAULT NULL COMMENT '创建人',
    create_time           DATETIME       DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by             VARCHAR(64)    DEFAULT NULL COMMENT '更新人',
    update_time           DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_contract_id (contract_id),
    INDEX idx_merchant_id (merchant_id),
    INDEX idx_asset_id (asset_id),
    INDEX idx_status (status),
    UNIQUE KEY uk_termination_no (termination_no)
) COMMENT='合同退场申请' DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------
-- 2. 注册退场业务类型到工作流字典
-- ----------------------------
INSERT INTO wf_business_type (type_code, type_name, type_name_en, parent_code, sort_order) VALUES
('CONTRACT_TERMINATION', '合同退场', 'Contract Termination', 'CONTRACT', 5)
ON DUPLICATE KEY UPDATE type_name = VALUES(type_name), type_name_en = VALUES(type_name_en);

-- ----------------------------
-- 3. 创建退场审批流程定义（三节点：招商确认→财务结算确认→运营交还确认）
-- ----------------------------
INSERT INTO wf_process_definition
(id, process_key, process_name, process_version, business_type, deployed, deploy_time, status, sort_order, description, graph_data, deleted)
VALUES (
  55001,
  'contract-termination-approval',
  '退场审批流程',
  1,
  'CONTRACT_TERMINATION',
  1,
  NOW(),
  1,
  0,
  '退场审批流程：招商确认→财务结算确认→运营交还确认。全部通过后合同终止、铺位释放。',
  '{
  "nodes": [
    {"id": "node_start", "type": "circle", "text": "开始", "x": 300, "y": 60, "properties": {"name": "开始"}},
    {"id": "node_recruitment", "type": "rect", "text": "招商确认", "x": 300, "y": 180,
      "properties": {"name": "招商确认", "assigneeType": "ROLE", "assigneeIds": "recruitment_manager", "assigneeNames": "招商经理"}},
    {"id": "node_finance", "type": "rect", "text": "财务结算确认", "x": 300, "y": 300,
      "properties": {"name": "财务结算确认", "assigneeType": "ROLE", "assigneeIds": "finance_manager", "assigneeNames": "财务经理"}},
    {"id": "node_operation", "type": "rect", "text": "运营交还确认", "x": 300, "y": 420,
      "properties": {"name": "运营交还确认", "assigneeType": "ROLE", "assigneeIds": "operation_manager", "assigneeNames": "运营经理"}},
    {"id": "node_end_approved", "type": "end", "text": "结束", "x": 300, "y": 540, "properties": {"name": "结束"}},
    {"id": "node_end_rejected_1", "type": "end", "text": "驳回结束", "x": 520, "y": 180, "properties": {"name": "驳回结束"}},
    {"id": "node_end_rejected_2", "type": "end", "text": "驳回结束", "x": 520, "y": 300, "properties": {"name": "驳回结束"}},
    {"id": "node_end_rejected_3", "type": "end", "text": "驳回结束", "x": 520, "y": 420, "properties": {"name": "驳回结束"}}
  ],
  "edges": [
    {"id": "edge_start_to_recruitment", "type": "polyline", "sourceNodeId": "node_start", "targetNodeId": "node_recruitment"},
    {"id": "edge_recruitment_to_finance", "type": "polyline", "sourceNodeId": "node_recruitment", "targetNodeId": "node_finance", "text": "通过", "properties": {"conditionExpression": "approved"}},
    {"id": "edge_recruitment_rejected", "type": "polyline", "sourceNodeId": "node_recruitment", "targetNodeId": "node_end_rejected_1", "text": "驳回", "properties": {"conditionExpression": "rejected"}},
    {"id": "edge_finance_to_operation", "type": "polyline", "sourceNodeId": "node_finance", "targetNodeId": "node_operation", "text": "通过", "properties": {"conditionExpression": "approved"}},
    {"id": "edge_finance_rejected", "type": "polyline", "sourceNodeId": "node_finance", "targetNodeId": "node_end_rejected_2", "text": "驳回", "properties": {"conditionExpression": "rejected"}},
    {"id": "edge_operation_to_end", "type": "polyline", "sourceNodeId": "node_operation", "targetNodeId": "node_end_approved", "text": "通过", "properties": {"conditionExpression": "approved"}},
    {"id": "edge_operation_rejected", "type": "polyline", "sourceNodeId": "node_operation", "targetNodeId": "node_end_rejected_3", "text": "驳回", "properties": {"conditionExpression": "rejected"}}
  ]
}',
  0
)
ON DUPLICATE KEY UPDATE process_name = VALUES(process_name);

-- ----------------------------
-- 4. 节点配置
-- ----------------------------
INSERT INTO wf_node_config
(id, process_definition_id, node_id, node_name, node_type, assignee_type, assignee_ids, assignee_names, status)
VALUES
(55002, 55001, 'node_recruitment', '招商确认', 'task', 'ROLE', 'recruitment_manager', '招商经理', 1),
(55003, 55001, 'node_finance', '财务结算确认', 'task', 'ROLE', 'finance_manager', '财务经理', 1),
(55004, 55001, 'node_operation', '运营交还确认', 'task', 'ROLE', 'operation_manager', '运营经理', 1)
ON DUPLICATE KEY UPDATE node_name = VALUES(node_name);

-- ----------------------------
-- 5. 注册业务流程关联
-- ----------------------------
INSERT INTO wf_business_process
(id, business_type, business_type_name, process_definition_id, process_key, process_name, auto_start, callback_class, status)
VALUES (55005, 'CONTRACT_TERMINATION', '退场审批', 55001, 'contract-termination-approval', '退场审批流程', 0, 'contractTerminationCallback', 1)
ON DUPLICATE KEY UPDATE process_definition_id = VALUES(process_definition_id);

-- ----------------------------
-- 6. 菜单权限（退场管理作为合同子菜单按钮权限）
-- ----------------------------

-- 查找合同管理菜单ID
SET @contract_menu_id = (SELECT id FROM sys_menu WHERE path = 'contract' AND component LIKE '%contract/index%' LIMIT 1);

-- 添加退场相关按钮权限（挂在合同管理菜单下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(5501, '退场查询', COALESCE(@contract_menu_id, 0), 20, '', NULL, 'F', 1, 1, 'merchant:termination:query', '#', 'admin', NOW()),
(5502, '退场新增', COALESCE(@contract_menu_id, 0), 21, '', NULL, 'F', 1, 1, 'merchant:termination:add', '#', 'admin', NOW()),
(5503, '退场编辑', COALESCE(@contract_menu_id, 0), 22, '', NULL, 'F', 1, 1, 'merchant:termination:edit', '#', 'admin', NOW()),
(5504, '退场删除', COALESCE(@contract_menu_id, 0), 23, '', NULL, 'F', 1, 1, 'merchant:termination:delete', '#', 'admin', NOW()),
(5505, '退场提交审批', COALESCE(@contract_menu_id, 0), 24, '', NULL, 'F', 1, 1, 'merchant:termination:submit', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

-- ----------------------------
-- 7. 为 admin 角色分配退场权限
-- ----------------------------
SET @admin_role_id = (SELECT id FROM sys_role WHERE role_key = 'admin' LIMIT 1);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT @admin_role_id, id FROM sys_menu WHERE id IN (5501, 5502, 5503, 5504, 5505);

-- 为 recruitment_manager 角色分配退场权限
SET @rm_role_id = (SELECT id FROM sys_role WHERE role_key = 'recruitment_manager' LIMIT 1);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT @rm_role_id, id FROM sys_menu WHERE id IN (5501, 5502, 5503, 5504, 5505)
AND @rm_role_id IS NOT NULL;

-- =====================================================
-- 验证（执行后取消注释检查）
-- =====================================================
-- SELECT * FROM contract_termination LIMIT 0;
-- SELECT * FROM wf_business_type WHERE type_code = 'CONTRACT_TERMINATION';
-- SELECT * FROM wf_process_definition WHERE id = 55001;
-- SELECT * FROM wf_node_config WHERE process_definition_id = 55001;
-- SELECT * FROM wf_business_process WHERE business_type = 'CONTRACT_TERMINATION';
-- SELECT * FROM sys_menu WHERE id BETWEEN 5501 AND 5505;
