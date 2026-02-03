package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.dto.AuditLogDTO;
import com.mallmanagesystem.entity.SysPermissionAuditLog;
import com.mallmanagesystem.mapper.PermissionAuditLogMapper;
import com.mallmanagesystem.service.IAuditLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 审计日志服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Slf4j
@Service
public class AuditLogServiceImpl implements IAuditLogService {

    @Autowired
    private PermissionAuditLogMapper auditLogMapper;

    @Override
    @Async("auditLogExecutor")
    public void logPermissionCheckFail(AuditLogDTO dto) {
        try {
            SysPermissionAuditLog entity = new SysPermissionAuditLog();
            BeanUtils.copyProperties(dto, entity);
            entity.setActionType("CHECK_FAIL");
            entity.setCreateTime(LocalDateTime.now());
            auditLogMapper.insert(entity);
            log.debug("记录权限验证失败日志成功, userId: {}, permission: {}", dto.getUserId(), dto.getRequiredPermission());
        } catch (Exception e) {
            log.error("记录权限验证失败日志异常", e);
        }
    }

    @Override
    @Async("auditLogExecutor")
    public void logPermissionConfigChange(AuditLogDTO dto) {
        try {
            SysPermissionAuditLog entity = new SysPermissionAuditLog();
            BeanUtils.copyProperties(dto, entity);
            entity.setActionType("CONFIG_CHANGE");
            entity.setCreateTime(LocalDateTime.now());
            auditLogMapper.insert(entity);
            log.debug("记录权限配置变更日志成功, userId: {}", dto.getUserId());
        } catch (Exception e) {
            log.error("记录权限配置变更日志异常", e);
        }
    }

    @Override
    @Async("auditLogExecutor")
    public void logSensitiveOperation(AuditLogDTO dto) {
        try {
            SysPermissionAuditLog entity = new SysPermissionAuditLog();
            BeanUtils.copyProperties(dto, entity);
            entity.setActionType("SENSITIVE_OP");
            entity.setCreateTime(LocalDateTime.now());
            auditLogMapper.insert(entity);
            log.debug("记录敏感操作日志成功, userId: {}, operation: {}", dto.getUserId(), dto.getOperationType());
        } catch (Exception e) {
            log.error("记录敏感操作日志异常", e);
        }
    }
}
