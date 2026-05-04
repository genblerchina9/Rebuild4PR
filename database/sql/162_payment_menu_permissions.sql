-- =============================================================
-- Phase 1-A · Task 3
-- 联营付款菜单与权限
-- 联营管理目录 id=2047648090740469763
-- 费用管理目录 id=50
-- =============================================================

-- 进项发票核验（C 型菜单，放在联营管理下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000001, '进项发票核验', 2047648090740469763, 40, 'joint-invoice-verify', 'joint/invoice/verify', 'C', 1, 1, 'joint:invoice:verify:list', 'FileCheck', 0, NOW());

-- 付款管理（C 型菜单，放在联营管理下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000002, '付款管理', 2047648090740469763, 50, 'joint-payment', 'joint/payment/index', 'C', 1, 1, 'joint:payment:manage:list', 'Banknote', 0, NOW());

-- 应付账款（C 型菜单，放在费用管理下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000003, '应付账款', 50, 25, 'payable-bill', 'finance/payable/index', 'C', 1, 1, 'bill:pay:list', 'FileText', 0, NOW());

-- 付款登记（F 型按钮）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000011, '付款登记', 2047650000000000002, 1, '', '', 'F', 1, 1, 'payment:out:create', NULL, 0, NOW());

-- 付款审批（F 型按钮）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000012, '付款审批', 2047650000000000002, 2, '', '', 'F', 1, 1, 'payment:out:approve', NULL, 0, NOW());

-- 付款销账（F 型按钮）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000013, '付款销账', 2047650000000000002, 3, '', '', 'F', 1, 1, 'payment:writeoff', NULL, 0, NOW());

-- 导出（F 型按钮）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047650000000000014, '导出', 2047650000000000002, 4, '', '', 'F', 1, 1, 'payment:out:export', NULL, 0, NOW());
