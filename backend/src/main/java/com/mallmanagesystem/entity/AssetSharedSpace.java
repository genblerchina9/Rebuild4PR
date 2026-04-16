package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 共享空间实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_shared_space")
public class AssetSharedSpace implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 共享空间ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 空间编码
     */
    @TableField("space_code")
    private String spaceCode;

    /**
     * 空间名称
     */
    @TableField("space_name")
    private String spaceName;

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
     * 空间类型（ACTIVITY活动区 EXHIBITION展示区 CORRIDOR连廊 OTHER其他）
     */
    @TableField("space_type")
    private String spaceType;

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
     * 容量（人数）
     */
    @TableField("capacity")
    private Integer capacity;

    /**
     * 可使用时段
     */
    @TableField("available_time")
    private String availableTime;

    /**
     * 使用限制
     */
    @TableField("usage_restrictions")
    private String usageRestrictions;

    /**
     * 日费用
     */
    @TableField("daily_fee")
    private BigDecimal dailyFee;

    /**
     * 位置描述（JSON格式，包含坐标信息）
     */
    @TableField("position")
    private String position;

    /**
     * 状态（AVAILABLE可用 RESERVED已预留 MAINTENANCE维护中）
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

    @TableField(exist = false)
    private String buildingName;

    @TableField(exist = false)
    private String floorName;
}
