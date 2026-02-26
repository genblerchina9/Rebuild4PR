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
 * 正式落位VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-23
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FormalPlacementVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 落位ID
     */
    private Long id;

    /**
     * 正式落位编号
     */
    private String formalPlacementNo;

    /**
     * 意向ID
     */
    private Long intentionId;

    /**
     * 意向确认单编号
     */
    private String intentionConfirmNo;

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
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 业态ID
     */
    private Long businessTypeId;

    /**
     * 业态名称
     */
    private String businessTypeName;

    /**
     * 计划进场日期
     */
    private LocalDate startDate;

    /**
     * 工程要求
     */
    private String engineeringRequirements;

    /**
     * 工作流状态
     */
    private String workflowStatus;

    /**
     * 工作流状态名称
     */
    private String workflowStatusName;

    /**
     * 生效时间
     */
    private LocalDateTime effectiveTime;

    /**
     * 状态
     */
    private String status;

    /**
     * 状态名称
     */
    private String statusName;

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
