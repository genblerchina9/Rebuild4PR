package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 资源管辖关系表
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("resource_department_manager")
public class ResourceDepartmentManager {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 资源类型（BUILDING、FLOOR、SHOP、ADVERTISING、SHARED_SPACE、PARKING、WAREHOUSE）
     */
    @TableField("resource_type")
    private String resourceType;

    /**
     * 资源ID
     */
    @TableField("resource_id")
    private Long resourceId;

    /**
     * 管辖部门ID
     */
    @TableField("department_id")
    private Long departmentId;

    /**
     * 管理类型（FULL全部管理 PARTIAL部分管理 SUPERVISE监督）
     */
    @TableField("manage_type")
    private String manageType;

    /**
     * 权限范围描述
     */
    @TableField("permission_scope")
    private String permissionScope;

    /**
     * 管辖开始时间
     */
    @TableField("start_time")
    private LocalDateTime startTime;

    /**
     * 管辖结束时间
     */
    @TableField("end_time")
    private LocalDateTime endTime;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志：0未删除 1已删除
     */
    @TableField("deleted")
    @TableLogic
    private Integer deleted;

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

    // 关联部门信息（非数据库字段）
    @TableField(exist = false)
    private SysDept department;

    // 资源信息（非数据库字段，根据resourceType动态填充）
    @TableField(exist = false)
    private Object resourceInfo;
}