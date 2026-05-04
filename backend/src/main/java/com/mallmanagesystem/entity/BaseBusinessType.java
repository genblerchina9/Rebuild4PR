package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 业态类型基础实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("base_business_type")
public class BaseBusinessType implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 业态类型ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 业态类型名称
     */
    @TableField("type_name")
    private String typeName;

    /**
     * 业态类型编码
     */
    @TableField("type_code")
    private String typeCode;

    /**
     * 父类型ID（0表示顶级）
     */
    @TableField("parent_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;

    /**
     * 层级（1=一级分类，2=二级分类...）
     */
    @TableField("level")
    private Integer level;

    /**
     * 图标
     */
    @TableField("icon")
    private String icon;

    /**
     * 颜色（用于工作台图层显示）
     */
    @TableField("color")
    private String color;

    /**
     * 描述
     */
    @TableField("description")
    private String description;

    /**
     * 默认核算方式
     */
    @TableField("default_costing_method")
    private String defaultCostingMethod;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

    /**
     * 删除标志：0未删除 1已删除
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
     * 子分类列表（非数据库字段）
     */
    @TableField(exist = false)
    private List<BaseBusinessType> children;

    /**
     * 父分类名称（非数据库字段）
     */
    @TableField(exist = false)
    private String parentName;
}
