-- ============================================================
-- 第三阶段报表菜单（T11-T15）
-- 物业工单报表、广告位经营报表
-- ============================================================

-- 物业报表 - 父目录（under 报表中心 id=60）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6050, '物业报表', 60, 4, 'property', NULL, 'M', NULL, 'BarChart3', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 物业报表 - 工单统计
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6051, '工单统计', 6050, 1, 'work-order-statistics', 'report/property/WorkOrderStatistics', 'C', 'report:property:workOrderStatistics', 'BarChart', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 物业报表 - 工单分布
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6052, '工单分布', 6050, 2, 'work-order-distribution', 'report/property/WorkOrderDistribution', 'C', 'report:property:workOrderDistribution', 'PieChart', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 物业报表 - 工单效率
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6053, '工单效率', 6050, 3, 'work-order-efficiency', 'report/property/WorkOrderEfficiency', 'C', 'report:property:workOrderEfficiency', 'TrendingUp', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 物业报表 - 广告位概览
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6060, '广告位概览', 6050, 4, 'advertising-overview', 'report/property/AdvertisingOverview', 'C', 'report:property:advertisingOverview', 'Monitor', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 物业报表 - 广告位分析
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6061, '广告位分析', 6050, 5, 'advertising-analysis', 'report/property/AdvertisingAnalysis', 'C', 'report:property:advertisingAnalysis', 'LineChart', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 为超级管理员角色分配菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id IN (6051, 6052, 6053, 6060, 6061);

-- 为物业主管角色(id=6)分配报表权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 6, id FROM sys_menu WHERE id IN (6051, 6052, 6053, 6060, 6061);
