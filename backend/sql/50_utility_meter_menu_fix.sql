-- =============================================================
-- 水电煤菜单修复 - 子菜单直接放入能源管理(id=100)
-- =============================================================

-- 1. 恢复 id=1500 为原始打印模板菜单
UPDATE sys_menu SET
  menu_name = '打印模板',
  parent_id = 1,
  order_num = 15,
  path = 'printTemplate',
  component = 'system/printTemplate/index',
  menu_type = 'C',
  perms = 'system:printTemplate:list',
  icon = 'Printer'
WHERE id = 1500;

-- 2. 将子菜单直接放到能源管理(id=100)下
UPDATE sys_menu SET parent_id = 100 WHERE id IN (1501, 1502, 1503);

-- 3. 删除"水电煤管理"目录(id=1510)
DELETE FROM sys_role_menu WHERE menu_id = 1510;
DELETE FROM sys_menu WHERE id = 1510;
