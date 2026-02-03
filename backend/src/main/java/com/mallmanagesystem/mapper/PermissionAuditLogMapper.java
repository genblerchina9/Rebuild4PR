package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysPermissionAuditLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 权限审计日志Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Mapper
public interface PermissionAuditLogMapper extends BaseMapper<SysPermissionAuditLog> {
}
