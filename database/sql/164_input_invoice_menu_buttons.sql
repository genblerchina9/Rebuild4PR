-- =============================================================
-- Phase 1-B · Task 2
-- 进项发票核验 F型按钮权限
-- 父菜单: 进项发票核验 id=2047650000000000001
-- =============================================================

-- 发票录入
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000021, '发票录入', 2047650000000000001, 1, '', '', 'F', 1, 1, 'joint:invoice:verify:create', NULL, 0, NOW());

-- 发票核验
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000022, '发票核验', 2047650000000000001, 2, '', '', 'F', 1, 1, 'joint:invoice:verify:check', NULL, 0, NOW());

-- 差异处理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000023, '差异处理', 2047650000000000001, 3, '', '', 'F', 1, 1, 'joint:invoice:verify:discrepancy', NULL, 0, NOW());

-- 导出
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000024, '导出', 2047650000000000001, 4, '', '', 'F', 1, 1, 'joint:invoice:verify:export', NULL, 0, NOW());