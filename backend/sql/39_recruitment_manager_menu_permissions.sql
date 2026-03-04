-- =========================================================
-- 给招商经理角色添加 合同管理 + 工作流 菜单权限
-- recruitment_manager (role_id = 2)
-- =========================================================

-- 合同管理目录 (id=30) 及子菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 30);   -- 合同管理（目录）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 31);   -- 租赁合同（页面）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 3101); -- 合同查询（按钮）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 3102); -- 合同新增（按钮）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 3103); -- 合同修改（按钮）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 3105); -- 合同状态（按钮）

-- 工作流目录 (id=2000) 及子菜单（待办 + 已完成 + 我发起的）
-- 注意：不授予流程定义(2004)权限，该功能仅管理员可用
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 2000); -- 工作流程（目录）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 2001); -- 待办任务（页面）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 2002); -- 已完成（页面）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 2003); -- 我发起的（页面）
