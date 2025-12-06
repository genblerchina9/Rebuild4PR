USE mall_manage_system;

-- ----------------------------
-- 修复并完整初始化系统角色和权限数据
-- ----------------------------

-- 首先清理现有的角色和菜单数据（保留基础数据）
DELETE FROM sys_role_menu;
DELETE FROM sys_user_role;
DELETE FROM sys_menu WHERE id > 100;
DELETE FROM sys_role WHERE id > 100;

-- ----------------------------
-- 1. 初始化系统角色数据
-- ----------------------------
INSERT INTO sys_role (id, role_name, role_key, role_sort, data_scope, status, create_by, create_time, remark) VALUES
-- 系统基础角色
(1, '超级管理员', 'admin', 1, '1', 1, 'system', NOW(), '拥有系统所有权限的超级管理员'),
(2, '运营经理', 'operation_manager', 2, '1', 1, 'system', NOW(), '负责购物中心日常运营管理'),
(3, '招商经理', 'recruitment_manager', 3, '1', 1, 'system', NOW(), '负责商户招商和品牌管理'),
(4, '财务经理', 'finance_manager', 4, '1', 1, 'system', NOW(), '负责财务和缴费管理'),
(5, '普通员工', 'employee', 5, '3', 1, 'system', NOW(), '普通员工，基础操作权限');

-- ----------------------------
-- 2. 初始化菜单权限数据
-- ----------------------------
-- 一级菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
-- 系统管理
(1000, '系统管理', 0, 1, 'system', NULL, 'M', '0', 1, NULL, 'Setting', 'system', NOW()),

-- 资产管理
(1100, '资产管理', 0, 2, 'asset', NULL, 'M', '0', 1, NULL, 'House', 'system', NOW()),

-- 招商管理
(1200, '招商管理', 0, 3, 'merchant', NULL, 'M', '0', 1, NULL, 'TrendCharts', 'system', NOW()),

-- 合同管理
(1300, '合同管理', 0, 4, 'contract', NULL, 'M', '0', 1, NULL, 'Document', 'system', NOW()),

-- 营运管理
(1400, '营运管理', 0, 5, 'operation', NULL, 'M', '0', 1, NULL, 'Monitor', 'system', NOW()),

-- 缴费管理
(1500, '缴费管理', 0, 6, 'payment', NULL, 'M', '0', 1, NULL, 'Money', 'system', NOW()),

-- 能源计量
(1600, '能源计量', 0, 7, 'energy', NULL, 'M', '0', 1, NULL, 'Lightning', 'system', NOW()),

-- 报表查询
(1700, '报表查询', 0, 8, 'report', NULL, 'M', '0', 1, NULL, 'DataAnalysis', 'system', NOW());

-- 二级菜单 - 系统管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1001, '用户管理', 1000, 1, 'user', 'system/user/index', 'C', '0', 1, 'system:user:list,system:user:query,system:user:add,system:user:edit,system:user:remove,system:user:export,system:user:import,system:user:resetPwd', 'User', 'system', NOW()),
(1002, '角色管理', 1000, 2, 'role', 'system/role/index', 'C', '0', 1, 'system:role:list,system:role:query,system:role:add,system:role:edit,system:role:remove,system:role:export,system:role:dataScope', 'Lock', 'system', NOW()),
(1003, '菜单管理', 1000, 3, 'menu', 'system/menu/index', 'C', '0', 1, 'system:menu:list,system:menu:query,system:menu:add,system:menu:edit,system:menu:remove', 'Menu', 'system', NOW()),
(1004, '部门管理', 1000, 4, 'dept', 'system/dept/index', 'C', '0', 1, 'system:dept:list,system:dept:query,system:dept:add,system:dept:edit,system:dept:remove', 'OfficeBuilding', 'system', NOW()),
(1005, '操作日志', 1000, 5, 'logs', 'system/logs/index', 'C', '0', 1, 'system:log:list,system:log:query,system:log:export', 'Document', 'system', NOW());

-- 二级菜单 - 资产管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1101, '铺位管理', 1100, 1, 'shop', 'asset/shop/index', 'C', '0', 1, 'asset:shop:list,asset:shop:query,asset:shop:add,asset:shop:edit,asset:shop:remove,asset:shop:export', 'Shop', 'system', NOW()),
(1102, '广告位管理', 1100, 2, 'advertising', 'asset/advertising/index', 'C', '0', 1, 'asset:advertising:list,asset:advertising:query,asset:advertising:add,asset:advertising:edit,asset:advertising:remove,asset:advertising:export', 'VideoCamera', 'system', NOW()),
(1103, '共享空间', 1100, 3, 'shared-space', 'asset/shared-space/index', 'C', '0', 1, 'asset:shared-space:list,asset:shared-space:query,asset:shared-space:add,asset:shared-space:edit,asset:shared-space:remove,asset:shared-space:export', 'Place', 'system', NOW());

-- 二级菜单 - 招商管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1201, '品牌管理', 1200, 1, 'brand', 'merchant/brand/index', 'C', '0', 1, 'merchant:brand:list,merchant:brand:query,merchant:brand:add,merchant:brand:edit,merchant:brand:remove,merchant:brand:export', 'Star', 'system', NOW()),
(1202, '商户管理', 1200, 2, 'info', 'merchant/info/index', 'C', '0', 1, 'merchant:info:list,merchant:info:query,merchant:info:add,merchant:info:edit,merchant:info:remove,merchant:info:export', 'User', 'system', NOW()),
(1203, '招商政策', 1200, 3, 'policy', 'merchant/policy/index', 'C', '0', 1, 'merchant:policy:list,merchant:policy:query,merchant:policy:add,merchant:policy:edit,merchant:policy:remove,merchant:policy:export', 'Document', 'system', NOW());

-- 二级菜单 - 合同管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1301, '租赁合同', 1300, 1, 'rent', 'contract/rent/index', 'C', '0', 1, 'contract:rent:list,contract:rent:query,contract:rent:add,contract:rent:edit,contract:rent:remove,contract:rent:export,contract:rent:approval', 'Files', 'system', NOW());

-- 二级菜单 - 营运管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1401, '现场管理', 1400, 1, 'site', 'operation/site/index', 'C', '0', 1, 'operation:site:list,operation:site:query,operation:site:add,operation:site:edit,operation:site:remove,operation:site:export', 'Management', 'system', NOW());

-- 二级菜单 - 缴费管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1501, '账单管理', 1500, 1, 'bill', 'payment/bill/index', 'C', '0', 1, 'payment:bill:list,payment:bill:query,payment:bill:add,payment:bill:edit,payment:bill:remove,payment:bill:export,payment:bill:confirm', 'Ticket', 'system', NOW());

-- 二级菜单 - 能源计量子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1601, '设备管理', 1600, 1, 'device', 'energy/device/index', 'C', '0', 1, 'energy:device:list,energy:device:query,energy:device:add,energy:device:edit,energy:device:remove,energy:device:export', 'Cpu', 'system', NOW());

-- 二级菜单 - 报表查询子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1701, '总经理驾驶舱', 1700, 1, 'dashboard', 'report/dashboard/index', 'C', '0', 1, 'report:dashboard:view,report:dashboard:export', 'DataBoard', 'system', NOW());

-- ----------------------------
-- 3. 建立角色权限关联关系
-- ----------------------------

-- 超级管理员权限（全部权限）
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, id FROM sys_menu;

-- 运营经理权限（系统管理、营运管理、报表查询、部分资产管理）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 系统管理部分权限
(2, 1000), (2, 1001), (2, 1002), (2, 1005),
-- 资产管理查看权限
(2, 1100), (2, 1101), (2, 1102), (2, 1103),
-- 招商管理查看权限
(2, 1200), (2, 1201), (2, 1202),
-- 合同管理查看权限
(2, 1300), (2, 1301),
-- 营运管理全部权限
(2, 1400), (2, 1401),
-- 缴费管理查看权限
(2, 1500), (2, 1501),
-- 能源计量查看权限
(2, 1600), (2, 1601),
-- 报表查询权限
(2, 1700), (2, 1701);

-- 招商经理权限（招商管理、相关资产和合同管理）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 系统管理基础权限
(3, 1005),
-- 资产管理相关权限
(3, 1100), (3, 1101), (3, 1102), (3, 1103),
-- 招商管理全部权限
(3, 1200), (3, 1201), (3, 1202), (3, 1203),
-- 合同管理相关权限
(3, 1300), (3, 1301),
-- 营运管理查看权限
(3, 1400), (3, 1401),
-- 报表查询权限
(3, 1700), (3, 1701);

-- 财务经理权限（缴费管理、合同管理、报表查询）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 系统管理基础权限
(4, 1005),
-- 资产管理查看权限
(4, 1100), (4, 1101), (4, 1102), (4, 1103),
-- 招商管理查看权限
(4, 1200), (4, 1201), (4, 1202),
-- 合同管理全部权限
(4, 1300), (4, 1301),
-- 缴费管理全部权限
(4, 1500), (4, 1501),
-- 报表查询权限
(4, 1700), (4, 1701);

-- 普通员工权限（基础查看和操作权限）
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 系统管理基础权限
(5, 1005),
-- 资产管理查看权限
(5, 1100), (5, 1101),
-- 招商管理查看权限
(5, 1200), (5, 1201),
-- 营运管理基础权限
(5, 1400), (5, 1401);

-- ----------------------------
-- 4. 完善用户角色分配
-- ----------------------------

-- 确保admin用户拥有超级管理员角色
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- 创建一些示例用户并分配角色
INSERT IGNORE INTO sys_user (id, username, password, realname, email, phone, sex, dept_id, status, create_by, create_time) VALUES
(2, 'operation_manager', '$2a$10$7JB720yubVSOfvWbfqn', '运营经理', 'operation@mall.com', '13800138001', '0', 3, 1, 'admin', NOW()),
(3, 'recruitment_manager', '$2a$10$7JB720yubVSOfvWbfqn', '招商经理', 'recruitment@mall.com', '13800138002', '0', 2, 1, 'admin', NOW()),
(4, 'finance_manager', '$2a$10$7JB720yubVSOfvWbfqn', '财务经理', 'finance@mall.com', '13800138003', '0', 4, 1, 'admin', NOW()),
(5, 'employee1', '$2a$10$7JB720yubVSOfvWbfqn', '普通员工1', 'employee1@mall.com', '13800138004', '0', 3, 1, 'admin', NOW());

-- 为示例用户分配角色
INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES
(2, 2),  -- 运营经理
(3, 3),  -- 招商经理
(4, 4),  -- 财务经理
(5, 5);  -- 普通员工

-- ----------------------------
-- 5. 创建数据字典
-- ----------------------------

-- 用户性别字典
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(1, '用户性别', 'sys_user_sex', 1, 'admin', NOW()),
(2, '显示隐藏', 'sys_show_hide', 1, 'admin', NOW()),
(3, '正常停用', 'sys_normal_disable', 1, 'admin', NOW());

-- 用户性别字典项
INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(1, 1, '男', '0', '', 'primary', 1, 1, 'admin', NOW()),
(1, 2, '女', '1', '', 'danger', 0, 1, 'admin', NOW()),
(1, 3, '未知', '2', '', 'info', 0, 1, 'admin', NOW());

-- 显示隐藏字典项
INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(2, 1, '显示', '0', '', 'primary', 1, 1, 'admin', NOW()),
(2, 2, '隐藏', '1', '', 'danger', 0, 1, 'admin', NOW());

-- 正常停用字典项
INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(3, 1, '正常', '0', '', 'primary', 1, 1, 'admin', NOW()),
(3, 2, '停用', '1', '', 'danger', 0, 1, 'admin', NOW());

COMMIT;

-- 验证数据
SELECT '=== 角色数据 ===' as info;
SELECT id, role_name, role_key, role_sort, data_scope, status FROM sys_role ORDER BY role_sort;

SELECT '=== 菜单数据 ===' as info;
SELECT id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon FROM sys_menu ORDER BY parent_id, order_num;

SELECT '=== 用户角色关联 ===' as info;
SELECT ur.user_id, u.username, u.realname, ur.role_id, r.role_name, r.role_key
FROM sys_user_role ur
JOIN sys_user u ON ur.user_id = u.id
JOIN sys_role r ON ur.role_id = r.id
ORDER BY ur.user_id;

SELECT '=== 角色菜单关联统计 ===' as info;
SELECT role_id, role_name, COUNT(menu_id) as menu_count
FROM sys_role rm
JOIN sys_role_menu rmm ON rm.id = rmm.role_id
GROUP BY role_id, role_name
ORDER BY role_id;