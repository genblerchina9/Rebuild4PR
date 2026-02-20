-- =====================================================
-- 23_merchant_menu_extend.sql
-- 招商管理全流程 - 菜单扩展
-- 为已有页面注册菜单 + 新增页面菜单
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 招商管理(1200)下新增子菜单
-- ----------------------------

-- 招商工作台（已有页面，新增菜单，放首位）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1210, '招商工作台', 1200, 0, 'workbench', 'merchant/workbench/index', 'C', 1, 1,
        'merchant:workbench:view,merchant:workbench:enter,merchant:workbench:exit', 'LayoutDashboard', 'system', NOW());

-- 业态规划（新增页面+菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1211, '业态规划', 1200, 1, 'business-plan', 'merchant/businessPlan/index', 'C', 1, 1,
        'merchant:businessPlan:list,merchant:businessPlan:query,merchant:businessPlan:add,merchant:businessPlan:edit,merchant:businessPlan:remove', 'PieChart', 'system', NOW());

-- 模拟落位（新增页面+菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1212, '模拟落位', 1200, 3, 'placement', 'merchant/placement/index', 'C', 1, 1,
        'merchant:placement:list,merchant:placement:query,merchant:placement:add,merchant:placement:edit,merchant:placement:remove', 'MapPin', 'system', NOW());

-- 招商洽谈（已有页面，新增菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1213, '招商洽谈', 1200, 4, 'negotiation', 'merchant/negotiation/index', 'C', 1, 1,
        'merchant:negotiation:list,merchant:negotiation:query,merchant:negotiation:add,merchant:negotiation:edit,merchant:negotiation:remove', 'MessageSquare', 'system', NOW());

-- 招商意向（已有页面，新增菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1214, '招商意向', 1200, 5, 'intention', 'merchant/intention/index', 'C', 1, 1,
        'merchant:intention:list,merchant:intention:query,merchant:intention:add,merchant:intention:edit,merchant:intention:remove', 'Target', 'system', NOW());

-- 招商计划（已有页面，新增菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1215, '招商计划', 1200, 8, 'plan', 'merchant/plan/index', 'C', 1, 1,
        'merchant:plan:list,merchant:plan:query,merchant:plan:add,merchant:plan:edit,merchant:plan:remove', 'CalendarDays', 'system', NOW());

-- 招商任务（已有页面，新增菜单）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1216, '招商任务', 1200, 9, 'task', 'merchant/task/index', 'C', 1, 1,
        'merchant:task:list,merchant:task:query,merchant:task:add,merchant:task:edit,merchant:task:remove', 'ListTodo', 'system', NOW());

-- 调整已有菜单排序以符合业务流程
UPDATE sys_menu SET order_num = 2 WHERE id = 1201; -- 品牌管理
UPDATE sys_menu SET order_num = 6 WHERE id = 1203; -- 招商政策
UPDATE sys_menu SET order_num = 7 WHERE id = 1202; -- 商户管理

-- ----------------------------
-- 2. 营运管理(id=40, path=operation)下新增装修管理菜单
-- ----------------------------

INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1410, '装修管理', 40, 0, 'renovation', 'operation/renovation/index', 'C', 1, 1,
        'operation:renovation:list,operation:renovation:query,operation:renovation:add,operation:renovation:edit,operation:renovation:remove,operation:renovation:permit,operation:renovation:accept', 'Hammer', 'system', NOW());

-- 如果已存在但parent_id错误，修正为正确的父菜单
UPDATE sys_menu SET parent_id = 40 WHERE id = 1410 AND parent_id != 40;

-- 调整现场管理排序
UPDATE sys_menu SET order_num = 1 WHERE id = 41;

-- ----------------------------
-- 3. 角色-菜单关联（新增菜单授权给各角色）
-- ----------------------------

-- 超级管理员(role_id=1) - 自动拥有全部权限（通过 SELECT 插入）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id IN (1210, 1211, 1212, 1213, 1214, 1215, 1216, 1410);

-- 运营经理(role_id=2) - 工作台查看 + 装修管理
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2, 1210), (2, 1211), (2, 1213), (2, 1214), (2, 1410);

-- 招商经理(role_id=3) - 招商管理全部权限 + 装修管理查看
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(3, 1210), (3, 1211), (3, 1212), (3, 1213), (3, 1214), (3, 1215), (3, 1216), (3, 1410);

-- 财务经理(role_id=4) - 工作台查看
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(4, 1210);

-- 普通员工(role_id=5) - 工作台查看
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(5, 1210);
