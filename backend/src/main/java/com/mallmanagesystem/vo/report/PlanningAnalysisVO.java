package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 业态规划及落位分析VO
 */
@Data
public class PlanningAnalysisVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** KPI指标 */
    private Kpi kpi;

    /** 业态规划vs实际对比（按楼层分组） */
    private List<FloorBizComparison> floorBizComparison;

    /** 楼层业态面积分布（堆叠图数据） */
    private FloorBizStacked floorBizStacked;

    /** 品牌落位状态分布 */
    private List<PlacementStatusCount> placementStatusDistribution;

    /** 品牌等级分布 */
    private List<BrandLevelCount> brandLevelDistribution;

    /** 明细表格数据 */
    private List<FloorBizDetail> tableData;

    // ==================== KPI ====================
    @Data
    public static class Kpi implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 总铺位数 */
        private Integer totalShops;
        /** 规划完成率(%) */
        private BigDecimal completionRate;
        /** 业态覆盖率(%) */
        private BigDecimal coverageRate;
        /** 首选品牌占比(%) */
        private BigDecimal primaryPlacementRate;
        /** 平均规划偏差(%) */
        private BigDecimal avgDeviation;
        /** 已落位品牌数 */
        private Integer placedCount;
    }

    // ==================== 楼层业态对比（分组柱状图） ====================
    @Data
    public static class FloorBizComparison implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 楼层名称 */
        private String floorName;
        /** 各业态对比项 */
        private List<FloorBizItem> items;
    }

    @Data
    public static class FloorBizItem implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 业态名称 */
        private String businessTypeName;
        /** 业态颜色 */
        private String businessTypeColor;
        /** 规划占比(%) */
        private BigDecimal targetRatio;
        /** 实际占比(%) */
        private BigDecimal actualRatio;
    }

    // ==================== 楼层业态面积分布（堆叠图） ====================
    @Data
    public static class FloorBizStacked implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 楼层列表 */
        private List<String> floors;
        /** 规划面积系列 */
        private List<BizSeries> planned;
        /** 实际面积系列 */
        private List<BizSeries> actual;
    }

    @Data
    public static class BizSeries implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 业态名称 */
        private String businessType;
        /** 各楼层数据（与floors一一对应） */
        private List<BigDecimal> data;
    }

    // ==================== 落位状态分布 ====================
    @Data
    public static class PlacementStatusCount implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 状态码 */
        private String status;
        /** 状态显示名 */
        private String statusName;
        /** 数量 */
        private Integer count;
    }

    // ==================== 品牌等级分布 ====================
    @Data
    public static class BrandLevelCount implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 等级码 */
        private String level;
        /** 等级显示名 */
        private String levelName;
        /** 数量 */
        private Integer count;
    }

    // ==================== 明细表格 ====================
    @Data
    public static class FloorBizDetail implements Serializable {
        private static final long serialVersionUID = 1L;
        /** 楼层ID */
        private Long floorId;
        /** 楼层名称 */
        private String floorName;
        /** 业态ID */
        private Long businessTypeId;
        /** 业态名称 */
        private String businessTypeName;
        /** 业态颜色 */
        private String businessTypeColor;
        /** 规划铺位数 */
        private Integer targetCount;
        /** 实际铺位数 */
        private Integer actualCount;
        /** 完成率(%) */
        private BigDecimal completionRate;
        /** 规划面积(㎡) */
        private BigDecimal targetArea;
        /** 实际面积(㎡) */
        private BigDecimal actualArea;
        /** 面积达成率(%) */
        private BigDecimal areaAchieveRate;
        /** 规划占比(%) */
        private BigDecimal targetRatio;
        /** 实际占比(%) */
        private BigDecimal currentRatio;
        /** 偏差值(%)：实际占比 - 规划占比 */
        private BigDecimal deviation;
        /** 状态：ON_TRACK / OFF_TRACK / CRITICAL */
        private String status;
    }
}
