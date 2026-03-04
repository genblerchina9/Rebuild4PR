-- =============================================
-- 59: 移动端工作台板块权限
-- 控制小程序用户可以看到哪些工作台页签
-- =============================================

-- 四个工作台板块权限，挂在「移动端访问权限」(id=900001)下
-- menu_type: F=按钮权限, 不可见(visible=0), 纯权限控制用
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (900010, '物业工作台', 900001, 1, '', NULL, 'F', 0, 1, 'mobile:workbench:property', '#', 'system', '控制小程序物业工作台页签可见性');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (900011, '营运工作台', 900001, 2, '', NULL, 'F', 0, 1, 'mobile:workbench:operation', '#', 'system', '控制小程序营运工作台页签可见性');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (900012, '财务工作台', 900001, 3, '', NULL, 'F', 0, 1, 'mobile:workbench:finance', '#', 'system', '控制小程序财务工作台页签可见性');

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (900013, '招商工作台', 900001, 4, '', NULL, 'F', 0, 1, 'mobile:workbench:leasing', '#', 'system', '控制小程序招商工作台页签可见性');

-- 给 admin 角色自动分配所有工作台权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900010);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900011);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900012);
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900013);
