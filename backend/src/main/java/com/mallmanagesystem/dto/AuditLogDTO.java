package com.mallmanagesystem.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 审计日志数据传输对象
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
@Builder
public class AuditLogDTO {

    private Long userId;

    private String username;

    private String actionType;

    private String resourceType;

    private String operationType;

    private String requiredPermission;

    private String requestUri;

    private String requestMethod;

    private String requestParams;

    private String requestIp;

    private String userAgent;

    private String errorMessage;
}
