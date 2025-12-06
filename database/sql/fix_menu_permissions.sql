-- 修复菜单管理显示问题
-- 重新初始化角色和菜单权限数据

-- 删除现有数据（如果存在）
DELETE FROM sys_role_menu WHERE role_id = 1;
DELETE FROM sys_user_role WHERE user_id = 1;

-- 确保角色存在
INSERT INTO `sys_role` (`id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (1, '超级管理员', 'admin', 1, '1', 1, 1, '1', '0', 'admin', '2025-10-26 10:30:00', '', NULL, '超级管理员')
ON DUPLICATE KEY UPDATE role_name = '超级管理员', role_key = 'admin', status = '1';

-- 确保用户角色关联
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 确保菜单存在（系统管理模块）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES
(1, '系统管理', 0, 1, 'system', NULL, 'M', '0', '1', NULL, 'system', 'admin', '2025-10-26 10:30:00', '', NULL, '系统管理目录'),
(2, '用户管理', 1, 1, 'user', 'system/user/index', 'C', '0', '1', 'system:user:list,system:user:query,system:user:add,system:user:edit,system:user:remove', 'user', 'admin', '2025-10-26 10:30:00', '', NULL, '用户管理菜单'),
(3, '角色管理', 1, 2, 'role', 'system/role/index', 'C', '0', '1', 'system:role:list,system:role:query,system:role:add,system:role:edit,system:role:remove', 'peoples', 'admin', '2025-10-26 10:30:00', '', NULL, '角色管理菜单'),
(4, '菜单管理', 1, 3, 'menu', 'system/menu/index', 'C', '0', '1', 'system:menu:list,system:menu:query,system:menu:add,system:menu:edit,system:menu:remove', 'tree-table', 'admin', '2025-10-26 10:30:00', '', NULL, '菜单管理菜单')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), visible = VALUES(visible), status = VALUES(status);

-- 确保角色菜单关联
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1, 1), (1, 2), (1, 3), (1, 4);

-- 验证数据
SELECT '用户角色关联' as '数据类型', COUNT(*) as '记录数' FROM sys_user_role WHERE user_id = 1 AND role_id = 1
UNION ALL
SELECT '角色菜单关联', COUNT(*) FROM sys_role_menu WHERE role_id = 1 AND menu_id IN (1,2,3,4)
UNION ALL
SELECT '系统管理菜单', COUNT(*) FROM sys_menu WHERE parent_id = 1 AND status = '1'
UNION ALL
SELECT '菜单管理菜单', COUNT(*) FROM sys_menu WHERE id = 4 AND status = '1';