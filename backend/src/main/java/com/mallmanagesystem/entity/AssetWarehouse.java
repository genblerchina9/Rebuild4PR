package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 仓库实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_warehouse")
public class AssetWarehouse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 仓库ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 仓库编码
     */
    @TableField("warehouse_code")
    private String warehouseCode;

    /**
     * 仓库名称
     */
    @TableField("warehouse_name")
    private String warehouseName;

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
     * 存储类型（NORMAL常温 REFRIGERATED冷藏 FROZEN冷冻）
     */
    @TableField("storage_type")
    private String storageType;

    /**
     * 总面积
     */
    @TableField("total_area")
    private BigDecimal totalArea;

    /**
     * 可租面积
     */
    @TableField("rentable_area")
    private BigDecimal rentableArea;

    /**
     * 层高
     */
    @TableField("height")
    private BigDecimal height;

    /**
     * 载重（吨）
     */
    @TableField("load_capacity")
    private BigDecimal loadCapacity;

    /**
     * 是否有通风（0否 1是）
     */
    @TableField("has_ventilation")
    private Integer hasVentilation;

    /**
     * 是否有消防设施（0否 1是）
     */
    @TableField("has_fire_protection")
    private Integer hasFireProtection;

    /**
     * 每平米月租金
     */
    @TableField("monthly_fee_per_sqm")
    private BigDecimal monthlyFeePerSqm;

    /**
     * 位置描述（JSON格式，包含坐标信息）
     */
    @TableField("position")
    private String position;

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

    @TableField(exist = false)
    private String buildingName;

    @TableField(exist = false)
    private String floorName;
}
