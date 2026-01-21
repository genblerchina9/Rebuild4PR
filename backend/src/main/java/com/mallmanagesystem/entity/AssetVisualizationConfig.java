package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 资产可视化配置实体类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("asset_visualization_config")
public class AssetVisualizationConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 配置ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 资产类型（SHOP铺位 ADVERTISING广告位 SHARED_SPACE共享空间 PARKING车位 WAREHOUSE仓库）
     */
    @TableField("asset_type")
    private String assetType;

    /**
     * 楼层ID
     */
    @TableField("floor_id")
    private Long floorId;

    /**
     * 图纸文件路径
     */
    @TableField("map_file_path")
    private String mapFilePath;

    /**
     * X坐标
     */
    @TableField("coordinate_x")
    private BigDecimal coordinateX;

    /**
     * Y坐标
     */
    @TableField("coordinate_y")
    private BigDecimal coordinateY;

    /**
     * 显示宽度
     */
    @TableField("width")
    private BigDecimal width;

    /**
     * 显示高度
     */
    @TableField("height")
    private BigDecimal height;

    /**
     * 资产ID
     */
    @TableField("asset_id")
    private Long assetId;

    /**
     * 显示颜色
     */
    @TableField("display_color")
    private String displayColor;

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
}
