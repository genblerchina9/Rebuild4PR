package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 广告位经营分析报表VO
 */
@Data
public class AdvertisingAnalysisVO {

    /** 按广告位类型分布(INDOOR/OUTDOOR/ELEVATOR/COMMON_AREA) */
    private List<DimensionCount> byAdvertisingType;

    /** 按展示形式分布(STATIC/DIGITAL/LED) */
    private List<DimensionCount> byDisplayType;

    /** 按楼栋分布 */
    private List<DimensionCount> byBuilding;

    /** 月租收入TOP10 */
    private List<AdSpaceTop> topByRent;

    /** 各楼层广告位数量 */
    private List<DimensionCount> byFloor;

    @Data
    public static class DimensionCount {
        private String name;
        private Integer count;
        private BigDecimal area;
        private BigDecimal monthlyRent;
        private BigDecimal ratio;
    }

    @Data
    public static class AdSpaceTop {
        private Long id;
        private String advertisingName;
        private String advertisingCode;
        private String buildingName;
        private String floorName;
        private String advertisingTypeName;
        private String displayTypeName;
        private BigDecimal area;
        private BigDecimal monthlyFee;
    }
}
