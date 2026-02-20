package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 楼层业态配比实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("floor_business_ratio")
public class FloorBusinessRatio implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 配比ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 楼层ID
     */
    @TableField("floor_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long floorId;

    /**
     * 业态类型ID
     */
    @TableField("business_type_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long businessTypeId;

    /**
     * 目标占比（%）
     */
    @TableField("target_ratio")
    private BigDecimal targetRatio;

    /**
     * 最低占比（%）
     */
    @TableField("min_ratio")
    private BigDecimal minRatio;

    /**
     * 最高占比（%）
     */
    @TableField("max_ratio")
    private BigDecimal maxRatio;

    /**
     * 当前实际占比（%）
     */
    @TableField("current_ratio")
    private BigDecimal currentRatio;

    /**
     * 目标面积
     */
    @TableField("target_area")
    private BigDecimal targetArea;

    /**
     * 当前面积
     */
    @TableField("current_area")
    private BigDecimal currentArea;

    /**
     * 目标铺位数
     */
    @TableField("target_count")
    private Integer targetCount;

    /**
     * 当前铺位数
     */
    @TableField("current_count")
    private Integer currentCount;

    /**
     * 年度
     */
    @TableField("year")
    private Integer year;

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

    // ========== 非数据库字段 ==========

    /**
     * 业态类型名称
     */
    @TableField(exist = false)
    private String businessTypeName;

    /**
     * 业态类型编码
     */
    @TableField(exist = false)
    private String businessTypeCode;

    /**
     * 业态类型颜色
     */
    @TableField(exist = false)
    private String businessTypeColor;

    /**
     * 楼层名称
     */
    @TableField(exist = false)
    private String floorName;

    /**
     * 偏差值（实际-目标）
     */
    @TableField(exist = false)
    private BigDecimal deviation;
}
