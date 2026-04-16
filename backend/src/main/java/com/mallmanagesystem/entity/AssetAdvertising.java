package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 广告位实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_advertising")
public class AssetAdvertising implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 广告位ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 广告位编码
     */
    @TableField("advertising_code")
    private String advertisingCode;

    /**
     * 广告位名称
     */
    @TableField("advertising_name")
    private String advertisingName;

    /**
     * 建筑物ID
     */
    @TableField("building_id")
    private Long buildingId;

    /**
     * 楼层ID
     */
    @TableField("floor_id")
    private Long floorId;

    /**
     * 位置描述（JSON格式，包含坐标信息）
     */
    @TableField("position")
    private String position;

    /**
     * 广告位类型（INDOOR室内 OUTDOOR室外 ELEVATOR电梯 COMMON_AREA公共区域）
     */
    @TableField("advertising_type")
    private String advertisingType;

    /**
     * 展示形式（STATIC静态 DIGITAL数字 LED屏）
     */
    @TableField("display_type")
    private String displayType;

    /**
     * 宽度（米）
     */
    @TableField("width")
    private BigDecimal width;

    /**
     * 高度（米）
     */
    @TableField("height")
    private BigDecimal height;

    /**
     * 面积
     */
    @TableField("area")
    private BigDecimal area;

    /**
     * 计租面积
     */
    @TableField("rentable_area")
    private BigDecimal rentableArea;

    /**
     * 月费用
     */
    @TableField("monthly_fee")
    private BigDecimal monthlyFee;

    /**
     * 状态（AVAILABLE可租 RENTED已租 MAINTENANCE维护中 RESERVED预留）
     */
    @TableField("status")
    private String status;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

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
     * 所属组织ID（映射 primary_dept_id 字段）
     */
    @TableField("primary_dept_id")
    private Long orgId;

    /**
     * 管理部门ID
     */
    @TableField("dept_id")
    private Long deptId;

    /**
     * 关联的建筑物信息
     */
    @TableField(exist = false)
    private AssetBuilding building;

    /**
     * 关联的楼层信息
     */
    @TableField(exist = false)
    private AssetFloor floor;
}
