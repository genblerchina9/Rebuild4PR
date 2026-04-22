package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 楼层实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_floor")
public class AssetFloor implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 楼层ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 建筑物ID
     */
    @TableField("building_id")
    private Long buildingId;

    /**
     * 楼层名称
     */
    @TableField("floor_name")
    private String floorName;

    /**
     * 楼层编码
     */
    @TableField("floor_code")
    private String floorCode;

    /**
     * 楼层号
     */
    @TableField("floor_number")
    private Integer floorNumber;

    /**
     * 楼层总面积
     */
    @TableField("total_area")
    private BigDecimal totalArea;

    /**
     * 可租面积
     */
    @TableField("rentable_area")
    private BigDecimal rentableArea;

    /**
     * 主要业态
     */
    @TableField("main_business_type")
    private String mainBusinessType;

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
     * 底图SVG内容（可视化底图）
     */
    @TableField("bg_svg_content")
    private String bgSvgContent;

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
}