-- 退场管理列表页菜单（type=C 页面级），挂在营运管理下
SET @operation_menu_id = (SELECT id FROM sys_menu WHERE path = 'operation' AND menu_type = 'M' LIMIT 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (5500, '退场管理', COALESCE(@operation_menu_id, 0), 60, 'termination', 'operation/termination/index', 'C', 1, 1, 'merchant:termination:query', 'LogOut', 'admin', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), component = VALUES(component), parent_id = COALESCE(@operation_menu_id, 0);

-- 将按钮权限 5501-5505 挂到退场管理菜单 5500 下
UPDATE sys_menu SET parent_id = 5500 WHERE id IN (5501, 5502, 5503, 5504, 5505);

-- 为 admin 角色分配页面菜单权限
SET @admin_role_id = (SELECT id FROM sys_role WHERE role_key = 'admin' LIMIT 1);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (@admin_role_id, 5500);
