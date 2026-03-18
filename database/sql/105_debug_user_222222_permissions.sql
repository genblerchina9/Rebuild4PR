-- =============================================
-- 105: 调试用户 222222 的权限配置
-- =============================================

-- 1. 查看用户 222222 的基本信息
SELECT id, username, realname, status FROM sys_user WHERE username = '222222';

-- 2. 查看用户 222222 被分配了哪些角色
SELECT u.username, r.id as role_id, r.role_name, r.role_key
FROM sys_user u
JOIN sys_user_role ur ON u.id = ur.user_id
JOIN sys_role r ON ur.role_id = r.id
WHERE u.username = '222222';

-- 3. 查看这些角色被分配了哪些移动端工作台权限
SELECT r.role_name, r.role_key, m.id as menu_id, m.menu_name, m.perms
FROM sys_role r
JOIN sys_role_menu rm ON r.id = rm.role_id
JOIN sys_menu m ON rm.menu_id = m.id
WHERE r.id IN (SELECT ur.role_id FROM sys_user_role ur JOIN sys_user u ON ur.user_id = u.id WHERE u.username = '222222')
  AND m.perms LIKE 'mobile:workbench%'
ORDER BY r.role_name, m.perms;

-- 4. 检查 mobile:workbench:leasing 权限菜单是否存在
SELECT id, menu_name, perms, status FROM sys_menu WHERE perms = 'mobile:workbench:leasing';

-- 5. 检查招商经理角色是否被分配了 leasing 权限
SELECT r.id, r.role_name, r.role_key, m.id as menu_id, m.menu_name, m.perms
FROM sys_role r
LEFT JOIN sys_role_menu rm ON r.id = rm.role_id
LEFT JOIN sys_menu m ON rm.menu_id = m.id AND m.perms = 'mobile:workbench:leasing'
WHERE r.role_key = 'recruitment_manager';

-- 6. 最终：模拟后端权限查询，看用户 222222 实际会获得哪些权限
SELECT DISTINCT m.perms
FROM sys_menu m
LEFT JOIN sys_role_menu rm ON m.id = rm.menu_id
LEFT JOIN sys_user_role ur ON rm.role_id = ur.role_id
LEFT JOIN sys_user u ON ur.user_id = u.id
WHERE u.username = '222222'
  AND m.status = 1
  AND m.perms IS NOT NULL
  AND m.perms != ''
  AND m.perms LIKE 'mobile:workbench%'
ORDER BY m.perms;

-- =============================================
-- 如果第6步查询结果中没有 'mobile:workbench:leasing'
-- 说明权限没有正确分配，需要执行修复
-- =============================================
