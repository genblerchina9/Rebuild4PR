-- =============================================
-- 58: 移动端（小程序）访问权限
-- =============================================

-- 新增「移动端访问」权限按钮，挂在系统管理(id=1)下
-- menu_type: F=按钮权限, 不可见(visible=0), 纯权限控制用
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (900001, '移动端访问权限', 1, 99, '', NULL, 'F', 0, 1, 'mobile:access', '#', 'system', '控制用户是否可以登录微信小程序移动端');

-- 给 admin 角色自动分配该权限（假设 admin 角色 id=1）
-- 如果 sys_role_menu 表已有 role_id=1 的记录模式，按同样方式插入
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 900001);
