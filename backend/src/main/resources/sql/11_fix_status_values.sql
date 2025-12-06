USE mall_manage_system;

-- ----------------------------
-- 修复状态值问题 - 将状态从'0'改为'1'
-- ----------------------------

-- 修复角色状态：将'0'改为'1'（正常）
UPDATE sys_role SET status = '1' WHERE status = '0';

-- 修复菜单状态：将'0'改为'1'（正常）
UPDATE sys_menu SET status = '1' WHERE status = '0';

-- 修复菜单显示状态：'0'表示显示，'1'表示隐藏，这个保持不变
-- UPDATE sys_menu SET visible = '0' WHERE visible = '1';

-- 确保admin用户有正确的角色关联
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- 验证数据
SELECT '=== 角色数据验证 ===' as info;
SELECT id, role_name, role_key, role_sort, data_scope, status FROM sys_role ORDER BY role_sort;

SELECT '=== 菜单数据验证 ===' as info;
SELECT id, menu_name, parent_id, order_num, path, component, menu_type, visible, status FROM sys_menu ORDER BY parent_id, order_num LIMIT 10;

SELECT '=== 用户角色关联验证 ===' as info;
SELECT ur.user_id, u.username, ur.role_id, r.role_name, r.role_key, r.status
FROM sys_user_role ur
JOIN sys_user u ON ur.user_id = u.id
JOIN sys_role r ON ur.role_id = r.id
WHERE ur.user_id = 1;

SELECT '=== 角色菜单关联验证 ===' as info;
SELECT COUNT(*) as total_associations
FROM sys_role_menu rm
JOIN sys_role r ON rm.role_id = r.id
JOIN sys_menu m ON rm.menu_id = m.id
WHERE r.status = '1' AND m.status = '1';

COMMIT;