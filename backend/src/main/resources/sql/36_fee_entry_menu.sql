-- 费用录入菜单（放在缴费管理 parent_id=50 下，与账单管理 2120 同级）
-- 注意: id=2130 已被占用，使用 2140 作为新 ID

-- 主菜单
INSERT INTO sys_menu
(id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(2140, '费用录入', 50, 2, 'feeEntry', 'payment/feeEntry/index', 'C', 1, 1,
 'merchant:monthlyFee:list,merchant:monthlyFee:manual,merchant:monthlyFee:batch,merchant:monthlyFee:import',
 'receipt', 'admin', NOW(), '独立费用录入管理页面')
ON DUPLICATE KEY UPDATE
  menu_name = '费用录入',
  parent_id = 50,
  order_num = 2,
  path = 'feeEntry',
  component = 'payment/feeEntry/index',
  visible = 1,
  status = 1,
  perms = 'merchant:monthlyFee:list,merchant:monthlyFee:manual,merchant:monthlyFee:batch,merchant:monthlyFee:import',
  update_time = NOW();

-- 按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(2141, '费用查询', 2140, 1, '', NULL, 'F', 1, 1, 'merchant:monthlyFee:list', '#', 'admin', NOW()),
(2142, '费用录入', 2140, 2, '', NULL, 'F', 1, 1, 'merchant:monthlyFee:manual', '#', 'admin', NOW()),
(2143, '批量导入', 2140, 3, '', NULL, 'F', 1, 1, 'merchant:monthlyFee:import', '#', 'admin', NOW()),
(2144, '费用删除', 2140, 4, '', NULL, 'F', 1, 1, 'merchant:monthlyFee:delete', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  perms = VALUES(perms),
  visible = 1,
  status = 1,
  update_time = NOW();

-- 角色授权（超级管理员）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES (1, 2140), (1, 2141), (1, 2142), (1, 2143), (1, 2144);
