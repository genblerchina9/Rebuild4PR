-- ===========================================
-- 菜单问题修复SQL
-- ===========================================

-- 1. 修复意向金相关按钮的父级菜单（挂到意向管理 id=1214 下面）
UPDATE sys_menu SET parent_id = 1214 WHERE id = 122006;
UPDATE sys_menu SET parent_id = 1214 WHERE id = 122007;
UPDATE sys_menu SET parent_id = 1214 WHERE id = 122008;
UPDATE sys_menu SET parent_id = 1214 WHERE id = 122009;

-- 2. 为管理员角色(role_id=1)分配菜单权限
-- 费用项目管理(2070)
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 2070);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 2071);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 2072);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 2073);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 2074);

-- 正式落位(122001)
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122001);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122002);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122003);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122004);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122005);

-- 意向金相关按钮(122006-122009)
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122006);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122007);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122008);
INSERT INTO sys_role_menu (role_id, menu_id) VALUES (1, 122009);
