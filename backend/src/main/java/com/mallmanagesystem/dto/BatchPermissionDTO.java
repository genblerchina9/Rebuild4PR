package com.mallmanagesystem.dto;

import lombok.Data;

import java.util.List;

/**
 * 批量权限分配DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-27
 */
@Data
public class BatchPermissionDTO {

    /**
     * 角色权限映射列表
     */
    private List<RolePermissionDTO> rolePermissions;
}