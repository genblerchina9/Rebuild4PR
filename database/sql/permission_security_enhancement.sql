-- 权限安全增强 - 数据库表结构
-- 功能：支持RefreshToken存储和权限审计日志
-- 创建时间：2026-02-02
-- 版本：v1.0

-- ============================================
-- 1. RefreshToken存储表
-- ============================================
CREATE TABLE IF NOT EXISTS sys_refresh_token (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    refresh_token VARCHAR(500) NOT NULL COMMENT 'RefreshToken字符串',
    device_info VARCHAR(500) COMMENT '设备信息（浏览器、操作系统等）',
    ip_address VARCHAR(128) COMMENT '登录IP地址',
    expire_time DATETIME NOT NULL COMMENT '过期时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE INDEX uniq_user_id (user_id) COMMENT '用户ID唯一索引（一个用户只保留一个RefreshToken）',
    INDEX idx_refresh_token (refresh_token(255)) COMMENT 'RefreshToken索引',
    INDEX idx_expire_time (expire_time) COMMENT '过期时间索引（用于定期清理）'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RefreshToken存储表';

-- ============================================
-- 2. 权限审计日志表
-- ============================================
CREATE TABLE IF NOT EXISTS sys_permission_audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT COMMENT '用户ID',
    username VARCHAR(50) COMMENT '用户名',
    action_type VARCHAR(20) NOT NULL COMMENT '操作类型：CHECK_FAIL-权限验证失败, CONFIG_CHANGE-权限配置变更, SENSITIVE_OP-敏感操作',
    resource_type VARCHAR(50) COMMENT '资源类型（如：USER, ROLE, MENU, ASSET等）',
    operation_type VARCHAR(20) COMMENT '操作类型（如：VIEW, CREATE, UPDATE, DELETE等）',
    required_permission VARCHAR(200) COMMENT '需要的权限标识',
    request_uri VARCHAR(500) COMMENT '请求URI',
    request_method VARCHAR(10) COMMENT '请求方法（GET, POST, PUT, DELETE等）',
    request_params TEXT COMMENT '请求参数（JSON格式）',
    request_ip VARCHAR(128) COMMENT '请求IP地址',
    user_agent VARCHAR(500) COMMENT 'User-Agent信息',
    error_message VARCHAR(1000) COMMENT '错误信息',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_user_id (user_id) COMMENT '用户ID索引',
    INDEX idx_action_type (action_type) COMMENT '操作类型索引',
    INDEX idx_create_time (create_time) COMMENT '创建时间索引（用于查询和定期清理）',
    INDEX idx_resource_type (resource_type) COMMENT '资源类型索引',
    INDEX idx_username (username) COMMENT '用户名索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限审计日志表';

-- ============================================
-- 3. 创建定期清理审计日志的存储过程（可选）
-- ============================================
DELIMITER $$

CREATE PROCEDURE IF NOT EXISTS sp_clean_old_audit_logs()
BEGIN
    DECLARE retention_days INT DEFAULT 90;

    -- 删除90天前的审计日志
    DELETE FROM sys_permission_audit_log
    WHERE create_time < DATE_SUB(NOW(), INTERVAL retention_days DAY);

    -- 记录清理结果
    SELECT CONCAT('已清理 ', ROW_COUNT(), ' 条过期审计日志') AS result;
END$$

DELIMITER ;

-- ============================================
-- 4. 表结构说明
-- ============================================
/*
sys_refresh_token表说明：
- 用于存储用户的RefreshToken，作为Redis的备份
- 每个用户只保留一个有效的RefreshToken（通过唯一索引保证）
- 支持多设备登录时，新登录会覆盖旧的RefreshToken
- 定期清理过期Token（通过expire_time索引）

sys_permission_audit_log表说明：
- 记录所有权限相关的操作日志
- action_type分类：
  * CHECK_FAIL: 权限验证失败（最常用）
  * CONFIG_CHANGE: 权限配置变更（管理员修改权限）
  * SENSITIVE_OP: 敏感操作记录
- 支持按用户、时间、操作类型等多维度查询
- 建议定期归档或清理90天前的数据

索引说明：
- 所有索引都是为了提升查询性能
- create_time索引同时用于范围查询和定期清理
- 复合索引可根据实际查询场景优化
*/

-- ============================================
-- 5. 验证表创建
-- ============================================
SELECT
    TABLE_NAME,
    TABLE_COMMENT,
    TABLE_ROWS,
    CREATE_TIME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('sys_refresh_token', 'sys_permission_audit_log');

-- 显示表结构
SHOW CREATE TABLE sys_refresh_token;
SHOW CREATE TABLE sys_permission_audit_log;
