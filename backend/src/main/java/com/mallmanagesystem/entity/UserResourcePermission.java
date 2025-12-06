package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户资源操作权限表
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("user_resource_permission")
public class UserResourcePermission {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID
     */
    @TableField("user_id")
    private Long userId;

    /**
     * 资源类型
     */
    @TableField("resource_type")
    private String resourceType;

    /**
     * 资源ID
     */
    @TableField("resource_id")
    private Long resourceId;

    /**
     * 权限类型（VIEW查看 EDIT编辑 DELETE删除 ASSIGN分配 APPROVE审批 RENT租赁）
     */
    @TableField("permission_type")
    private String permissionType;

    /**
     * 授权人ID
     */
    @TableField("granted_by")
    private Long grantedBy;

    /**
     * 授权时间
     */
    @TableField("granted_time")
    private LocalDateTime grantedTime;

    /**
     * 过期时间
     */
    @TableField("expire_time")
    private LocalDateTime expireTime;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    // 关联用户信息（非数据库字段）
    @TableField(exist = false)
    private SysUser user;

    // 授权人信息（非数据库字段）
    @TableField(exist = false)
    private SysUser grantedByUser;

    // 资源信息（非数据库字段，根据resourceType动态填充）
    @TableField(exist = false)
    private Object resourceInfo;
}