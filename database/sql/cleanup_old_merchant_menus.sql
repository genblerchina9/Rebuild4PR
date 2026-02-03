-- 清理旧的招商管理菜单
-- 删除日期: 2026-02-02

-- 1. 删除角色菜单关联
DELETE FROM sys_role_menu WHERE menu_id IN (20, 21, 22, 23);

-- 2. 删除旧的招商管理子菜单
DELETE FROM sys_menu WHERE id IN (21, 22, 23);

-- 3. 删除旧的招商管理父菜单
DELETE FROM sys_menu WHERE id = 20;

-- 验证：检查剩余的招商管理菜单
SELECT id, menu_name, parent_id, path, order_num
FROM sys_menu
WHERE menu_name LIKE '%招商%' OR parent_id = 1200
ORDER BY id;
