-- ================================================
-- 招商工作台菜单和权限配置SQL
-- 修复版本v2 - 手动指定ID值
-- 执行时间: 2026-02-02
-- ================================================

USE mall_manage_system;

-- ================================================
-- 1. 查询招商管理父菜单ID
-- ================================================

SELECT @parent_menu_id := id
FROM sys_menu
WHERE menu_name = '招商管理'
  AND status = 1
LIMIT 1;

-- 如果父菜单不存在，显示提示
SELECT IF(@parent_menu_id IS NULL,
    'WARNING: 招商管理父菜单不存在，将使用0作为顶级菜单',
    CONCAT('OK: 找到招商管理菜单ID=', @parent_menu_id)) AS check_result;

-- 如果父菜单不存在，设置为0（顶级菜单）
SET @parent_menu_id = IFNULL(@parent_menu_id, 0);

-- ================================================
-- 2. 获取当前最大ID，用于生成新ID
-- ================================================

SELECT @max_id := IFNULL(MAX(id), 0) FROM sys_menu;
SELECT CONCAT('当前最大菜单ID: ', @max_id) AS max_id_info;

-- ================================================
-- 3. 检查工作台菜单是否已存在
-- ================================================

SELECT @workbench_id := id FROM sys_menu
WHERE menu_name = '招商工作台'
AND parent_id = @parent_menu_id
AND status = 1
LIMIT 1;

-- ================================================
-- 4. 插入招商工作台主菜单（如果不存在）
-- ================================================

SET @new_workbench_id = @max_id + 1;

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component,
    menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark)
SELECT @new_workbench_id, '招商工作台', @parent_menu_id, 1, 'workbench', 'merchant/workbench/index',
    'C', 0, 1, 'merchant:workbench:view', 'Monitor',
    'admin', NOW(), 'admin', NOW(), '招商工作台可视化'
FROM DUAL
WHERE @workbench_id IS NULL;

-- 更新workbench_id（如果是新插入的）
SET @workbench_id = IFNULL(@workbench_id, @new_workbench_id);

SELECT CONCAT('招商工作台菜单ID: ', @workbench_id) AS workbench_menu;

-- ================================================
-- 5. 插入细粒度权限按钮
-- ================================================

-- 重新获取最大ID
SELECT @max_id := IFNULL(MAX(id), 0) FROM sys_menu;

-- 5.1 图层-基础信息权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component,
    menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark)
SELECT @max_id + 1, '图层-基础信息', @workbench_id, 1, '#', '',
    'F', 0, 1, 'merchant:workbench:layer:basic', '#',
    'admin', NOW(), 'admin', NOW(), '基础信息图层查看权限'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE menu_name = '图层-基础信息'
    AND parent_id = @workbench_id
);

-- 重新获取最大ID
SELECT @max_id := IFNULL(MAX(id), 0) FROM sys_menu;

-- 5.2 图层-招商规划权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component,
    menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark)
SELECT @max_id + 1, '图层-招商规划', @workbench_id, 2, '#', '',
    'F', 0, 1, 'merchant:workbench:layer:planning', '#',
    'admin', NOW(), 'admin', NOW(), '招商规划图层查看权限'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE menu_name = '图层-招商规划'
    AND parent_id = @workbench_id
);

-- 重新获取最大ID
SELECT @max_id := IFNULL(MAX(id), 0) FROM sys_menu;

-- 5.3 图层-招商进度权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component,
    menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark)
SELECT @max_id + 1, '图层-招商进度', @workbench_id, 3, '#', '',
    'F', 0, 1, 'merchant:workbench:layer:progress', '#',
    'admin', NOW(), 'admin', NOW(), '招商进度图层查看权限'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE menu_name = '图层-招商进度'
    AND parent_id = @workbench_id
);

-- 重新获取最大ID
SELECT @max_id := IFNULL(MAX(id), 0) FROM sys_menu;

-- 5.4 图层-经营状况权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component,
    menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark)
SELECT @max_id + 1, '图层-经营状况', @workbench_id, 4, '#', '',
    'F', 0, 1, 'merchant:workbench:layer:operation', '#',
    'admin', NOW(), 'admin', NOW(), '经营状况图层查看权限'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE menu_name = '图层-经营状况'
    AND parent_id = @workbench_id
);

-- 重新获取最大ID
SELECT @max_id := IFNULL(MAX(id), 0) FROM sys_menu;

-- 5.5 快速创建意向权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component,
    menu_type, visible, status, perms, icon,
    create_by, create_time, update_by, update_time, remark)
SELECT @max_id + 1, '快速创建意向', @workbench_id, 5, '#', '',
    'F', 0, 1, 'merchant:workbench:quick:intention', '#',
    'admin', NOW(), 'admin', NOW(), '快速创建招商意向权限'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu
    WHERE menu_name = '快速创建意向'
    AND parent_id = @workbench_id
);

-- ================================================
-- 6. 查询创建结果
-- ================================================

SELECT
    m.id,
    m.menu_name,
    m.parent_id,
    m.menu_type,
    m.perms,
    m.status
FROM sys_menu m
WHERE m.id = @workbench_id
   OR m.parent_id = @workbench_id
ORDER BY m.parent_id, m.order_num;

-- ================================================
-- 7. 为超级管理员角色分配这些菜单权限
-- ================================================

-- 查询超级管理员角色ID（通常是1）
SELECT @admin_role_id := id FROM sys_role WHERE role_key = 'admin' AND status = 1 LIMIT 1;
SET @admin_role_id = IFNULL(@admin_role_id, 1);

SELECT CONCAT('超级管理员角色ID: ', @admin_role_id) AS admin_role_info;

-- 为管理员角色分配工作台相关的所有菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT @admin_role_id, m.id
FROM sys_menu m
WHERE m.id = @workbench_id
   OR m.parent_id = @workbench_id;

SELECT CONCAT('已为角色ID=', @admin_role_id, '分配招商工作台权限') AS role_menu_result;

SELECT '招商工作台菜单配置完成！' AS message;

-- ================================================
-- 权限说明
-- ================================================
-- merchant:workbench:view                - 查看工作台（必需）
-- merchant:workbench:layer:basic         - 查看基础信息图层
-- merchant:workbench:layer:planning      - 查看招商规划图层
-- merchant:workbench:layer:progress      - 查看招商进度图层
-- merchant:workbench:layer:operation     - 查看经营状况图层
-- merchant:workbench:quick:intention     - 快速创建意向
-- ================================================
