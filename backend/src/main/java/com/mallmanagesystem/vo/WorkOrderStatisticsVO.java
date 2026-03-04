package com.mallmanagesystem.vo;

import lombok.Data;

/**
 * 工单统计VO
 *
 * @author system
 * @since 2026-03-03
 */
@Data
public class WorkOrderStatisticsVO {

    /** 总数 */
    private int totalCount;
    /** 待处理(PENDING+POOL) */
    private int pendingCount;
    /** 处理中(ASSIGNED+PROCESSING+SUSPENDED) */
    private int processingCount;
    /** 已完成(COMPLETED+VERIFIED+CLOSED) */
    private int completedCount;
    /** 超时(超过deadline未完成) */
    private int overdueCount;
    /** 今日新建 */
    private int todayCreated;
    /** 今日完成 */
    private int todayCompleted;
    /** 紧急工单 */
    private int urgentCount;
}
