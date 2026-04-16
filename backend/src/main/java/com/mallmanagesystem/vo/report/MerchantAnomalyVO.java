package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 租户经营异动监控VO
 */
@Data
public class MerchantAnomalyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 健康度分布: HEALTHY / WARNING / CRITICAL */
    private List<HealthDistribution> healthDistribution;

    /** 销售下滑租户列表 */
    private List<AnomalyMerchant> decliningMerchants;

    /** 坪效预警租户列表 */
    private List<AnomalyMerchant> lowEfficiencyWarnings;

    @Data
    public static class HealthDistribution implements Serializable {
        private static final long serialVersionUID = 1L;
        private String status;
        private Integer count;
    }

    @Data
    public static class AnomalyMerchant implements Serializable {
        private static final long serialVersionUID = 1L;
        private String merchantName;
        private String brandName;
        private String shopName;
        private String floorName;
        private String businessType;
        private BigDecimal currentSales;
        private BigDecimal previousSales;
        private BigDecimal changeRate;
        private BigDecimal efficiency;
        private String anomalyType;
    }
}
