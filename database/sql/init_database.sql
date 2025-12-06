-- ========================================
-- 购物中心运营管理系统 - 数据库初始化脚本
-- ========================================

-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS `mall_manage_system`
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_unicode_ci;

USE `mall_manage_system`;

-- 设置外键检查
SET FOREIGN_KEY_CHECKS = 0;

-- ========================================
-- 1. 系统管理相关表
-- ========================================

-- 部门表
CREATE TABLE IF NOT EXISTS `sys_dept` (
    `id` bigint NOT NULL COMMENT '部门ID',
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

-- 角色表
CREATE TABLE IF NOT EXISTS `sys_role` (
    `id` bigint NOT NULL COMMENT '角色ID',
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

-- 用户表
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id` bigint NOT NULL COMMENT '用户ID',
    `username` varchar(30) NOT NULL COMMENT '用户名',
    `password` varchar(100) DEFAULT '' COMMENT '密码',
    `realname` varchar(30) NOT NULL COMMENT '姓名',
    `email` varchar(50) DEFAULT '' COMMENT '邮箱',
    `phone` varchar(11) DEFAULT '' COMMENT '手机号',
    `sex` char(1) DEFAULT '0' COMMENT '性别（0男 1女 2未知）',
    `avatar` varchar(100) DEFAULT '' COMMENT '头像地址',
    `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `login_ip` varchar(128) DEFAULT '' COMMENT '最后登录IP',
    `login_date` datetime DEFAULT NULL COMMENT '最后登录时间',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 用户角色关联表
CREATE TABLE IF NOT EXISTS `sys_user_role` (
    `user_id` bigint NOT NULL COMMENT '用户ID',
    `role_id` bigint NOT NULL COMMENT '角色ID',
    PRIMARY KEY (`user_id`,`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户和角色关联表';

-- 菜单权限表
CREATE TABLE IF NOT EXISTS `sys_menu` (
    `id` bigint NOT NULL COMMENT '菜单ID',
    `menu_name` varchar(50) NOT NULL COMMENT '菜单名称',
    `parent_id` bigint DEFAULT 0 COMMENT '父菜单ID',
    `order_num` int DEFAULT 0 COMMENT '显示顺序',
    `path` varchar(200) DEFAULT '' COMMENT '路由地址',
    `component` varchar(255) DEFAULT NULL COMMENT '组件路径',
    `menu_type` char(1) DEFAULT '' COMMENT '菜单类型（M目录 C菜单 F按钮）',
    `visible` tinyint DEFAULT 1 COMMENT '菜单状态（0显示 1隐藏）',
    `status` tinyint DEFAULT 1 COMMENT '菜单状态（0停用 1正常）',
    `perms` varchar(100) DEFAULT NULL COMMENT '权限标识',
    `icon` varchar(100) DEFAULT '#' COMMENT '菜单图标',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单权限表';

-- 角色菜单关联表
CREATE TABLE IF NOT EXISTS `sys_role_menu` (
    `role_id` bigint NOT NULL COMMENT '角色ID',
    `menu_id` bigint NOT NULL COMMENT '菜单ID',
    PRIMARY KEY (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色和菜单关联表';

-- ========================================
-- 2. 基础数据相关表
-- ========================================

-- 业态类型表
CREATE TABLE IF NOT EXISTS `base_business_type` (
    `id` bigint NOT NULL COMMENT '业态ID',
    `type_name` varchar(50) NOT NULL COMMENT '业态名称',
    `type_code` varchar(20) NOT NULL COMMENT '业态编码',
    `parent_id` bigint DEFAULT 0 COMMENT '父业态ID',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_type_code` (`type_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业态类型表';

-- ========================================
-- 3. 资产管理相关表
-- ========================================

-- 建筑物表
CREATE TABLE IF NOT EXISTS `asset_building` (
    `id` bigint NOT NULL COMMENT '建筑物ID',
    `building_name` varchar(100) NOT NULL COMMENT '建筑物名称',
    `building_code` varchar(20) NOT NULL COMMENT '建筑物编码',
    `building_type` varchar(20) DEFAULT 'MALL' COMMENT '建筑物类型（MALL购物中心 OFFICE办公楼 OTHER其他）',
    `total_area` decimal(10,2) DEFAULT 0.00 COMMENT '总面积',
    `floor_count` int DEFAULT 0 COMMENT '楼层数',
    `address` varchar(200) DEFAULT NULL COMMENT '地址',
    `construction_year` int DEFAULT NULL COMMENT '建成年份',
    `structure_type` varchar(50) DEFAULT NULL COMMENT '建筑结构',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_building_code` (`building_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='建筑物表';

-- 楼层表
CREATE TABLE IF NOT EXISTS `asset_floor` (
    `id` bigint NOT NULL COMMENT '楼层ID',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_name` varchar(50) NOT NULL COMMENT '楼层名称',
    `floor_code` varchar(20) NOT NULL COMMENT '楼层编码',
    `floor_number` int NOT NULL COMMENT '楼层号',
    `total_area` decimal(10,2) DEFAULT 0.00 COMMENT '楼层总面积',
    `rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '可租面积',
    `main_business_type_id` bigint DEFAULT NULL COMMENT '主要业态ID',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_floor_code` (`floor_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='楼层表';

-- 铺位表
CREATE TABLE IF NOT EXISTS `asset_shop` (
    `id` bigint NOT NULL COMMENT '铺位ID',
    `shop_code` varchar(30) NOT NULL COMMENT '铺位编码',
    `shop_name` varchar(100) DEFAULT NULL COMMENT '铺位名称',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `shop_type` varchar(20) DEFAULT 'RETAIL' COMMENT '铺位类型（RETAIL零售 FOOD餐饮 ENTERTAINMENT SERVICE服务）',
    `area` decimal(10,2) DEFAULT 0.00 COMMENT '面积',
    `rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '可租面积',
    `position` varchar(100) DEFAULT NULL COMMENT '位置描述',
    `business_type_id` bigint DEFAULT NULL COMMENT '业态ID',
    `planned_business` varchar(100) DEFAULT NULL COMMENT '规划业态',
    `min_rent` decimal(10,2) DEFAULT 0.00 COMMENT '最低租金',
    `standard_rent` decimal(10,2) DEFAULT 0.00 COMMENT '标准租金',
    `management_fee` decimal(10,2) DEFAULT 0.00 COMMENT '物业费',
    `status` varchar(20) DEFAULT 'AVAILABLE' COMMENT '状态（AVAILABLE可租 RENTED已租 MAINTENANCE维护中 RESERVED预留）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_shop_code` (`shop_code`),
    KEY `idx_building_id` (`building_id`),
    KEY `idx_floor_id` (`floor_id`),
    KEY `idx_business_type_id` (`business_type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='铺位表';

-- ========================================
-- 4. 初始化基础数据
-- ========================================

-- 初始化部门数据
INSERT INTO `sys_dept` (`id`, `parent_id`, `dept_name`, `dept_code`, `sort_order`, `leader`, `phone`, `email`, `status`) VALUES
(1, 0, '购物中心运营管理部', 'MALL_MGMT', 1, '张总经理', '13800138000', 'manager@mall.com', 1),
(2, 1, '招商部', 'RECRUITMENT', 2, '李经理', '13800138001', 'recruitment@mall.com', 1),
(3, 1, '营运部', 'OPERATION', 3, '王经理', '13800138002', 'operation@mall.com', 1),
(4, 1, '财务部', 'FINANCE', 4, '赵经理', '13800138003', 'finance@mall.com', 1),
(5, 1, '工程部', 'ENGINEERING', 5, '钱经理', '13800138004', 'engineering@mall.com', 1);

-- 初始化角色数据
INSERT INTO `sys_role` (`id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `status`) VALUES
(1, '超级管理员', 'admin', 1, '1', 1),
(2, '招商经理', 'recruitment_manager', 2, '3', 1),
(3, '营运经理', 'operation_manager', 3, '4', 1),
(4, '财务经理', 'finance_manager', 4, '5', 1),
(5, '普通员工', 'employee', 5, '6', 1);

-- 初始化超级管理员用户（密码：123456）
INSERT INTO `sys_user` (`id`, `username`, `password`, `realname`, `email`, `phone`, `sex`, `dept_id`, `status`) VALUES
(1, 'admin', '$2a$10$7JB720yubVSOfvWbfqnC7rOc48KzK5LHz5QZ9q2Lz5XK8qL9h2O9e', '系统管理员', 'admin@mall.com', '13800138000', '0', 1, 1);

-- 用户角色关联
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- 初始化菜单数据
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`) VALUES
(1, '系统管理', 0, 1, 'system', NULL, 'M', '0', 1, NULL, 'system', 'admin'),
(2, '用户管理', 1, 1, 'user', 'system/user/index', 'C', '0', 1, 'system:user:list', 'user', 'admin'),
(3, '角色管理', 1, 2, 'role', 'system/role/index', 'C', '0', 1, 'system:role:list', 'peoples', 'admin'),
(4, '菜单管理', 1, 3, 'menu', 'system/menu/index', 'C', '0', 1, 'system:menu:list', 'tree-table', 'admin'),
(5, '部门管理', 1, 4, 'dept', 'system/dept/index', 'C', '0', 1, 'system:dept:list', 'tree', 'admin');

-- 角色菜单关联
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1, 1), (1, 2), (1, 3), (1, 4), (1, 5);

-- 初始化业态类型
INSERT INTO `base_business_type` (`id`, `type_name`, `type_code`, `parent_id`, `sort_order`) VALUES
(1, '餐饮', 'FOOD', 0, 1),
(2, '零售', 'RETAIL', 0, 2),
(3, '娱乐', 'ENTERTAINMENT', 0, 3),
(4, '服务', 'SERVICE', 0, 4),
(5, '正餐', 'FINE_DINING', 1, 1),
(6, '快餐', 'FAST_FOOD', 1, 2),
(7, '休闲餐饮', 'CASUAL_DINING', 1, 3),
(8, '服装', 'CLOTHING', 2, 1),
(9, '电子产品', 'ELECTRONICS', 2, 2),
(10, '化妆品', 'COSMETICS', 2, 3);

-- 初始化建筑物
INSERT INTO `asset_building` (`id`, `building_name`, `building_code`, `building_type`, `total_area`, `floor_count`) VALUES
(1, '万达广场A座', 'WANDA_A', 'MALL', 50000.00, 6),
(2, '万达广场B座', 'WANDA_B', 'MALL', 30000.00, 4);

-- 初始化楼层
INSERT INTO `asset_floor` (`id`, `building_id`, `floor_name`, `floor_code`, `floor_number`, `total_area`, `rentable_area`) VALUES
(1, 1, '一层', 'F1', 1, 8000.00, 6000.00),
(2, 1, '二层', 'F2', 2, 8000.00, 6000.00),
(3, 1, '三层', 'F3', 3, 8000.00, 6000.00),
(4, 1, '四层', 'F4', 4, 8000.00, 6000.00),
(5, 1, '五层', 'F5', 5, 8000.00, 6000.00),
(6, 1, '六层', 'F6', 6, 10000.00, 8000.00);

-- 恢复外键检查
SET FOREIGN_KEY_CHECKS = 1;

-- ========================================
-- 初始化完成
-- ========================================