package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 铺位实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_shop")
public class AssetShop implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 铺位ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 铺位编码
     */
    @TableField("shop_code")
    private String shopCode;

    /**
     * 铺位名称
     */
    @TableField("shop_name")
    private String shopName;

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
     * 铺位类型（RETAIL零售 FOOD餐饮 ENTERTAINMENT娱乐 SERVICE服务）
     */
    @TableField("shop_type")
    private String shopType;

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
     * 位置描述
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
     * 关联招商政策ID
     */
    @TableField("policy_id")
    private Long policyId;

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