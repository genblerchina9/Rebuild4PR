-- ============================================================
-- 报表中心 - 完整菜单权限配置
-- 包含：营运报表目录、总经理驾驶舱、按钮权限
-- ============================================================

-- 1. 新增二级目录：营运报表
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6040, '营运报表', 60, 4, 'operation', NULL, 'M', NULL, 'BarChart3', 1, 1);

-- 2. 营运报表 - 子页面
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6041, '销售坪效分析', 6040, 1, 'sales-efficiency', 'report/operation/SalesEfficiency', 'C', 'report:operation:salesEfficiency', 'TrendingUp', 1, 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6042, '租户异动监控', 6040, 2, 'merchant-anomaly', 'report/operation/MerchantAnomaly', 'C', 'report:operation:merchantAnomaly', 'AlertTriangle', 1, 1);

-- 3. 总经理驾驶舱 - 更新已有占位菜单 (确保component路径正确)
-- 先检查是否已有驾驶舱菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6050, '总经理驾驶舱', 60, 0, 'dashboard', 'report/dashboard/index', 'C', 'report:dashboard:view', 'DataAnalysis', 1, 1);

-- 4. 导出按钮权限（各报表页面）
-- 销售坪效导出
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (60410, '导出', 6041, 1, '', NULL, 'F', 'report:operation:salesEfficiency:export', NULL, 0, 1);

-- 租户异动导出
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (60420, '导出', 6042, 1, '', NULL, 'F', 'report:operation:merchantAnomaly:export', NULL, 0, 1);

-- 5. 给超级管理员角色分配权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id IN (6040, 6041, 6042, 6050, 60410, 60420);

-- 6. 给营运经理角色分配营运报表权限（如果角色存在）
-- INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
-- SELECT role_id, menu_id FROM sys_role, sys_menu
-- WHERE role_key = 'operation_manager' AND menu_id IN (6040, 6041, 6042, 60410, 60420);
