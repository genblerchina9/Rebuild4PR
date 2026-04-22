-- ============================================================
-- 年度计划详情页路由（隐藏菜单，不在侧边栏显示）
-- 注意：请根据实际数据库中的 menu_id 调整 parent_id
-- 先查询计划管理目录和年度计划的 menu_id：
--   SELECT id, menu_name, parent_id, path FROM sys_menu WHERE path IN ('annual', '/plan') OR menu_name = '计划管理';
-- ============================================================

USE mall_manage_system;

-- 查找计划管理目录ID和年度计划菜单ID
SET @plan_dir_id = (SELECT id FROM sys_menu WHERE path = '/plan' AND menu_type = 'M' LIMIT 1);
SET @annual_menu_id = (SELECT id FROM sys_menu WHERE path = 'annual' AND parent_id = @plan_dir_id LIMIT 1);

-- 插入隐藏的详情页路由（visible=0 表示不在菜单显示）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES ('年度计划详情', @plan_dir_id, 10, 'annual/:id', 'plan/annual/detail', 'C', 'plan:annual:query', NULL, 0, 1);

-- 为超级管理员分配权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE component = 'plan/annual/detail' AND menu_type = 'C';

SELECT '年度计划详情路由添加完成' AS status;
