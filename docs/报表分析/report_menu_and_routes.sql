-- ============================================================
-- 报表中心 - 营运报表菜单配置
-- ============================================================

-- 1. 新增二级目录：营运报表
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6040, '营运报表', 60, 4, 'operation', NULL, 'M', NULL, 'BarChart3', 1, 1);

-- 2. 营运报表 - 子页面
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6041, '销售坪效分析', 6040, 1, 'sales-efficiency', 'report/operation/SalesEfficiency', 'C', 'report:operation:salesEfficiency', 'TrendingUp', 1, 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6042, '租户异动监控', 6040, 2, 'merchant-anomaly', 'report/operation/MerchantAnomaly', 'C', 'report:operation:merchantAnomaly', 'AlertTriangle', 1, 1);

-- 3. 给超级管理员角色分配权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id IN (6040, 6041, 6042);
