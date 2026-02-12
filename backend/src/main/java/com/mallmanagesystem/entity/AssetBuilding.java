package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 建筑物实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_building")
public class AssetBuilding implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 建筑物ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 建筑物名称
     */
    @TableField("building_name")
    private String buildingName;

    /**
     * 建筑物编码
     */
    @TableField("building_code")
    private String buildingCode;

    /**
     * 建筑物类型（MALL购物中心 OFFICE办公楼 OTHER其他）
     */
    @TableField("building_type")
    private String buildingType;

    /**
     * 总面积
     */
    @TableField("total_area")
    private BigDecimal totalArea;

    /**
     * 楼层数
     */
    @TableField("floor_count")
    private Integer floorCount;

    /**
     * 地址
     */
    @TableField("address")
    private String address;

    /**
     * 建成年份
     */
    @TableField("construction_year")
    private Integer constructionYear;

    /**
     * 建筑结构
     */
    @TableField("structure_type")
    private String structureType;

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
     * 所属组织ID（映射 primary_dept_id 字段）
     */
    @TableField("primary_dept_id")
    private Long orgId;
}