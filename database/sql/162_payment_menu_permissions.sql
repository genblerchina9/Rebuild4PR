-- =============================================================
-- Phase 1-A · Task 3
-- 联营付款菜单与权限
-- =============================================================

-- 进项发票核验（C 型菜单，放在联营管理下）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '进项发票核验', id, 40, 'joint-invoice-verify', 'joint/invoice/verify', 'C', 1, 1, 'joint:invoice:verify:list', 'FileCheck', 0, NOW()
FROM sys_menu WHERE menu_name='联营管理' AND menu_type='M' AND deleted=0 LIMIT 1;

-- 付款管理（C 型菜单，放在联营管理下）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款管理', id, 50, 'joint-payment', 'joint/payment/index', 'C', 1, 1, 'joint:payment:manage:list', 'Banknote', 0, NOW()
FROM sys_menu WHERE menu_name='联营管理' AND menu_type='M' AND deleted=0 LIMIT 1;

-- 应付账款（C 型菜单，放在财务管理下）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '应付账款', id, 25, 'payable-bill', 'finance/payable/index', 'C', 1, 1, 'bill:pay:list', 'FileText', 0, NOW()
FROM sys_menu WHERE menu_name='财务管理' AND menu_type='M' AND deleted=0 LIMIT 1;

-- 付款管理下的按钮权限（F 型，icon=NULL）
INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款登记', id, 1, '', '', 'F', 1, 1, 'payment:out:create', NULL, 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款审批', id, 2, '', '', 'F', 1, 1, 'payment:out:approve', NULL, 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '付款销账', id, 3, '', '', 'F', 1, 1, 'payment:writeoff', NULL, 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;

INSERT INTO sys_menu (menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
SELECT '导出', id, 4, '', '', 'F', 1, 1, 'payment:out:export', NULL, 0, NOW()
FROM sys_menu WHERE perms='joint:payment:manage:list' AND deleted=0 LIMIT 1;