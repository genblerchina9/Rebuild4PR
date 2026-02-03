package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限审计日志实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
@TableName("sys_permission_audit_log")
public class SysPermissionAuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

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

    private LocalDateTime createTime;
}
