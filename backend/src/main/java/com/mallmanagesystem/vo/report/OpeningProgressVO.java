package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 开业筹备进度VO
 */
@Data
public class OpeningProgressVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 总筹备数 */
    private Integer totalCount;

    /** 装修中数 */
    private Integer renovatingCount;

    /** 待验收数 */
    private Integer pendingAcceptanceCount;

    /** 待开业数 */
    private Integer pendingOpeningCount;

    /** 已开业数 */
    private Integer openedCount;

    /** 开业率 */
    private BigDecimal openingRate;

    /** 筹备进度分布 */
    private List<StatusCount> statusDistribution;

    /** 明细列表 */
    private List<RenovationDetail> details;

    @Data
    public static class StatusCount implements Serializable {
        private static final long serialVersionUID = 1L;
        private String status;
        private String statusName;
        private Integer count;
    }

    @Data
    public static class RenovationDetail implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private String shopName;
        private String merchantName;
        private String brandName;
        private String renovationType;
        private String plannedStartDate;
        private String plannedEndDate;
        private String actualStartDate;
        private String actualEndDate;
        private String openingDate;
        private Integer scheduleDeviation;
        private String status;
        private String statusName;
    }
}
