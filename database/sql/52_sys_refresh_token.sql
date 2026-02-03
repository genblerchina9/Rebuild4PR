-- ================================================
-- 权限安全增强相关表创建SQL
-- 包含：刷新令牌表、权限审计日志表
-- 执行时间: 2026-02-02
-- 修复：统一字符集为utf8mb4_unicode_ci
-- ================================================

USE mall_manage_system;

-- ================================================
-- 1. 删除并重建刷新令牌表（修复字符集）
-- ================================================

DROP TABLE IF EXISTS `sys_refresh_token`;

CREATE TABLE `sys_refresh_token` (
    `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` bigint(20) NOT NULL COMMENT '用户ID',
    `refresh_token` varchar(500) NOT NULL COMMENT 'RefreshToken字符串',
    `device_info` varchar(255) DEFAULT NULL COMMENT '设备信息',
    `ip_address` varchar(50) DEFAULT NULL COMMENT '登录IP地址',
    `expire_time` datetime NOT NULL COMMENT '过期时间',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_refresh_token` (`refresh_token`(191)),
    KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户刷新令牌表';

SELECT 'sys_refresh_token 表创建完成' AS step1;

-- ================================================
-- 2. 删除并重建权限审计日志表（修复字符集）
-- ================================================

DROP TABLE IF EXISTS `sys_permission_audit_log`;

CREATE TABLE `sys_permission_audit_log` (
    `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` bigint(20) DEFAULT NULL COMMENT '用户ID',
    `username` varchar(50) DEFAULT NULL COMMENT '用户名',
    `action_type` varchar(50) DEFAULT NULL COMMENT '操作类型',
    `resource_type` varchar(100) DEFAULT NULL COMMENT '资源类型',
    `operation_type` varchar(50) DEFAULT NULL COMMENT '操作类型详情',
    `required_permission` varchar(100) DEFAULT NULL COMMENT '所需权限',
    `request_uri` varchar(255) DEFAULT NULL COMMENT '请求URI',
    `request_method` varchar(10) DEFAULT NULL COMMENT '请求方法',
    `request_params` text COMMENT '请求参数',
    `request_ip` varchar(50) DEFAULT NULL COMMENT '请求IP',
    `user_agent` varchar(500) DEFAULT NULL COMMENT '用户代理',
    `error_message` varchar(500) DEFAULT NULL COMMENT '错误信息',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_action_type` (`action_type`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限审计日志表';

SELECT 'sys_permission_audit_log 表创建完成' AS step2;

-- ================================================
-- 完成
-- ================================================

SELECT '所有安全增强表创建完成！' AS message;
