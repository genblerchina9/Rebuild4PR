-- =====================================================
-- 34_cleanup_duplicate_placement_menu.sql
-- 清理重复的落位菜单（保留"品牌落位"，删除"模拟落位"）
-- =====================================================

USE mall_manage_system;

-- 删除旧的"模拟落位"菜单（保留"品牌落位"）
DELETE FROM sys_menu WHERE id = 1212;

-- 删除可能存在的角色菜单关联
DELETE FROM sys_role_menu WHERE menu_id = 1212;

-- 确认结果
SELECT id, menu_name, parent_id, path, component
FROM sys_menu
WHERE menu_name LIKE '%落位%' OR path LIKE '%placement%'
ORDER BY id;
