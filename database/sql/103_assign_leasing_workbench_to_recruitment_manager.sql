-- =============================================
-- 103: 为招商经理角色分配招商工作台权限
-- =============================================

-- 查看当前招商工作台权限菜单的ID
SELECT id, menu_name, perms FROM sys_menu WHERE perms = 'mobile:workbench:leasing';

-- 为招商经理角色 (role_id = 2, role_key = 'recruitment_manager') 分配招商工作台权限
-- 假设菜单ID是 900013 (根据 59_mobile_workbench_permissions.sql)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 900013);

-- 如果菜单ID已经改变，需要先查询正确的ID
-- SET @leasing_menu_id = (SELECT id FROM sys_menu WHERE perms = 'mobile:workbench:leasing' LIMIT 1);
-- INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, @leasing_menu_id);

-- 验证分配结果
SELECT r.id, r.role_name, r.role_key, m.id as menu_id, m.menu_name, m.perms
FROM sys_role r
JOIN sys_role_menu rm ON r.id = rm.role_id
JOIN sys_menu m ON rm.menu_id = m.id
WHERE r.role_key = 'recruitment_manager' AND m.perms LIKE 'mobile:workbench%';

-- =============================================
-- 执行后，用户 222222 需要重新登录小程序以刷新权限
-- =============================================
