package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 商户旅程VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantJourneyVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long merchantId;
    private String merchantName;
    private String brandName;
    private String brandLogo;
    /** 当前阶段: RECRUITING/NEGOTIATING/INTENTION/CONTRACTING/OPERATING/EXITED */
    private String currentStatus;
    private LocalDate firstContactDate;
    private List<String> relatedShops;
    private Integer contractCount;
    private List<MerchantJourneyStageVO> stages;
    private SalesSummaryVO salesSummary;
}
