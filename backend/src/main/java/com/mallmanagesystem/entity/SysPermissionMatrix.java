package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 权限矩阵实体类
 * 用于存储用户/角色对特定资源类型的操作权限配置
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_permission_matrix")
public class SysPermissionMatrix {

    /**
     * 权限矩阵ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 主体类型：USER用户/ROLE角色
     */
    @TableField("subject_type")
    private String subjectType;

    /**
     * 主体ID：用户ID或角色ID
     */
    @TableField("subject_id")
    private Long subjectId;

    /**
     * 资源类型：DEPT/ASSET/MERCHANT/CONTRACT等
     */
    @TableField("resource_type")
    private String resourceType;

    /**
     * 操作类型：CREATE/READ/UPDATE/DELETE/EXPORT等
     */
    @TableField("operation_type")
    private String operationType;

    /**
     * 权限范围：1全部数据 2自定义数据 3本部门数据 4本部门及以下 5个人数据
     */
    @TableField("permission_scope")
    private Integer permissionScope;

    /**
     * 自定义权限范围配置（JSON格式）
     */
    @TableField("custom_scope_config")
    private String customScopeConfig;

    /**
     * 权限描述
     */
    @TableField("description")
    private String description;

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
     * 主体类型枚举
     */
    public enum SubjectType {
        USER("用户", "USER"),
        ROLE("角色", "ROLE");

        private final String name;
        private final String code;

        SubjectType(String name, String code) {
            this.name = name;
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public String getCode() {
            return code;
        }

        public static SubjectType getByCode(String code) {
            for (SubjectType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 操作类型枚举
     */
    public enum OperationType {
        CREATE("创建", "CREATE"),
        READ("查询", "READ"),
        UPDATE("更新", "UPDATE"),
        DELETE("删除", "DELETE"),
        EXPORT("导出", "EXPORT"),
        IMPORT("导入", "IMPORT"),
        APPROVE("审核", "APPROVE"),
        REJECT("驳回", "REJECT");

        private final String name;
        private final String code;

        OperationType(String name, String code) {
            this.name = name;
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public String getCode() {
            return code;
        }

        public static OperationType getByCode(String code) {
            for (OperationType type : values()) {
                if (type.getCode().equals(code)) {
                    return type;
                }
            }
            return null;
        }
    }

    /**
     * 权限范围枚举
     */
    public enum PermissionScope {
        ALL_DATA(1, "全部数据权限"),
        CUSTOM_DATA(2, "自定义数据权限"),
        OWN_DEPT(3, "本部门数据权限"),
        OWN_AND_CHILD_DEPT(4, "本部门及以下数据权限"),
        PERSONAL_DATA(5, "个人数据权限");

        private final Integer code;
        private final String name;

        PermissionScope(Integer code, String name) {
            this.code = code;
            this.name = name;
        }

        public Integer getCode() {
            return code;
        }

        public String getName() {
            return name;
        }

        public static PermissionScope getByCode(Integer code) {
            for (PermissionScope scope : values()) {
                if (scope.getCode().equals(code)) {
                    return scope;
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
     * 获取主体类型名称
     */
    public String getSubjectTypeName() {
        SubjectType type = SubjectType.getByCode(this.subjectType);
        return type != null ? type.getName() : "未知";
    }

    /**
     * 获取操作类型名称
     */
    public String getOperationTypeName() {
        OperationType type = OperationType.getByCode(this.operationType);
        return type != null ? type.getName() : "未知";
    }

    /**
     * 获取权限范围名称
     */
    public String getPermissionScopeName() {
        PermissionScope scope = PermissionScope.getByCode(this.permissionScope);
        return scope != null ? scope.getName() : "未知";
    }

    /**
     * 获取唯一标识（用于权限检查的缓存key）
     */
    public String getUniqueKey() {
        return String.format("%s:%s:%s:%s", subjectType, subjectId, resourceType, operationType);
    }
}