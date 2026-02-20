-- =====================================================
-- 27_organization_menu.sql
-- 补充组织管理菜单入口
-- 后端API和前端页面已存在，仅缺菜单记录
-- =====================================================

USE mall_manage_system;

-- 组织管理菜单（放在角色管理之后）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (1007, '组织管理', 1, 3, 'organization', 'system/organization/index', 'C', 1, 1,
        'system:org:list,system:org:query,system:org:add,system:org:edit,system:org:remove', 'Building2', 'system', NOW());

-- 超级管理员自动关联
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (1, 1007);

-- 运营经理、招商经理也需要查看组织
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2, 1007), (3, 1007);
