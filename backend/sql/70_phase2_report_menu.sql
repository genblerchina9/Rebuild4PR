-- ============================================================
-- 第二阶段报表菜单（T6-T10）
-- 意向转化漏斗、品牌与业态结构、销售额统计、开业筹备进度
-- ============================================================

-- 招商报表 - 意向转化漏斗
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6022, '意向转化漏斗', 6020, 2, 'conversion-funnel', 'report/leasing/ConversionFunnel', 'C', 'report:leasing:funnel', 'Filter', 1, 1);

-- 招商报表 - 品牌与业态结构
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6023, '品牌与业态结构', 6020, 3, 'brand-structure', 'report/leasing/BrandStructure', 'C', 'report:leasing:brand', 'PieChart', 1, 1);

-- 运营报表 - 销售额统计
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6043, '销售额统计', 6040, 3, 'sales-statistics', 'report/operation/SalesStatistics', 'C', 'report:operation:sales', 'TrendCharts', 1, 1);

-- 运营报表 - 开业筹备进度
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6044, '开业筹备进度', 6040, 4, 'opening-progress', 'report/operation/OpeningProgress', 'C', 'report:operation:opening', 'Calendar', 1, 1);

-- 为超级管理员角色分配菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id IN (6022, 6023, 6043, 6044);
