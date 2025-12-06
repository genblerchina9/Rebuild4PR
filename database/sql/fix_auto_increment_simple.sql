USE mall_manage_system;

-- 简单修复角色表ID字段自增问题
-- 这个脚本会先清空表，然后重新创建，所以只在开发环境使用

-- 清空角色表
TRUNCATE TABLE sys_user_role;
TRUNCATE TABLE sys_role_menu;
TRUNCATE TABLE sys_role;

-- 修改角色表ID字段为自增
ALTER TABLE sys_role MODIFY COLUMN id bigint NOT NULL AUTO_INCREMENT;

-- 重置自增值
ALTER TABLE sys_role AUTO_INCREMENT = 1;

-- 插入初始角色数据
INSERT INTO sys_role (id, role_name, role_key, role_sort, data_scope, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(1, '超级管理员', 'admin', 1, '1', 1, 0, '', '2025-10-26 00:48:55', '', '2025-10-26 00:48:55', NULL),
(2, '招商经理', 'recruitment_manager', 2, '3', 1, 0, '', '2025-10-26 00:48:55', '', '2025-10-26 00:48:55', NULL),
(3, '营运经理', 'operation_manager', 3, '3', 1, 0, '', '2025-10-26 00:48:55', '', '2025-10-26 00:48:55', NULL),
(4, '财务经理', 'finance_manager', 4, '3', 1, 0, '', '2025-10-26 00:48:55', '', '2025-10-26 00:48:55', NULL),
(5, '普通员工', 'employee', 5, '4', 1, 0, '', '2025-10-26 00:48:55', '', '2025-10-26 00:48:55', NULL);

-- 重新设置自增值为6（下一个可用ID）
ALTER TABLE sys_role AUTO_INCREMENT = 6;