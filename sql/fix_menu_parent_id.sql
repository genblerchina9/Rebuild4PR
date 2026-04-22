-- =====================================================
-- 修复菜单 parent_id 脚本
-- 数据库: mall_manage_system_test
-- 执行前请备份！
-- =====================================================

-- 系统管理子菜单 (id=1 的直接子菜单)
UPDATE sys_menu SET parent_id = 1 WHERE id IN (2, 3, 4, 5, 6, 7, 8, 1007) AND parent_id = 0;

-- 用户管理按钮 (parent_id = 2)
UPDATE sys_menu SET parent_id = 2 WHERE id IN (10001, 10002, 10003, 10004, 910010) AND parent_id = 0;

-- 角色管理按钮 (parent_id = 3)
UPDATE sys_menu SET parent_id = 3 WHERE id IN (910019, 910020, 910021, 910022) AND parent_id = 0;

-- 菜单管理按钮 (parent_id = 4)
UPDATE sys_menu SET parent_id = 4 WHERE id IN (910023, 910024, 910025) AND parent_id = 0;

-- 部门管理按钮 (parent_id = 5)
UPDATE sys_menu SET parent_id = 5 WHERE id IN (910026, 910027, 910028) AND parent_id = 0;

-- 系统日志按钮 (parent_id = 8)
UPDATE sys_menu SET parent_id = 8 WHERE id IN (910015, 910016, 910017, 910018) AND parent_id = 0;

-- 组织管理按钮 (parent_id = 1007)
UPDATE sys_menu SET parent_id = 1007 WHERE id IN (910029, 910030, 910031, 910032) AND parent_id = 0;

-- 验证：查询应该没有结果（type=C 或 type=M 且 parent_id=0 的菜单）
-- SELECT id, menu_name, menu_type FROM sys_menu WHERE parent_id = 0 AND menu_type IN ('M', 'C') ORDER BY id;
