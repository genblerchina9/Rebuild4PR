-- =============================================
-- 102: 修复招商工作台权限分配
-- 解决 58_merchant_account_system.sql 和 59_mobile_workbench_permissions.sql 菜单ID冲突问题
-- =============================================

-- 问题：两个SQL文件使用了相同的菜单ID范围 900010-900013
-- 58_merchant_account_system.sql: 商户权限 (900010-900014)
-- 59_mobile_workbench_permissions.sql: 工作台权限 (900010-900013)
--
-- 解决方案：将工作台权限菜单ID改为 900020-900023，避免冲突

-- 1. 首先检查当前数据库中的菜单情况
SELECT id, menu_name, parent_id, perms FROM sys_menu WHERE id BETWEEN 900010 AND 900024 ORDER BY id;

-- 2. 如果 900020-900023 不存在，创建新的工作台权限菜单
-- 2.1 删除旧的冲突工作台权限菜单（如果存在）
DELETE FROM sys_role_menu WHERE menu_id IN (900010, 900011, 900012, 900013)
  AND menu_id IN (SELECT id FROM sys_menu WHERE parent_id = 900001);

DELETE FROM sys_menu WHERE id IN (900010, 900011, 900012, 900013) AND parent_id = 900001;

-- 2.2 创建新的工作台权限菜单（使用 900020-900023）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark)
VALUES
(900020, '物业工作台', 900001, 1, '', NULL, 'F', 0, 1, 'mobile:workbench:property', '#', 'system', '控制小程序物业工作台页签可见性'),
(900021, '营运工作台', 900001, 2, '', NULL, 'F', 0, 1, 'mobile:workbench:operation', '#', 'system', '控制小程序营运工作台页签可见性'),
(900022, '财务工作台', 900001, 3, '', NULL, 'F', 0, 1, 'mobile:workbench:finance', '#', 'system', '控制小程序财务工作台页签可见性'),
(900023, '招商工作台', 900001, 4, '', NULL, 'F', 0, 1, 'mobile:workbench:leasing', '#', 'system', '控制小程序招商工作台页签可见性')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms);

-- 3. 为 admin 角色(role_id=1)分配所有工作台权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900020);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900021);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900022);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900023);

-- 4. 为招商经理角色分配招商工作台权限
-- 先查找招商经理角色ID
SET @recruitment_role_id = (SELECT id FROM sys_role WHERE role_key = 'recruitment_manager' LIMIT 1);

-- 如果招商经理角色存在，分配权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT @recruitment_role_id, 900023
WHERE @recruitment_role_id IS NOT NULL;

-- 5. 如果需要为其他角色也分配招商工作台权限，可以执行以下语句（请替换实际的角色ID）
-- INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (角色ID, 900023);

-- 6. 验证结果
SELECT r.id as role_id, r.role_name, r.role_key, m.id as menu_id, m.menu_name, m.perms
FROM sys_role r
JOIN sys_role_menu rm ON r.id = rm.role_id
JOIN sys_menu m ON rm.menu_id = m.id
WHERE m.parent_id = 900001 OR m.id = 900001
ORDER BY r.id, m.order_num;

-- =============================================
-- 说明：
-- 执行此脚本后，需要用户重新登录小程序以刷新权限
-- =============================================
