-- ============================================================
-- 融商智管系统 - 全新部署初始化脚本
-- 用途: 创建全新数据库并初始化基础数据
-- 适用场景: 全新环境部署
--
-- 使用方法:
--   mysql -h <host> -u <user> -p < 00_database_init_full.sql
--
-- 警告: 此脚本会删除并重建数据库！
-- ============================================================

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS mall_manage_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE mall_manage_system;

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 说明：
-- 1. 此脚本仅包含核心系统表的建表语句和基础数据
-- 2. 完整的表结构请执行 backend/sql/ 目录下的增量脚本
-- 3. 建议按以下顺序执行：
--    a. 执行此脚本创建基础表
--    b. 按编号顺序执行 sql/ 目录下的增量脚本
--    c. 或者导入完整的数据库备份
-- ============================================================

-- ============================================================
-- 核心系统表
-- ============================================================

-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    real_name VARCHAR(50) COMMENT '真实姓名',
    phone VARCHAR(20) COMMENT '手机号',
    email VARCHAR(100) COMMENT '邮箱',
    avatar VARCHAR(255) COMMENT '头像',
    status TINYINT DEFAULT 1 COMMENT '状态 0-禁用 1-启用',
    org_id BIGINT COMMENT '组织ID',
    org_code VARCHAR(50) COMMENT '组织编码',
    org_name VARCHAR(100) COMMENT '组织名称',
    org_path VARCHAR(255) COMMENT '组织路径',
    org_level INT DEFAULT 1 COMMENT '组织层级',
    dept_id BIGINT COMMENT '部门ID',
    create_by VARCHAR(50) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(50) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
    role_key VARCHAR(50) NOT NULL UNIQUE COMMENT '角色标识',
    role_sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(50),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(50),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 菜单表
CREATE TABLE IF NOT EXISTS sys_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT DEFAULT 0 COMMENT '父菜单ID',
    menu_name VARCHAR(50) NOT NULL COMMENT '菜单名称',
    menu_code VARCHAR(50) COMMENT '菜单编码',
    menu_type TINYINT DEFAULT 1 COMMENT '类型 1-目录 2-菜单 3-按钮',
    route_path VARCHAR(200) COMMENT '路由路径',
    component VARCHAR(200) COMMENT '组件路径',
    permission VARCHAR(100) COMMENT '权限标识',
    icon VARCHAR(100) COMMENT '图标',
    menu_sort INT DEFAULT 0 COMMENT '排序',
    visible TINYINT DEFAULT 1 COMMENT '是否显示',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(50),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(50),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单表';

-- 部门/组织表
CREATE TABLE IF NOT EXISTS sys_dept (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT DEFAULT 0 COMMENT '父部门ID',
    dept_name VARCHAR(50) NOT NULL COMMENT '部门名称',
    dept_code VARCHAR(50) COMMENT '部门编码',
    dept_path VARCHAR(255) COMMENT '部门路径',
    dept_level INT DEFAULT 1 COMMENT '层级',
    leader VARCHAR(50) COMMENT '负责人',
    phone VARCHAR(20) COMMENT '电话',
    email VARCHAR(100) COMMENT '邮箱',
    dept_sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(50),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(50),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

-- 角色菜单关联表
CREATE TABLE IF NOT EXISTS sys_role_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id BIGINT NOT NULL COMMENT '角色ID',
    menu_id BIGINT NOT NULL COMMENT '菜单ID',
    UNIQUE KEY uk_role_menu (role_id, menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- 字典表
CREATE TABLE IF NOT EXISTS sys_dict (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    dict_name VARCHAR(50) NOT NULL COMMENT '字典名称',
    dict_type VARCHAR(50) NOT NULL UNIQUE COMMENT '字典类型',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(50),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(50),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典表';

-- 字典项表
CREATE TABLE IF NOT EXISTS sys_dict_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    dict_id BIGINT NOT NULL COMMENT '字典ID',
    item_label VARCHAR(50) NOT NULL COMMENT '字典项标签',
    item_value VARCHAR(50) NOT NULL COMMENT '字典项值',
    item_sort INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(50),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(50),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    deleted TINYINT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典项表';

-- ============================================================
-- 基础数据初始化
-- ============================================================

-- 插入默认管理员账号 (密码: 123456)
INSERT INTO sys_user (id, username, password, real_name, status, org_id, org_name, org_level) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '超级管理员', 1, 1, '总部', 1);

-- 插入默认角色
INSERT INTO sys_role (id, role_name, role_key, role_sort, status) VALUES
(1, '超级管理员', 'admin', 1, 1),
(2, '系统管理员', 'system_admin', 2, 1),
(3, '招商经理', 'recruitment_manager', 3, 1),
(4, '财务经理', 'finance_manager', 4, 1),
(5, '运营经理', 'operation_manager', 5, 1);

-- 插入默认组织
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, dept_path, dept_level, status) VALUES
(1, 0, '总部', 'HQ', '1', 1, 1),
(1001, 1, '招商部', 'ZS', '1/1001', 2, 1),
(1002, 1, '财务部', 'CW', '1/1002', 2, 1),
(1003, 1, '运营部', 'YY', '1/1003', 2, 1);

-- 分配管理员角色
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1);

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 完成提示
-- ============================================================
SELECT '基础表结构创建完成！' AS status,
       '请继续执行 sql/ 目录下的增量脚本完成完整部署' AS next_step,
       '默认账号: admin / 123456' AS login_info;
