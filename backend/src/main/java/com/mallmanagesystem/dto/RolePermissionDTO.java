package com.mallmanagesystem.dto;

import lombok.Data;

import java.util.List;

/**
 * 角色权限分配DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Data
public class RolePermissionDTO {

    /**
     * 角色ID
     */
    private Long roleId;

    /**
     * 菜单ID列表
     */
    private List<Long> menuIds;
}