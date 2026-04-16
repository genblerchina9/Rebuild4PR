package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 车位实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_parking")
public class AssetParking implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 车位ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 车位编码
     */
    @TableField("parking_code")
    private String parkingCode;

    /**
     * 车位名称
     */
    @TableField("parking_name")
    private String parkingName;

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
     * 停车区域
     */
    @TableField("parking_area")
    private String parkingArea;

    /**
     * 车位类型（NORMAL普通 DISABLED无障碍 VIP贵宾 ELECTRIC充电）
     */
    @TableField("parking_type")
    private String parkingType;

    /**
     * 计租面积
     */
    @TableField("rentable_area")
    private BigDecimal rentableArea;

    /**
     * 楼层号
     */
    @TableField("floor_number")
    private String floorNumber;

    /**
     * 区域编号
     */
    @TableField("section")
    private String section;

    /**
     * 位置描述（JSON格式，包含坐标信息）
     */
    @TableField("position")
    private String position;

    /**
     * 月租金
     */
    @TableField("monthly_fee")
    private BigDecimal monthlyFee;

    /**
     * 状态（AVAILABLE可用 RENTED已租 MAINTENANCE维护中）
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
