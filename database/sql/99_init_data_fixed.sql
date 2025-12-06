USE mall_manage_system;

-- ----------------------------
-- 修复数据字典项插入语句
-- ----------------------------

-- 修复用户性别字典项
INSERT INTO `sys_dict_item` (`dict_id`, `dict_sort`, `dict_label`, `dict_value`, `css_class`, `list_class`, `is_default`, `status`) VALUES
-- 用户性别
(1, 1, '男', '0', '', 'primary', 'Y', 1),
(1, 2, '女', '1', '', 'danger', 'N', 1),
(1, 3, '未知', '2', '', 'info', 'N', 1);

-- 修复显示隐藏字典项
INSERT INTO `sys_dict_item` (`dict_id`, `dict_sort`, `dict_label`, `dict_value`, `css_class`, `list_class`, `is_default`, `status`) VALUES
-- 显示隐藏
(2, 1, '显示', '1', '', 'primary', 'Y', 1),
(2, 2, '隐藏', '0', '', 'danger', 'N', 1);

-- 修复正常停用字典项
INSERT INTO `sys_dict_item` (`dict_id`, `dict_sort`, `dict_label`, `dict_value`, `css_class`, `list_class`, `is_default`, `status`) VALUES
-- 正常停用
(3, 1, '正常', '1', '', 'primary', 'Y', 1),
(3, 2, '停用', '0', '', 'danger', 'N', 1);

-- 修复商户状态字典项
INSERT INTO `sys_dict_item` (`dict_id`, `dict_sort`, `dict_label`, `dict_value`, `css_class`, `list_class`, `is_default`, `status`) VALUES
-- 商户状态
(5, 1, '潜在', 'POTENTIAL', '', 'info', 'Y', 1),
(5, 2, '意向', 'INTENTION', '', 'warning', 'N', 1),
(5, 3, '签约', 'SIGNED', '', 'success', 'N', 1);

-- 修复资产状态字典项
INSERT INTO `sys_dict_item` (`dict_id`, `dict_sort`, `dict_label`, `dict_value`, `css_class`, `list_class`, `is_default`, `status`) VALUES
-- 资产状态
(6, 1, '可租', 'AVAILABLE', '', 'success', 'Y', 1),
(6, 2, '已租', 'RENTED', '', 'info', 'N', 1),
(6, 3, '维护中', 'MAINTENANCE', '', 'warning', 'N', 1),
(6, 4, '预留', 'RESERVED', '', 'danger', 'N', 1);

-- ----------------------------
-- 其他基础数据保持不变
-- ----------------------------

-- 初始化收费项目
INSERT INTO `base_charge_item` (`id`, `item_name`, `item_code`, `item_type`, `calculation_method`, `unit_price`, `unit`) VALUES
(1, '租金', 'RENT', 'RENT', 'FIXED', 0.00, '元/月'),
(2, '物业费', 'MANAGEMENT_FEE', 'FEE', 'AREA', 15.00, '元/平米/月'),
(3, '水电费', 'UTILITY_FEE', 'WATER', 'ACTUAL', 0.00, '元'),
(4, '广告位使用费', 'ADVERTISING_FEE', 'ADVERTISING', 'FIXED', 0.00, '元/月'),
(5, '临时场地使用费', 'TEMP_SPACE_FEE', 'OTHER', 'FIXED', 0.00, '元/天');

-- 初始化账单周期
INSERT INTO `base_bill_cycle` (`id`, `cycle_name`, `cycle_type`, `bill_day`, `due_days`) VALUES
(1, '月度账单', 'MONTHLY', 1, 30),
(2, '季度账单', 'QUARTERLY', 1, 90),
(3, '年度账单', 'YEARLY', 1, 365);

-- 初始化建筑物
INSERT INTO `asset_building` (`id`, `building_name`, `building_code`, `building_type`, `total_area`, `floor_count`) VALUES
(1, '万达广场A座', 'WANDA_A', 'MALL', 50000.00, 6),
(2, '万达广场B座', 'WANDA_B', 'MALL', 30000.00, 4);

-- 初始化楼层
INSERT INTO `asset_floor` (`id`, `building_id`, `floor_name`, `floor_code`, `floor_number`, `total_area`, `rentable_area`) VALUES
(1, 1, '一层', 'F1', 1, 8000.00, 6000.00),
(2, 1, '二层', 'F2', 2, 8000.00, 6000.00),
(3, 1, '三层', 'F3', 3, 8000.00, 6000.00),
(4, 1, '四层', 'F4', 4, 8000.00, 6000.00),
(5, 1, '五层', 'F5', 5, 8000.00, 6000.00),
(6, 1, '六层', 'F6', 6, 10000.00, 8000.00);

-- 初始化业态类型
INSERT INTO `base_business_type` (`id`, `type_name`, `type_code`, `parent_id`, `sort_order`) VALUES
(1, '餐饮', 'FOOD', 0, 1),
(2, '零售', 'RETAIL', 0, 2),
(3, '娱乐', 'ENTERTAINMENT', 0, 3),
(4, '服务', 'SERVICE', 0, 4),
-- 餐饮子类
(5, '正餐', 'FINE_DINING', 1, 1),
(6, '快餐', 'FAST_FOOD', 1, 2),
(7, '休闲餐饮', 'CASUAL_DINING', 1, 3),
-- 零售子类
(8, '服装', 'CLOTHING', 2, 1),
(9, '电子产品', 'ELECTRONICS', 2, 2),
(10, '化妆品', 'COSMETICS', 2, 3),
-- 娱乐子类
(11, '影院', 'CINEMA', 3, 1),
(12, 'KTV', 'KTV', 3, 2),
(13, '游戏厅', 'GAME_ARCADE', 3, 3);

-- 初始化资产类型
INSERT INTO `base_asset_type` (`id`, `type_name`, `type_code`, `parent_id`, `area_required`, `rent_required`) VALUES
(1, '铺位', 'SHOP', 0, 1, 1),
(2, '广告位', 'ADVERTISING', 0, 0, 1),
(3, '共享空间', 'SHARED_SPACE', 0, 1, 1),
(4, '车位', 'PARKING', 0, 0, 1),
(5, '仓库', 'WAREHOUSE', 0, 1, 1);

-- 初始化部门
INSERT INTO `sys_dept` (`id`, `parent_id`, `dept_name`, `dept_code`, `sort_order`, `leader`, `phone`, `email`, `status`) VALUES
(1, 0, '购物中心运营管理部', 'MALL_MGMT', 1, '张总经理', '13800138000', 'manager@mall.com', 1),
(2, 1, '招商部', 'RECRUITMENT', 2, '李经理', '13800138001', 'recruitment@mall.com', 1),
(3, 1, '营运部', 'OPERATION', 3, '王经理', '13800138002', 'operation@mall.com', 1),
(4, 1, '财务部', 'FINANCE', 4, '赵经理', '13800138003', 'finance@mall.com', 1),
(5, 1, '工程部', 'ENGINEERING', 5, '钱经理', '13800138004', 'engineering@mall.com', 1);

-- 初始化角色
INSERT INTO `sys_role` (`id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `status`) VALUES
(1, '超级管理员', 'admin', 1, '1', 1, 1),
(2, '招商经理', 'recruitment_manager', 2, '3', '1', 1, 1),
(3, '营运经理', 'operation_manager', 3, '4', '1', 1, 1),
(4, '财务经理', 'finance_manager', 4, '5', '1', 1, 1),
(5, '普通员工', 'employee', 5, '6', '1', 1, 1);

-- 初始化菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES
(1, '系统管理', 0, 1, 'system', NULL, 'M', '0', 1, 'system:user:list,system:role:list,system:menu:list,system:dept:list,system:dict:list', 'system:config:list', 'system:log:list',system:logininfor:list', 'system:monitor:online', 'system:monitor:job', 'system:monitor:loginlog', 'system:tool:gen', 'system:tool:build', 'system:swagger', 'system:cache:list,server:restart', 'system:datasource', '1', 'admin', '2025-10-25 10:30:00', 'Setting', 'Monitor', 'System', 'System', 'User', 'Peoples', 'Tree-table', 'Lock', 'Safe', 'Documentation', 'Key', 'Warning', 'Tool', 'Build', 'Shield', 'Server', 'Database', 'Password'),
(2, '用户管理', 1, 1, 'user', 'system/user/index', 'C', '1', 1, 'system:user:list,system:user:query,system:user:add,system:user:edit,system:user:remove,system:user:export,system:user:import,system:user:resetPwd,system:user:import', 'User', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Lock', 'Unlock', 'Check', 'Check', 'Unlock', 'User', 'Setting', 'Validation'),
(3, '角色管理', 1, 2, 'role', 'system/role/index', 'C', '1', 1, 'system:role:list,system:role:query,system:role:add,system:role:edit,system:role:remove,system:role:dataScope,system:role:export,system:role:import', 'Peoples', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(4, '菜单管理', 1, 3, 'menu', 'system/menu/index', 'C', '1', 1, 'system:menu:list,system:menu:query,system:menu:add,system:menu:edit,system:menu:remove', 'Menu', 'Tree-table', 'Single', 'Edit', 'Delete', 'Add', 'Setting', 'Validation'),
(5, '部门管理', 1, 4, 'dept', 'system/dept/index', 'C', '1', 1, 'system:dept:list,system:dept:query,system:dept:add,system:dept:edit,system:dept:remove', 'Tree-table', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(10, '资产管理', 0, 2, 'asset', NULL, 'M', '0', 1, 'asset:shop:list,asset:shop:query,asset:shop:add,asset:shop:edit,asset:shop:remove,asset:advertising:list,asset:advertising:query,asset:advertising:add,asset:advertising:edit,asset:advertising:remove,asset:shared-space:list,asset:shared-space:query,asset:shared-space:add,asset:shared-space:edit,asset:shared-space:remove,asset:parking:list,asset:parking:query,asset:parking:add,asset:parking:edit,asset:parking:remove,asset:warehouse:list,asset:warehouse:query,asset:warehouse:add,asset:warehouse:edit,asset:warehouse:remove', 'Shop', 'List', 'Add', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(20, '招商管理', 0, 3, 'merchant', NULL, 'M', '0', 1, 'merchant:brand:list,merchant:brand:query,merchant:brand:add,merchant:brand:edit,merchant:brand:remove,merchant:info:list,merchant:info:query,merchant:info:add,merchant:info:edit,merchant:info:remove,merchant:policy:list,merchant:policy:query,merchant:policy:add,merchant:policy:edit,merchant:policy:remove,merchant:plan:list,merchant:plan:query,merchant:plan:add,merchant:plan:edit,merchant:plan:remove,merchant:task:list,merchant:task:query,merchant:task:add,merchant:task:edit,merchant:task:remove,merchant:negotiation:list,merchant:negotiation:query,merchant:negotiation:add,merchant:negotiation:edit,merchant:negotiation:remove,merchant:intention:list,merchant:intention:query,merchant:intention:add,merchant:intention:edit,merchant:intention:remove', 'Star', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(30, '合同管理', 0, 4, 'contract', NULL, 'M', '0', 1, 'contract:rent:list,contract:rent:query,contract:rent:add,contract:rent:edit,contract:rent:remove,contract:advertising:list,contract:advertising:query,contract:advertising:add,contract:advertising:edit,contract:advertising:remove,contract:shared-space:list,contract:shared-space:query,contract:shared-space:add,contract:shared-space:edit,contract:shared-space:remove,contract:parking:list,contract:parking:query,contract:parking:add,contract:parking:edit,contract:parking:remove,contract:warehouse:list,contract:warehouse:query,contract:warehouse:add,contract:warehouse:edit,contract:warehouse:remove,contract:supplier:list,contract:bill:list,contract:bill:query,contract:bill:add,contract:bill:edit,contract:bill:remove', 'Files', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(40, '营运管理', 0, 5, 'operation', NULL, 'M', '0', 1, 'operation:merchant-entry:list,operation:merchant-entry:query,operation:merchant-entry:add,operation:merchant-entry:edit,operation:merchant-entry:remove,operation:merchant-decoration:list,operation:merchant-decoration:query,operation:merchant-decoration:add,operation:merchant-decoration:edit,operation:merchant-decoration:remove,operation:merchant-opening:list,operation:merchant-opening:query,operation:merchant-opening:add,operation:merchant-opening:edit,operation:merchant-opening:remove,operation:merchant-exit:list,operation:merchant-exit:query,operation:merchant-exit:add,operation:merchant-exit:edit,operation:merchant-exit:remove,operation:repair:list,operation:repair:query,operation:repair:add,operation:repair:edit,operation:repair:remove,operation:performance:list,operation:performance:query,operation:performance:add,operation:performance:edit,operation:performance:remove', 'Management', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(50, '缴费管理', 0, 6, 'payment', NULL, 'M', '0', 1, 'payment:bill:list,payment:bill:query,payment:bill:add,payment:bill:edit,payment:bill:remove,payment:receipt:list,payment:receipt:query,payment:deposit:list,payment:deposit:query,payment:deposit:add,payment:deposit:edit,payment:deposit:remove,payment:invoice:list,payment:invoice:query,payment:invoice:add,payment:invoice:edit,payment:invoice:remove', 'Money', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(60, '能源计量', 0, 7, 'energy', NULL, 'M', '0', 1, 'energy:device-type:list,energy:device-type:query,energy:device-type:add,energy:device-type:edit,energy:device-type:remove,energy:device:list,energy:device:query,energy:device:add,energy:device:edit,energy:device:remove,energy:device-reading:list,energy:device-reading:query,energy:device-reading:add,energy:device-reading:edit,energy:device-reading:remove,energy:facility-device-type:list,energy:facility-device-type:query,energy:facility-device-type:add,energy:facility-device-type:edit,energy:facility-device-type:remove,energy:facility-device:list,energy:facility-device:query,energy:facility-device:add,energy:facility-device:edit,energy:facility-device:remove,energy:facility-info:list,energy:facility-info:query,energy:facility-info:add,energy:facility-info:edit,energy:facility-info:remove,energy:asset-facility:relation:list,energy:asset-facility:relation:query,energy:asset-facility:add,energy:asset-facility:edit,energy:asset-facility:remove', 'Lightning', 'Single', 'Edit', 'Delete', 'Download', 'Upload', 'Key', 'Refresh', 'Plus', 'Remove', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(70, '报表查询', 0, 8, 'report', NULL, 'M', '0', 1, 'report:dashboard:view,report:operation:daily,report:operation:weekly,report:operation:monthly,report:contract:monthly,report:contract:yearly,report:payment:monthly,report:payment:yearly,report:finance:collection,report:finance:income,report:merchant:income,report:asset:rent,report:asset:occupancy,report:advertising:revenue,report:merchant:recruitment,report:merchant:negotiation,report:lease:trend,report:visualization', 'DataBoard', 'Calendar', 'BarChart', 'PieChart', 'LineChart', 'TrendChartUp', 'TrendChartDown', 'Refresh', 'Check', 'Check', 'Unlock', 'Validation', 'Setting', 'Validation'),
(100, '系统监控', 1, 9, 'monitor', NULL, 'M', '0', 1, 'druid', 1, '1', 1, 1, 1, 'Online', 'Online', 'Job', 'Cron', 'Server', 'Monitor', 'Operation', 'Log', 'User', 'Document', 'Key', 'Shield', 'Tool', 'Build', 'Server', 'Database', 'Password');

-- 用户角色关联
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 角色菜单关联
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5);

-- 超级管理员
INSERT INTO `sys_user` (`id`, `username`, `password`, `realname`, `email`, `phone`, `sex`, `dept_id`, `status`) VALUES
(1, 'admin', '$2a$10$7JB720yubVSOfvWbfqn', '系统管理员', 'admin@mall.com', '13800138000', '0', 1, 'admin', 1);

-- SET FOREIGN_KEY_CHECKS = 1;