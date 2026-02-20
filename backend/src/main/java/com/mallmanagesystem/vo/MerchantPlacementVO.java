package com.mallmanagesystem.vo;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 品牌落位VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-18
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MerchantPlacementVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID
     */
    private Long id;

    /**
     * 铺位ID
     */
    private Long shopId;

    /**
     * 铺位名称
     */
    private String shopName;

    /**
     * 铺位编码
     */
    private String shopCode;

    /**
     * 铺位面积
     */
    private BigDecimal shopArea;

    /**
     * 建筑物ID
     */
    private Long buildingId;

    /**
     * 建筑物名称
     */
    private String buildingName;

    /**
     * 楼层ID
     */
    private Long floorId;

    /**
     * 楼层名称
     */
    private String floorName;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌名称
     */
    private String brandName;

    /**
     * 品牌logo
     */
    private String brandLogo;

    /**
     * 品牌等级
     */
    private String brandLevel;

    /**
     * 品牌类型
     */
    private String brandType;

    /**
     * 业态ID
     */
    private Long businessTypeId;

    /**
     * 业态名称
     */
    private String businessTypeName;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 是否已落位
     */
    private Boolean placed;

    /**
     * 落位类型
     */
    private String placementType;

    /**
     * 来源类型
     */
    private String sourceType;

    /**
     * 来源ID
     */
    private Long sourceId;

    /**
     * 落位状态
     */
    private String placementStatus;

    /**
     * 落位状态名称
     */
    private String placementStatusName;

    /**
     * 计划开始日期
     */
    private LocalDate startDate;

    /**
     * 计划结束日期
     */
    private LocalDate endDate;

    /**
     * 拟议租金
     */
    private BigDecimal proposedRent;

    /**
     * 实际租金
     */
    private BigDecimal actualRent;

    /**
     * 落位面积
     */
    private BigDecimal placementArea;

    /**
     * 审批状态
     */
    private String approvalStatus;

    /**
     * 审批状态名称
     */
    private String approvalStatusName;

    /**
     * 审批人
     */
    private String approvalBy;

    /**
     * 审批时间
     */
    private LocalDateTime approvalTime;

    /**
     * 审批备注
     */
    private String approvalRemark;

    /**
     * 可视化配置
     */
    private String visualConfig;

    /**
     * X坐标
     */
    private BigDecimal positionX;

    /**
     * Y坐标
     */
    private BigDecimal positionY;

    /**
     * 启用状态
     */
    private Integer statusFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建者
     */
    private String createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
}
