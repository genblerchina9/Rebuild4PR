package com.mallmanagesystem.vo.report;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 物业工单统计报表VO
 */
@Data
public class WorkOrderStatisticsVO {

    /** 工单总量 */
    private Integer totalCount;

    /** 待处理数(PENDING) */
    private Integer pendingCount;

    /** 已派单数(ASSIGNED) */
    private Integer assignedCount;

    /** 处理中数(IN_PROGRESS) */
    private Integer inProgressCount;

    /** 已完成数(COMPLETED) */
    private Integer completedCount;

    /** 已关闭数(CLOSED) */
    private Integer closedCount;

    /** 已取消数(CANCELLED) */
    private Integer cancelledCount;

    /** 平均处理时长(小时) */
    private BigDecimal avgHandlingHours;

    /** 按时完成率(%) */
    private BigDecimal onTimeRate;

    /** 响应率(%) - 已接单/已派单 */
    private BigDecimal responseRate;

    /** 状态分布列表 */
    private List<StatusCount> statusDistribution;

    /** 工单明细列表 */
    private List<WorkOrderDetail> details;

    @Data
    public static class StatusCount {
        private String status;
        private String statusName;
        private Integer count;
    }

    @Data
    public static class WorkOrderDetail {
        private Long id;
        private String orderNo;
        private String orderTypeName;
        private String subtype;
        private String priorityName;
        private String statusName;
        private String sourceName;
        private String buildingName;
        private String floorName;
        private String shopName;
        private String creatorName;
        private String assignedName;
        private String createTime;
        private String completedTime;
        private BigDecimal handlingHours;
    }
}
