USE mall_manage_system;

-- ----------------------------
-- 初始化基础数据
-- ----------------------------

-- 初始化部门数据
INSERT INTO `sys_dept` (`id`, `parent_id`, `dept_name`, `dept_code`, `sort_order`, `leader`, `phone`, `email`, `status`) VALUES
(1, 0, '购物中心运营管理部', 'MALL_MGMT', 1, '张总经理', '13800138000', 'manager@mall.com', 1),
(2, 1, '招商部', 'RECRUITMENT', 1, '李经理', '13800138001', 'recruitment@mall.com', 1),
(3, 1, '营运部', 'OPERATION', 2, '王经理', '13800138002', 'operation@mall.com', 1),
(4, 1, '财务部', 'FINANCE', 3, '赵经理', '13800138003', 'finance@mall.com', 1),
(5, 1, '工程部', 'ENGINEERING', 4, '钱经理', '13800138004', 'engineering@mall.com', 1);

-- 初始化角色数据
INSERT INTO `sys_role` (`id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `status`) VALUES
(1, '超级管理员', 'admin', 1, '1', 1),
(2, '招商经理', 'recruitment_manager', 2, '3', 1),
(3, '营运经理', 'operation_manager', 3, '3', 1),
(4, '财务经理', 'finance_manager', 4, '3', 1),
(5, '普通员工', 'employee', 5, '4', 1);

-- 初始化超级管理员用户
INSERT INTO `sys_user` (`id`, `username`, `password`, `realname`, `email`, `phone`, `sex`, `dept_id`, `status`) VALUES
(1, 'admin', '$2a$10$7JB720yubVSOfvVWbfXCOOxjTOQcQjmrJF1ZM4nAVccp/.rkMlDWy', '系统管理员', 'admin@mall.com', '13800138000', '0', 1, 1);

-- 用户角色关联
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 初始化菜单数据
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`) VALUES
(1, '系统管理', 0, 1, 'system', NULL, 'M', '1', '1', NULL, 'system'),
(2, '用户管理', 1, 1, 'user', 'system/user/index', 'C', '1', '1', 'system:user:list', 'user'),
(3, '角色管理', 1, 2, 'role', 'system/role/index', 'C', '1', '1', 'system:role:list', 'peoples'),
(4, '菜单管理', 1, 3, 'menu', 'system/menu/index', 'C', '1', '1', 'system:menu:list', 'tree-table'),
(5, '部门管理', 1, 4, 'dept', 'system/dept/index', 'C', '1', '1', 'system:dept:list', 'tree'),

(10, '资产管理', 0, 2, 'asset', NULL, 'M', '1', '1', NULL, 'build'),
(11, '资产档案', 10, 1, 'archive', 'asset/archive/index', 'C', '1', '1', 'asset:archive:list', 'list'),
(12, '铺位管理', 10, 2, 'shop', 'asset/shop/index', 'C', '1', '1', 'asset:shop:list', 'component'),
(13, '广告位管理', 10, 3, 'advertising', 'asset/advertising/index', 'C', '1', '1', 'asset:advertising:list', 'video'),

(20, '招商管理', 0, 3, 'merchant', NULL, 'M', '1', '1', NULL, 'example'),
(21, '招商政策', 20, 1, 'policy', 'merchant/policy/index', 'C', '1', '1', 'merchant:policy:list', 'edit'),
(22, '商户管理', 20, 2, 'info', 'merchant/info/index', 'C', '1', '1', 'merchant:info:list', 'people'),
(23, '洽谈管理', 20, 3, 'negotiation', 'merchant/negotiation/index', 'C', '1', '1', 'merchant:negotiation:list', 'guide'),

(30, '合同管理', 0, 4, 'contract', NULL, 'M', '1', '1', NULL, 'documentation'),
(31, '租赁合同', 30, 1, 'rent', 'contract/rent/index', 'C', '1', '1', 'contract:rent:list', 'form'),

(40, '营运管理', 0, 5, 'operation', NULL, 'M', '1', '1', NULL, 'monitor'),
(41, '现场管理', 40, 1, 'site', 'operation/site/index', 'C', '1', '1', 'operation:site:list', 'build'),

(50, '缴费管理', 0, 6, 'payment', NULL, 'M', '1', '1', NULL, 'money'),
(51, '账单管理', 50, 1, 'bill', 'payment/bill/index', 'C', '1', '1', 'payment:bill:list', 'chart'),

(60, '报表查询', 0, 7, 'report', NULL, 'M', '1', '1', NULL, 'chart'),
(61, '总经理驾驶舱', 60, 1, 'dashboard', 'report/dashboard/index', 'C', '1', '1', 'report:dashboard:view', 'dashboard');

-- 初始化数据字典
INSERT INTO `sys_dict` (`id`, `dict_name`, `dict_type`, `status`) VALUES
(1, '用户性别', 'sys_user_sex', 1),
(2, '菜单状态', 'sys_show_hide', 1),
(3, '系统开关', 'sys_normal_disable', 1),
(4, '任务状态', 'sys_job_status', 1),
(5, '商户状态', 'merchant_status', 1),
(6, '资产状态', 'asset_status', 1);

-- 数据字典项
INSERT INTO `sys_dict_item` (`dict_id`, `dict_sort`, `dict_label`, `dict_value`, `css_class`, `list_class`, `is_default`, `status`) VALUES
-- 用户性别
(1, 1, '男', '0', '', 'primary', 'Y', 1),
(1, 2, '女', '1', '', 'danger', 'N', 1),
(1, 3, '未知', '2', '', 'info', 'N', 1),

-- 显示隐藏
(2, 1, '显示', '1', '', 'primary', 'Y', 1),
(2, 2, '隐藏', '0', '', 'danger', 'N', 1),

-- 正常停用
(3, 1, '正常', '1', '', 'primary', 'Y', 1),
(3, 2, '停用', '0', '', 'danger', 'N', 1),

-- 商户状态
(5, 1, '潜在', 'POTENTIAL', '', 'info', 'Y', 1),
(5, 2, '意向', 'INTENTION', '', 'warning', 'N', 1),
(5, 3, '签约', 'SIGNED', '', 'success', 'N', 1),

-- 资产状态
(6, 1, '可租', 'AVAILABLE', '', 'success', 'Y', 1),
(6, 2, '已租', 'RENTED', '', 'info', 'N', 1),
(6, 3, '维护中', 'MAINTENANCE', '', 'warning', 'N', 1),
(6, 4, '预留', 'RESERVED', '', 'danger', 'N', 1);

-- 初始化业态类型
INSERT INTO `base_business_type` (`id`, `type_name`, `type_code`, `parent_id`, `sort_order`) VALUES
(1, '餐饮', 'FOOD', 0, 1),
(2, '零售', 'RETAIL', 0, 2),
(3, '娱乐', 'ENTERTAINMENT', 0, 3),
(4, '服务', 'SERVICE', 0, 4),

(5, '正餐', 'FINE_DINING', 1, 1),
(6, '快餐', 'FAST_FOOD', 1, 2),
(7, '休闲餐饮', 'CASUAL_DINING', 1, 3),

(8, '服装', 'CLOTHING', 2, 1),
(9, '电子产品', 'ELECTRONICS', 2, 2),
(10, '化妆品', 'COSMETICS', 2, 3),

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

-- 设置外键约束
SET FOREIGN_KEY_CHECKS = 1;