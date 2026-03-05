-- ============================================================
-- 58_merchant_account_system.sql
-- 商户身份体系：sys_user扩展 + 商户角色权限 + 退场交还字段
-- ============================================================

-- 1. sys_user 扩展字段
ALTER TABLE sys_user
  ADD COLUMN user_type VARCHAR(20) DEFAULT 'STAFF' COMMENT '用户类型 STAFF=商管 MERCHANT=商户',
  ADD COLUMN merchant_id BIGINT NULL COMMENT '关联商户ID (仅MERCHANT类型)';

ALTER TABLE sys_user ADD INDEX idx_sys_user_merchant_id (merchant_id);

-- 2. 新增商户角色
INSERT INTO sys_role (id, role_name, role_key, role_sort, status, create_by, create_time)
VALUES (100, '商户', 'merchant', 99, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- 3. 商户权限菜单项（type=F 按钮级，不在菜单显示）
-- 基础权限（装修中即可用）
INSERT INTO sys_menu (id, menu_name, parent_id, menu_type, visible, status, perms, create_by, create_time) VALUES
(900010, '商户工作台', 0, 'F', 0, 1, 'mobile:workbench:merchant', 'system', NOW()),
(900011, '查看合同', 0, 'F', 0, 1, 'merchant:contract:view', 'system', NOW()),
(900012, '查看装修进度', 0, 'F', 0, 1, 'merchant:renovation:view', 'system', NOW()),
(900013, '物业报修', 0, 'F', 0, 1, 'merchant:workorder:create', 'system', NOW()),
(900014, '接收通知', 0, 'F', 0, 1, 'merchant:notification:view', 'system', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 全功能权限（开业后可用，merchant角色静态持有，由业务层按状态控制）
INSERT INTO sys_menu (id, menu_name, parent_id, menu_type, visible, status, perms, create_by, create_time) VALUES
(900020, '销售上报', 0, 'F', 0, 1, 'merchant:sales:submit', 'system', NOW()),
(900021, '查看账单', 0, 'F', 0, 1, 'merchant:bill:view', 'system', NOW()),
(900022, '查看退场', 0, 'F', 0, 1, 'merchant:termination:view', 'system', NOW()),
(900023, '确认交还', 0, 'F', 0, 1, 'merchant:termination:handover', 'system', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 4. merchant角色绑定所有商户权限（含mobile:access）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(100, 900001),
(100, 900010), (100, 900011), (100, 900012), (100, 900013), (100, 900014),
(100, 900020), (100, 900021), (100, 900022), (100, 900023);

-- 5. contract_termination 新增交还确认字段
ALTER TABLE contract_termination
  ADD COLUMN handover_confirmed TINYINT DEFAULT 0 COMMENT '商户交还确认 0=未确认 1=已确认',
  ADD COLUMN handover_time DATETIME COMMENT '交还确认时间',
  ADD COLUMN handover_images TEXT COMMENT '交还确认照片JSON数组',
  ADD COLUMN handover_remark VARCHAR(500) COMMENT '交还备注';
