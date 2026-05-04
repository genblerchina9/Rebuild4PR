-- =============================================================
-- Phase 1-D · Task 1
-- 报表中心 → 联营专项菜单 + R9~R12 权限
-- 报表中心 id=60
-- =============================================================

-- 联营专项目录（M型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000001, '联营专项', 60, 20, 'joint-report', NULL, 'M', 1, 1, NULL, 'Handshake', 0, NOW());

-- R9 扣点收入汇总
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000011, '扣点收入汇总', 2047670000000000001, 1, 'r9-commission', 'report/joint/R9Commission', 'C', 1, 1, 'report:r9', 'Percent', 0, NOW());

-- R10 保底执行情况
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000012, '保底执行情况', 2047670000000000001, 2, 'r10-guarantee', 'report/joint/R10Guarantee', 'C', 1, 1, 'report:r10', 'ShieldCheck', 0, NOW());

-- R11 联营月结进度
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000013, '月结进度看板', 2047670000000000001, 3, 'r11-settlement', 'report/joint/R11Settlement', 'C', 1, 1, 'report:r11', 'ClipboardList', 0, NOW());

-- R12 联营商户驾驶舱
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000014, '商户驾驶舱', 2047670000000000001, 4, 'r12-dashboard', 'report/joint/R12Dashboard', 'C', 1, 1, 'report:r12', 'LayoutDashboard', 0, NOW());

-- 导出按钮（F型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000031, '导出R9', 2047670000000000011, 1, '', '', 'F', 1, 1, 'report:r9:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000032, '导出R10', 2047670000000000012, 1, '', '', 'F', 1, 1, 'report:r10:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000033, '导出R11', 2047670000000000013, 1, '', '', 'F', 1, 1, 'report:r11:export', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047670000000000034, '导出R12', 2047670000000000014, 1, '', '', 'F', 1, 1, 'report:r12:export', NULL, 0, NOW());
