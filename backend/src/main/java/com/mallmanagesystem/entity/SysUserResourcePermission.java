package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户资源权限关联表实体类
 * 用于存储用户对特定资源实例的精细化权限配置
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_user_resource_permission")
public class SysUserResourcePermission {

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.AUTO)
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
     * 权限类型：READ/WRITE/DELETE/EXPORT等
     */
    @TableField("permission_type")
    private String permissionType;

    /**
     * 授权类型：SYSTEM系统/AUTO自动/MANUAL手动
     */
    @TableField("grant_type")
    private String grantType;

    /**
     * 授权人ID
     */
    @TableField("grantor_id")
    private Long grantorId;

    /**
     * 授权时间
     */
    @TableField("grant_time")
    private LocalDateTime grantTime;

    /**
     * 过期时间（NULL表示永不过期）
     */
    @TableField("expire_time")
    private LocalDateTime expireTime;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 创建者
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 授权类型枚举
     */
    public enum GrantType {
        SYSTEM("系统", "SYSTEM"),
        AUTO("自动", "AUTO"),
        MANUAL("手动", "MANUAL");

        private final String name;
        private final String code;

        GrantType(String name, String code) {
            this.name = name;
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public String getCode() {
            return code;
        }

        public static GrantType getByCode(String code) {
            for (GrantType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 权限类型枚举
     */
    public enum PermissionType {
        READ("查询", "READ"),
        WRITE("编辑", "WRITE"),
        DELETE("删除", "DELETE"),
        EXPORT("导出", "EXPORT"),
        IMPORT("导入", "IMPORT"),
        APPROVE("审核", "APPROVE"),
        REJECT("驳回", "REJECT");

        private final String name;
        private final String code;

        PermissionType(String name, String code) {
            this.name = name;
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public String getCode() {
            return code;
        }

        public static PermissionType getByCode(String code) {
            for (PermissionType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 检查是否启用
     */
    public boolean isEnabled() {
        return Integer.valueOf(1).equals(this.status);
    }

    /**
     * 检查是否已过期
     */
    public boolean isExpired() {
        return expireTime != null && expireTime.isBefore(LocalDateTime.now());
    }

    /**
     * 检查权限是否有效（启用且未过期）
     */
    public boolean isValid() {
        return isEnabled() && !isExpired();
    }

    /**
     * 获取授权类型名称
     */
    public String getGrantTypeName() {
        GrantType type = GrantType.getByCode(this.grantType);
        return type != null ? type.getName() : "未知";
    }

    /**
     * 获取权限类型名称
     */
    public String getPermissionTypeName() {
        PermissionType type = PermissionType.getByCode(this.permissionType);
        return type != null ? type.getName() : "未知";
    }

    /**
     * 获取唯一标识
     */
    public String getUniqueKey() {
        return String.format("%s:%s:%s:%s", userId, resourceType, resourceId, permissionType);
    }
}