package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 用户资源权限DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-30
 */
@Data
public class UserResourcePermissionDTO {

    /**
     * 权限ID
     */
    private Long id;

    /**
     * 用户ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 用户名（非数据库字段，用于显示）
     */
    private String username;

    /**
     * 用户真实姓名（非数据库字段，用于显示）
     */
    private String userRealname;

    /**
     * 资源类型
     */
    @NotBlank(message = "资源类型不能为空")
    private String resourceType;

    /**
     * 资源ID
     */
    @NotNull(message = "资源ID不能为空")
    private Long resourceId;

    /**
     * 权限类型
     */
    @NotBlank(message = "权限类型不能为空")
    private String permissionType;

    /**
     * 授权人ID
     */
    private Long grantedBy;

    /**
     * 授权人用户名（非数据库字段，用于显示）
     */
    private String grantedByUsername;

    /**
     * 授权人真实姓名（非数据库字段，用于显示）
     */
    private String grantedByRealname;

    /**
     * 授权时间
     */
    private LocalDateTime grantedTime;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 状态：0停用 1正常
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 批量资源ID列表（用于批量授权）
     */
    private java.util.List<Long> resourceIds;
}