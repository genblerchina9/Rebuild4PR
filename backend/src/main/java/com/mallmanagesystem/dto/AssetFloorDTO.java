package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 楼层信息DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
public class AssetFloorDTO {

    /**
     * 楼层ID
     */
    private Long id;

    /**
     * 建筑物ID
     */
    @NotNull(message = "建筑物ID不能为空")
    private Long buildingId;

    /**
     * 建筑物名称（非数据库字段，用于显示）
     */
    private String buildingName;

    /**
     * 楼层名称
     */
    @NotBlank(message = "楼层名称不能为空")
    @Size(min = 2, max = 50, message = "楼层名称长度必须在2-50个字符之间")
    private String floorName;

    /**
     * 楼层编码
     */
    @NotBlank(message = "楼层编码不能为空")
    @Size(min = 2, max = 20, message = "楼层编码长度必须在2-20个字符之间")
    private String floorCode;

    /**
     * 楼层号
     */
    @NotNull(message = "楼层号不能为空")
    @Min(value = -10, message = "楼层号不能小于-10")
    @Max(value = 200, message = "楼层号不能大于200")
    private Integer floorNumber;

    /**
     * 楼层总面积
     */
    @DecimalMin(value = "0.00", message = "楼层总面积不能小于0")
    private BigDecimal totalArea;

    /**
     * 可租面积
     */
    @DecimalMin(value = "0.00", message = "可租面积不能小于0")
    private BigDecimal rentableArea;

    /**
     * 主要业态
     */
    @Size(max = 100, message = "主要业态长度不能超过100个字符")
    private String mainBusinessType;

    /**
     * 显示顺序
     */
    @Min(value = 0, message = "显示顺序不能小于0")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常
     */
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值只能为0或1")
    @Max(value = 1, message = "状态值只能为0或1")
    private Integer status;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    /**
     * 铺位数量（非数据库字段，用于统计）
     */
    private Integer shopCount;

    /**
     * 已租面积（非数据库字段，用于统计）
     */
    private BigDecimal rentedArea;

    /**
     * 出租率（非数据库字段，用于统计）
     */
    private BigDecimal occupancyRate;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 创建者
     */
    private String createBy;

    /**
     * 更新者
     */
    private String updateBy;
}