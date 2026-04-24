package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Map;

/**
 * 商户旅程阶段VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantJourneyStageVO implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 阶段类型: FIRST_CONTACT/INTENTION/CONTRACT_SIGNED/RENOVATION/OPERATION/EXIT */
    private String stageType;
    private LocalDate startDate;
    private LocalDate endDate;
    /** 状态: COMPLETED/IN_PROGRESS/UPCOMING */
    private String status;
    /** 阶段详情 */
    private Map<String, Object> details;
}
