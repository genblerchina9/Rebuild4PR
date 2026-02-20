-- 修复菜单1006的parent_id，将父级从1000改为1（系统管理）
-- 执行时间：2026-02-14

-- 1. 先检查当前状态
SELECT 'Before fix:' as status;
SELECT id, menu_name, parent_id FROM sys_menu WHERE id = 1006;

-- 2. 修复parent_id
UPDATE sys_menu SET parent_id = 1 WHERE id = 1006;

-- 3. 验证修复结果
SELECT 'After fix:' as status;
SELECT id, menu_name, parent_id FROM sys_menu WHERE id = 1006;

-- 4. 显示系统管理下的所有子菜单
SELECT 'System Management Children:' as status;
SELECT id, menu_name, order_num FROM sys_menu WHERE parent_id = 1 ORDER BY order_num;
