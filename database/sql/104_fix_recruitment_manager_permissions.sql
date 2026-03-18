-- =============================================
-- 104: 修复招商经理角色权限分配错误
-- 问题：39_recruitment_manager_menu_permissions.sql 使用 role_id=2（系统管理员）
--       但招商经理的实际 role_id=3
-- =============================================

-- 1. 确认角色ID
SELECT id, role_name, role_key FROM sys_role WHERE role_key IN ('recruitment_manager', 'system_admin');

-- 2. 为招商经理 (role_id=3) 补充缺失的权限

-- 合同管理目录及子菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 30);   -- 合同管理（目录）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 31);   -- 租赁合同（页面）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 3101); -- 合同查询（按钮）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 3102); -- 合同新增（按钮）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 3103); -- 合同修改（按钮）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 3105); -- 合同状态（按钮）

-- 工作流目录及子菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 2000); -- 工作流程（目录）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 2001); -- 待办任务（页面）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 2002); -- 已完成（页面）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (3, 2003); -- 我发起的（页面）

-- 3. 为招商经理分配移动端工作台权限
-- 首先确认招商工作台权限菜单的ID
SELECT id, menu_name, perms FROM sys_menu WHERE perms = 'mobile:workbench:leasing';

-- 分配招商工作台权限 (假设菜单ID为 900013 或 900023)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 3, id FROM sys_menu WHERE perms = 'mobile:workbench:leasing';

-- 4. 验证结果
SELECT r.id, r.role_name, r.role_key, m.id as menu_id, m.menu_name, m.perms
FROM sys_role r
JOIN sys_role_menu rm ON r.id = rm.role_id
JOIN sys_menu m ON rm.menu_id = m.id
WHERE r.role_key = 'recruitment_manager'
ORDER BY m.id;

-- =============================================
-- 执行后，用户 222222 需要重新登录小程序以刷新权限
-- =============================================
