-- ============================================================
-- 修复第三阶段菜单ID冲突
-- 6050 原本是"总经理报表"，被物业报表 INSERT 覆盖了 menu_name
-- 需要把物业报表父目录改到新 id=6070，子菜单 parent_id 同步更新
-- ============================================================

-- 1. 修复 6050 改回"总经理报表"（保持 component 不变）
UPDATE sys_menu SET menu_name = '总经理报表' WHERE id = 6050;

-- 2. 插入新的"物业报表"父目录（id=6070，避免再冲突）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6070, '物业报表', 60, 5, 'property', NULL, 'M', NULL, 'BarChart3', 1, 1)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), icon = VALUES(icon);

-- 3. 把工单/广告位子菜单的 parent_id 从 6050 改成 6070
UPDATE sys_menu SET parent_id = 6070 WHERE id IN (6051, 6052, 6053, 6060, 6061);

-- 4. sys_role_menu 中，把旧的物业报表父目录关联改成新的 6070
UPDATE sys_role_menu SET menu_id = 6070 WHERE menu_id = 6050;
