-- ============================================
-- 商户账号管理 - 菜单与按钮权限
-- ============================================

-- 商户账号管理页面菜单（id=5901），放在系统管理下
SET @system_parent = (SELECT id FROM sys_menu WHERE path = 'system' AND menu_type = 'M' LIMIT 1);
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (5901, '商户账号管理', COALESCE(@system_parent, 0), 15, 'merchantAccount', 'merchant/account/index', 'C', 1, 1, 'merchant:account:list', 'UserCog', 'admin', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = COALESCE(@system_parent, parent_id);

-- 按钮权限（5902-5905）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, menu_type, visible, status, perms, create_by, create_time) VALUES
(5902, '账号新增', 5901, 1, 'F', 1, 1, 'merchant:account:add', 'admin', NOW()),
(5903, '账号解绑', 5901, 2, 'F', 1, 1, 'merchant:account:unbind', 'admin', NOW()),
(5904, '重置密码', 5901, 3, 'F', 1, 1, 'merchant:account:resetPwd', 'admin', NOW()),
(5905, '账号编辑', 5901, 4, 'F', 1, 1, 'merchant:account:edit', 'admin', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- admin 角色授权
SET @admin_role = (SELECT id FROM sys_role WHERE role_key = 'admin' LIMIT 1);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT @admin_role, id FROM sys_menu WHERE id BETWEEN 5901 AND 5905;

-- recruitment_manager 角色授权
SET @rm_role = (SELECT id FROM sys_role WHERE role_key = 'recruitment_manager' LIMIT 1);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT COALESCE(@rm_role, @admin_role), id FROM sys_menu WHERE id BETWEEN 5901 AND 5905;
