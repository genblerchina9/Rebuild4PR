USE mall_manage_system;

-- ----------------------------
-- 发票管理模块菜单和权限初始化
-- ----------------------------

-- 删除已存在的发票管理相关菜单（如果需要重新初始化）
DELETE FROM sys_role_menu WHERE menu_id BETWEEN 1800 AND 1899;
DELETE FROM sys_menu WHERE id BETWEEN 1800 AND 1899;

-- ----------------------------
-- 1. 一级菜单 - 发票管理（放在缴费管理下作为子模块）
-- ----------------------------
-- 注意：发票管理作为缴费管理(1500)的子模块
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1800, '发票管理', 1500, 5, 'invoice', NULL, 'M', '0', 1, NULL, 'Receipt', 'system', NOW());

-- ----------------------------
-- 2. 二级菜单 - 发票管理子菜单
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
-- 开票申请（商户端）
(1801, '开票申请', 1800, 1, 'request', 'payment/invoice/request', 'C', '0', 1, 'invoice:request:list,invoice:request:query,invoice:request:create', 'FileEdit', 'system', NOW()),

-- 开票处理（财务端）
(1802, '开票处理', 1800, 2, 'process', 'payment/invoice/process', 'C', '0', 1, 'invoice:process:list,invoice:process:query,invoice:process:issue', 'FileCheck', 'system', NOW()),

-- 发票记录
(1803, '发票记录', 1800, 3, 'record', 'payment/invoice/record', 'C', '0', 1, 'invoice:record:list,invoice:record:query,invoice:record:detail,invoice:record:redFlush,invoice:record:deliver', 'FileText', 'system', NOW());

-- ----------------------------
-- 3. 三级菜单 - 按钮权限
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
-- 开票申请按钮权限
(180101, '查询申请', 1801, 1, '', '', 'F', '0', 1, 'invoice:request:query', '#', 'system', NOW()),
(180102, '创建申请', 1801, 2, '', '', 'F', '0', 1, 'invoice:request:create', '#', 'system', NOW()),
(180103, '申请详情', 1801, 3, '', '', 'F', '0', 1, 'invoice:request:detail', '#', 'system', NOW()),

-- 开票处理按钮权限
(180201, '查询待开票', 1802, 1, '', '', 'F', '0', 1, 'invoice:process:query', '#', 'system', NOW()),
(180202, '开具发票', 1802, 2, '', '', 'F', '0', 1, 'invoice:process:issue', '#', 'system', NOW()),
(180203, '查询状态', 1802, 3, '', '', 'F', '0', 1, 'invoice:process:status', '#', 'system', NOW()),

-- 发票记录按钮权限
(180301, '查询记录', 1803, 1, '', '', 'F', '0', 1, 'invoice:record:query', '#', 'system', NOW()),
(180302, '查看详情', 1803, 2, '', '', 'F', '0', 1, 'invoice:record:detail', '#', 'system', NOW()),
(180303, '发票红冲', 1803, 3, '', '', 'F', '0', 1, 'invoice:redflush', '#', 'system', NOW()),
(180304, '补交付', 1803, 4, '', '', 'F', '0', 1, 'invoice:deliver', '#', 'system', NOW());

-- ----------------------------
-- 4. 角色权限分配
-- ----------------------------

-- 超级管理员拥有所有权限
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id BETWEEN 1800 AND 1899;

-- 财务经理权限（发票管理所有功能）
-- 假设财务经理role_id=4，如果没有则创建
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 4, id FROM sys_menu WHERE id BETWEEN 1800 AND 1899
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE id = 4);

-- 运营经理权限（仅查看发票记录）
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu WHERE id IN (1800, 1803) OR id BETWEEN 180301 AND 180302;

-- ----------------------------
-- 5. 数据验证（可选，取消注释执行）
-- ----------------------------
-- 查询发票管理菜单
-- SELECT * FROM sys_menu WHERE id BETWEEN 1800 AND 1899 ORDER BY id;

-- 查询发票管理角色权限
-- SELECT rm.*, m.menu_name FROM sys_role_menu rm
-- LEFT JOIN sys_menu m ON rm.menu_id = m.id
-- WHERE rm.menu_id BETWEEN 1800 AND 1899
-- ORDER BY rm.role_id, rm.menu_id;
