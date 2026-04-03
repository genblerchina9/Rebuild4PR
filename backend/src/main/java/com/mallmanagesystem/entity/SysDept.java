package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 系统部门实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("sys_dept")
public class SysDept {

    /**
     * 部门ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 父部门ID
     */
    @TableField("parent_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;

    /**
     * 部门名称
     */
    @TableField("dept_name")
    private String deptName;

    /**
     * 部门编码
     */
    @TableField("dept_code")
    private String deptCode;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 负责人
     */
    @TableField("leader")
    private String leader;

    /**
     * 联系电话
     */
    @TableField("phone")
    private String phone;

    /**
     * 邮箱
     */
    @TableField("email")
    private String email;

    /**
     * 部门类型（HEADQUARTERS总部 PROJECT项目 STORE门店 NORMAL普通部门
     *          SALES销售部门 PURCHASE采购部门 WAREHOUSE仓储部门 FINANCE财务部门 OPERATION运营部门）
     * @see com.mallmanagesystem.enums.DeptCategoryEnum
     */
    @TableField("dept_category")
    private String deptCategory;

    /**
     * 是否末级部门（0否 1是）- 末级部门不允许创建子部门
     */
    @TableField("is_leaf")
    private Integer isLeaf;

    /**
     * 关联的组织ID（如果是项目/门店类型）
     */
    @TableField("org_id")
    private Long orgId;

    /**
     * 状态（0停用 1正常）
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志（0未删除 1已删除）
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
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

    /**
     * 子部门列表（非数据库字段）
     */
    @TableField(exist = false)
    private java.util.List<SysDept> children;
}