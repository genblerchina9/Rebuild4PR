-- =============================================================
-- Phase 1-C · Task 1
-- 报表中心 → 销售面板菜单 + R1~R8 权限
-- 报表中心 id=60
-- =============================================================

-- 销售面板目录（M型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000001, '销售面板', 60, 10, 'sales-panel', NULL, 'M', 1, 1, NULL, 'BarChart3', 0, NOW());

-- R1 销售日报
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000011, '销售日报', 2047660000000000001, 1, 'r1-daily', 'report/sales/R1Daily', 'C', 1, 1, 'report:r1', 'CalendarDays', 0, NOW());

-- R2 销售月报
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000012, '销售月报', 2047660000000000001, 2, 'r2-monthly', 'report/sales/R2Monthly', 'C', 1, 1, 'report:r2', 'CalendarRange', 0, NOW());

-- R3 销售明细
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000013, '销售明细', 2047660000000000001, 3, 'r3-detail', 'report/sales/R3Detail', 'C', 1, 1, 'report:r3', 'FileSearch', 0, NOW());

-- R4 销售排行
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000014, '销售排行', 2047660000000000001, 4, 'r4-ranking', 'report/sales/R4Ranking', 'C', 1, 1, 'report:r4', 'Trophy', 0, NOW());

-- R5 销售结构
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000015, '销售结构', 2047660000000000001, 5, 'r5-structure', 'report/sales/R5Structure', 'C', 1, 1, 'report:r5', 'PieChart', 0, NOW());

-- R6 客单分析
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000016, '客单分析', 2047660000000000001, 6, 'r6-customer', 'report/sales/R6Customer', 'C', 1, 1, 'report:r6', 'Users', 0, NOW());

-- R7 退货分析
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000017, '退货分析', 2047660000000000001, 7, 'r7-return', 'report/sales/R7Return', 'C', 1, 1, 'report:r7', 'Undo2', 0, NOW());

-- R8 销售趋势
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000018, '销售趋势', 2047660000000000001, 8, 'r8-trend', 'report/sales/R8Trend', 'C', 1, 1, 'report:r8', 'TrendingUp', 0, NOW());

-- 导出按钮（F型，放在各报表下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000031, '导出R1', 2047660000000000011, 1, '', '', 'F', 1, 1, 'report:r1:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000032, '导出R2', 2047660000000000012, 1, '', '', 'F', 1, 1, 'report:r2:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000033, '导出R3', 2047660000000000013, 1, '', '', 'F', 1, 1, 'report:r3:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000034, '导出R4', 2047660000000000014, 1, '', '', 'F', 1, 1, 'report:r4:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000035, '导出R5', 2047660000000000015, 1, '', '', 'F', 1, 1, 'report:r5:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000036, '导出R6', 2047660000000000016, 1, '', '', 'F', 1, 1, 'report:r6:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000037, '导出R7', 2047660000000000017, 1, '', '', 'F', 1, 1, 'report:r7:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047660000000000038, '导出R8', 2047660000000000018, 1, '', '', 'F', 1, 1, 'report:r8:export', NULL, 0, NOW());
