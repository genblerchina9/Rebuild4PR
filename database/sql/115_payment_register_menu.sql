-- ============================================================
-- 收款登记菜单
-- 执行时间: 2026-03-23
-- 功能: 在"缴费管理"下新增"收款登记"菜单，并分配角色权限
-- ============================================================

-- 1. 插入收款登记菜单（parent_id=1500 即"缴费管理"，ID用2200避免冲突）
-- visible=1 表示显示，status=1 表示正常
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `remark`)
VALUES (2200, '收款登记', 1500, 2, 'register', 'payment/register/index', 'C', 1, 1,
  'merchant:paymentPlan:pay,merchant:paymentPlan:list', 'CreditCard', 'admin', NOW(), '独立收款登记页面，支持批量收款和预收款冲抵')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 2. 为管理员角色(role_id=1)分配菜单（管理员通常已自动获取所有菜单）
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1, 2200);

-- 3. 为财务经理角色(role_id=4)分配菜单
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4, 2200);

-- 4. 为运营经理角色(role_id=2)分配菜单（查看权限）
INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2, 2200);
