USE mall_manage_system;

-- ----------------------------
-- 招商管理模块菜单和权限初始化
-- ----------------------------

-- 删除已存在的招商管理相关菜单（如果需要重新初始化）
DELETE FROM sys_role_menu WHERE menu_id BETWEEN 1200 AND 1299;
DELETE FROM sys_menu WHERE id BETWEEN 1200 AND 1299;

-- ----------------------------
-- 1. 一级菜单 - 招商管理
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1200, '招商管理', 0, 3, 'merchant', NULL, 'M', '0', 1, NULL, 'TrendCharts', 'system', NOW());

-- ----------------------------
-- 2. 二级菜单 - 招商管理子菜单
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
-- 品牌管理
(1201, '品牌管理', 1200, 1, 'brand', 'merchant/brand/index', 'C', '0', 1, 'merchant:brand:list,merchant:brand:query,merchant:brand:add,merchant:brand:edit,merchant:brand:remove,merchant:brand:export', 'Star', 'system', NOW()),

-- 商户管理
(1202, '商户管理', 1200, 2, 'info', 'merchant/info/index', 'C', '0', 1, 'merchant:info:list,merchant:info:query,merchant:info:add,merchant:info:edit,merchant:info:remove,merchant:info:export', 'User', 'system', NOW()),

-- 招商政策
(1203, '招商政策', 1200, 3, 'policy', 'merchant/policy/index', 'C', '0', 1, 'merchant:policy:list,merchant:policy:query,merchant:policy:add,merchant:policy:edit,merchant:policy:remove,merchant:policy:export', 'Document', 'system', NOW()),

-- 招商计划
(1204, '招商计划', 1200, 4, 'plan', 'merchant/plan/index', 'C', '0', 1, 'merchant:plan:list,merchant:plan:query,merchant:plan:add,merchant:plan:edit,merchant:plan:remove,merchant:plan:export', 'Calendar', 'system', NOW()),

-- 招商任务
(1205, '招商任务', 1200, 5, 'task', 'merchant/task/index', 'C', '0', 1, 'merchant:task:list,merchant:task:query,merchant:task:add,merchant:task:edit,merchant:task:remove,merchant:task:export', 'List', 'system', NOW()),

-- 商户洽谈
(1206, '商户洽谈', 1200, 6, 'negotiation', 'merchant/negotiation/index', 'C', '0', 1, 'merchant:negotiation:list,merchant:negotiation:query,merchant:negotiation:add,merchant:negotiation:edit,merchant:negotiation:remove,merchant:negotiation:export', 'ChatDotRound', 'system', NOW()),

-- 意向管理
(1207, '意向管理', 1200, 7, 'intention', 'merchant/intention/index', 'C', '0', 1, 'merchant:intention:list,merchant:intention:query,merchant:intention:add,merchant:intention:edit,merchant:intention:remove,merchant:intention:export', 'Notebook', 'system', NOW());

-- ----------------------------
-- 3. 三级菜单 - 品牌管理子菜单（按钮权限）
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
-- 品牌管理按钮权限
(120101, '品牌查询', 1201, 1, '', '', 'F', '0', 1, 'merchant:brand:query', '#', 'system', NOW()),
(120102, '品牌新增', 1201, 2, '', '', 'F', '0', 1, 'merchant:brand:create', '#', 'system', NOW()),
(120103, '品牌修改', 1201, 3, '', '', 'F', '0', 1, 'merchant:brand:update', '#', 'system', NOW()),
(120104, '品牌删除', 1201, 4, '', '', 'F', '0', 1, 'merchant:brand:delete', '#', 'system', NOW()),
(120105, '品牌导出', 1201, 5, '', '', 'F', '0', 1, 'merchant:brand:export', '#', 'system', NOW());

-- ----------------------------
-- 4. 角色权限分配
-- ----------------------------

-- 超级管理员拥有所有权限
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id BETWEEN 1200 AND 1299;

-- 招商经理权限（招商管理所有功能）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 3, id FROM sys_menu WHERE id BETWEEN 1200 AND 1299;

-- 运营经理权限（品牌查询、商户查询）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu WHERE id IN (1200, 1201, 1202) AND menu_type = 'M';
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu WHERE id IN (1201, 1202, 120101);

-- 普通员工权限（仅查询权限）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 5, id FROM sys_menu WHERE id IN (1200, 1201, 1202, 120101);

-- ----------------------------
-- 5. 数据验证（可选）
-- ----------------------------
-- 查询招商管理菜单
-- SELECT * FROM sys_menu WHERE id BETWEEN 1200 AND 1299 ORDER BY id;
-- 查询招商管理角色权限
-- SELECT rm.*, m.menu_name FROM sys_role_menu rm
-- LEFT JOIN sys_menu m ON rm.menu_id = m.id
-- WHERE rm.menu_id BETWEEN 1200 AND 1299
-- ORDER BY rm.role_id, rm.menu_id;
