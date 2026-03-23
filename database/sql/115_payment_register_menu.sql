-- ============================================================
-- 收款登记菜单（修正版）
-- 执行时间: 2026-03-23
-- 功能: 在"缴费管理"(id=50)下新增"收款登记"菜单
-- ============================================================

-- 0. 删除之前插入错误位置的菜单（parent_id=1500是打印模板，不是缴费管理）
DELETE FROM `sys_role_menu` WHERE `menu_id` = 2200;
DELETE FROM `sys_menu` WHERE `id` = 2200;

-- 1. 插入收款登记菜单到正确的父菜单(id=50 缴费管理)
-- visible=1 表示显示，status=1 表示正常
-- order_num=3 排在账单管理(1)和费用录入(2)之后
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
VALUES (2200, '收款登记', 50, 3, 'register', 'payment/register/index', 'C', 1, 1,
  'merchant:paymentPlan:pay,merchant:paymentPlan:list', 'CreditCard', 'admin', NOW(), '独立收款登记页面，支持批量收款和预收款冲抵')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id);

-- 2. 分配角色权限
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1, 2200);
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4, 2200);
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2, 2200);
