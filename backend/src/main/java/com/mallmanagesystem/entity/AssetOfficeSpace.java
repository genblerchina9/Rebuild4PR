package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 写字间实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_office_space")
public class AssetOfficeSpace implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 写字间ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 写字间编码
     */
    @TableField("office_code")
    private String officeCode;

    /**
     * 写字间名称
     */
    @TableField("office_name")
    private String officeName;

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
     * 管理部门ID
     */
    @TableField("dept_id")
    private Long deptId;

    /**
     * 写字间类型（STANDARD标准间 OPEN_PLAN开放式 SUITE套间）
     */
    @TableField("office_type")
    private String officeType;

    /**
     * 面积
     */
    @TableField("area")
    private BigDecimal area;

    /**
     * 可租面积
     */
    @TableField("rentable_area")
    private BigDecimal rentableArea;

    /**
     * 位置信息（JSON格式）
     */
    @TableField("position")
    private String position;

    /**
     * 业态ID
     */
    @TableField("business_type_id")
    private Long businessTypeId;

    /**
     * 规划业态
     */
    @TableField("planned_business")
    private String plannedBusiness;

    /**
     * 最低租金
     */
    @TableField("min_rent")
    private BigDecimal minRent;

    /**
     * 标准租金
     */
    @TableField("standard_rent")
    private BigDecimal standardRent;

    /**
     * 物业费
     */
    @TableField("management_fee")
    private BigDecimal managementFee;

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
     * 所属组织ID
     */
    @TableField("primary_dept_id")
    private Long orgId;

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
