package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 建筑物信息DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
public class AssetBuildingDTO {

    /**
     * 建筑物ID
     */
    private Long id;

    /**
     * 建筑物名称
     */
    @NotBlank(message = "建筑物名称不能为空")
    @Size(min = 2, max = 100, message = "建筑物名称长度必须在2-100个字符之间")
    private String buildingName;

    /**
     * 建筑物编码
     */
    @NotBlank(message = "建筑物编码不能为空")
    @Size(min = 2, max = 50, message = "建筑物编码长度必须在2-50个字符之间")
    private String buildingCode;

    /**
     * 建筑物类型（MALL购物中心 OFFICE办公楼 OTHER其他）
     */
    @NotBlank(message = "建筑物类型不能为空")
    private String buildingType;

    /**
     * 总面积
     */
    @DecimalMin(value = "0.00", message = "总面积不能小于0")
    private BigDecimal totalArea;

    /**
     * 建筑物楼层数
     */
    @Min(value = 0, message = "楼层数不能小于0")
    private Integer floorCount;

    /**
     * 地址
     */
    @Size(max = 200, message = "地址长度不能超过200个字符")
    private String address;

    /**
     * 建成年份
     */
    @Min(value = 1900, message = "建成年份不能小于1900")
    @Max(value = 2100, message = "建成年份不能大于2100")
    private Integer constructionYear;

    /**
     * 建筑结构
     */
    @Size(max = 50, message = "建筑结构长度不能超过50个字符")
    private String structureType;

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
     * 楼层列表（非数据库字段，用于显示）
     */
    private Object floorList;

    /**
     * 实际楼层数量（非数据库字段，用于统计）
     */
    private Integer actualFloorCount;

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