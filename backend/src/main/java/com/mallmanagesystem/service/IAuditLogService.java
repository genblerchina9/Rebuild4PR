package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.AuditLogDTO;

/**
 * 审计日志服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public interface IAuditLogService {

    /**
     * 记录权限验证失败日志（异步）
     */
    void logPermissionCheckFail(AuditLogDTO dto);

    /**
     * 记录权限配置变更日志（异步）
     */
    void logPermissionConfigChange(AuditLogDTO dto);

    /**
     * 记录敏感操作日志（异步）
     */
    void logSensitiveOperation(AuditLogDTO dto);
}
