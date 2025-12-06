USE mall_manage_system;

-- 修复角色表ID字段自增问题
-- 注意：由于表中有数据，我们需要分步进行

-- 1. 备份现有数据
CREATE TABLE sys_role_backup AS SELECT * FROM sys_role;

-- 2. 删除外键约束（如果有的话）
-- ALTER TABLE sys_user_role DROP FOREIGN KEY IF EXISTS fk_user_role_role_id;
-- ALTER TABLE sys_role_menu DROP FOREIGN KEY IF EXISTS fk_role_menu_role_id;

-- 3. 重新创建角色表，ID字段设置为AUTO_INCREMENT
DROP TABLE IF EXISTS sys_role;
CREATE TABLE `sys_role` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `role_name` varchar(50) NOT NULL COMMENT '角色名称',
    `role_key` varchar(50) NOT NULL COMMENT '角色权限字符串',
    `role_sort` int DEFAULT 0 COMMENT '显示顺序',
    `data_scope` varchar(1) DEFAULT '1' COMMENT '数据范围（1：全部数据权限 2：自定义数据权限 3：本部门数据权限 4：本部门及以下数据权限）',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- 4. 恢复数据（如果不为空）
INSERT INTO sys_role (id, role_name, role_key, role_sort, data_scope, status, deleted, create_by, create_time, update_by, update_time, remark)
SELECT id, role_name, role_key, role_sort, data_scope, status, deleted, create_by, create_time, update_by, update_time, remark
FROM sys_role_backup
ORDER BY id;

-- 5. 重置AUTO_INCREMENT值
SELECT COALESCE(MAX(id), 0) + 1 INTO @max_id FROM sys_role;
SET @alter_stmt = CONCAT('ALTER TABLE sys_role AUTO_INCREMENT = ', @max_id);
PREPARE stmt FROM @alter_stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 6. 删除备份表
DROP TABLE sys_role_backup;

-- 同样修复部门表的ID字段
CREATE TABLE sys_dept_backup AS SELECT * FROM sys_dept;

DROP TABLE IF EXISTS sys_dept;
CREATE TABLE `sys_dept` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门ID',
    `parent_id` bigint DEFAULT 0 COMMENT '父部门ID',
    `dept_name` varchar(50) NOT NULL COMMENT '部门名称',
    `dept_code` varchar(50) DEFAULT NULL COMMENT '部门编码',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `leader` varchar(20) DEFAULT NULL COMMENT '负责人',
    `phone` varchar(11) DEFAULT NULL COMMENT '联系电话',
    `email` varchar(50) DEFAULT NULL COMMENT '邮箱',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dept_code` (`dept_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='部门表';

INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, status, deleted, create_by, create_time, update_by, update_time, remark)
SELECT id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, status, deleted, create_by, create_time, update_by, update_time, remark
FROM sys_dept_backup
ORDER BY id;

SELECT COALESCE(MAX(id), 0) + 1 INTO @max_dept_id FROM sys_dept;
SET @alter_stmt = CONCAT('ALTER TABLE sys_dept AUTO_INCREMENT = ', @max_dept_id);
PREPARE stmt FROM @alter_stmt;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

DROP TABLE sys_dept_backup;