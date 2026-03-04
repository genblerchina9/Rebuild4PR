-- =====================================================
-- 37_fix_placement_menu.sql
-- 修复品牌落位菜单（ID 2130 被费用录入覆盖）
-- =====================================================

USE mall_manage_system;

-- 1. 修复 ID=2130：恢复为品牌落位菜单，挂在招商管理(1200)下
UPDATE sys_menu SET
    menu_name = '品牌落位',
    parent_id = 1200,
    order_num = 2,
    path = 'placement',
    component = 'merchant/placement/index',
    menu_type = 'C',
    visible = 1,
    status = 1,
    perms = 'merchant:placement:list',
    icon = 'layout-grid',
    remark = '品牌落位管理菜单',
    update_time = NOW()
WHERE id = 2130;

-- 2. 确保费用录入菜单(ID=2140)存在且正确，挂在缴费管理(50)下
INSERT INTO sys_menu
(id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(2140, '费用录入', 50, 2, 'feeEntry', 'payment/feeEntry/index', 'C', 1, 1,
 'merchant:monthlyFee:list,merchant:monthlyFee:manual,merchant:monthlyFee:batch,merchant:monthlyFee:import',
 'receipt', 'admin', NOW(), '独立费用录入管理页面')
ON DUPLICATE KEY UPDATE
  menu_name = '费用录入',
  parent_id = 50,
  path = 'feeEntry',
  component = 'payment/feeEntry/index',
  visible = 1,
  status = 1,
  update_time = NOW();

-- 3. 确保费用录入的角色授权
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES (1, 2140), (1, 2141), (1, 2142), (1, 2143), (1, 2144);

-- 4. 确保品牌落位的角色授权
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES (1, 2130), (1, 2131), (1, 2132), (1, 2133), (1, 2134), (1, 2135), (1, 2136);

-- 5. 验证结果
SELECT id, menu_name, parent_id, order_num, path, component
FROM sys_menu
WHERE id IN (2130, 2140) OR (parent_id = 1200 AND path = 'placement')
ORDER BY id;
