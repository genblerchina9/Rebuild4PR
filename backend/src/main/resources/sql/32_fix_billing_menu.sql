-- =============================================
-- 修复账单管理菜单位置
-- 问题：parent_id 错误设置为 2000（工作流管理），应该为 1200（招商管理）
-- =============================================

-- 更新账单管理菜单的父ID
UPDATE `sys_menu`
SET `parent_id` = 1200,
    `order_num` = 10,
    `update_time` = NOW()
WHERE `id` = 2120;

-- 更新子菜单的父ID关联
UPDATE `sys_menu`
SET `parent_id` = 2120,
    `update_time` = NOW()
WHERE `parent_id` = 2120 AND `menu_type` = 'F';

-- 验证结果
SELECT id, menu_name, parent_id, path, component, visible, status
FROM sys_menu
WHERE id IN (2120, 2121, 2122, 2123, 2124);
