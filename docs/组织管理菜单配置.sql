-- =============================================
-- 组织管理菜单配置 SQL 脚本
-- =============================================

-- 1. 插入组织管理主菜单
INSERT INTO sys_menu (
  parent_id,
  menu_name,
  menu_type,
  path,
  component,
  perms,
  icon,
  order_num,
  visible,
  status,
  create_time,
  update_time
) VALUES (
  1,                                  -- parent_id：系统管理模块
  '组织管理',                          -- menu_name
  'C',                                -- menu_type：菜单
  'organization',                     -- path
  'system/organization/index',        -- component
  'system:org:list',                  -- perms
  'office-building',                  -- icon (Element Plus 图标)
  4,                                  -- order_num：排在部门管理之前
  1,                                  -- visible：显示
  1,                                  -- status：启用
  NOW(),
  NOW()
);

-- 获取刚插入的菜单ID
SET @org_menu_id = LAST_INSERT_ID();

-- 2. 插入组织管理的按钮权限
INSERT INTO sys_menu (parent_id, menu_name, menu_type, perms, order_num, visible, status, create_time, update_time) VALUES
(@org_menu_id, '组织查询', 'F', 'system:org:query', 1, 1, 1, NOW(), NOW()),
(@org_menu_id, '组织新增', 'F', 'system:org:add', 2, 1, 1, NOW(), NOW()),
(@org_menu_id, '组织修改', 'F', 'system:org:edit', 3, 1, 1, NOW(), NOW()),
(@org_menu_id, '组织删除', 'F', 'system:org:remove', 4, 1, 1, NOW(), NOW());

-- 3. 为admin角色分配组织管理权限
-- 假设 admin 角色 id=1，先查询确认
SELECT id, role_name FROM sys_role WHERE role_key = 'admin';

-- 插入角色菜单关联（需要根据实际的 admin 角色ID调整）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE perms LIKE 'system:org:%';

-- 4. 验证插入结果
SELECT id, parent_id, menu_name, menu_type, path, perms
FROM sys_menu
WHERE menu_name LIKE '%组织%' OR perms LIKE 'system:org:%'
ORDER BY id;

-- =============================================
-- 执行说明：
-- 1. 使用 MySQL 客户端连接数据库
-- 2. 执行此脚本
-- 3. 重新登录系统，菜单会自动出现
-- =============================================
