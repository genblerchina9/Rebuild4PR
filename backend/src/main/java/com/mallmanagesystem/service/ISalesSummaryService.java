package com.mallmanagesystem.service;

import java.time.LocalDate;

/**
 * 销售日级快照服务（spec §4.2）。
 */
public interface ISalesSummaryService {

    /**
     * 为指定日期生成快照。先删除该日期既有快照，再从 sales_record/sales_item 聚合写入。
     * @return 写入行数
     */
    int snapshotForDate(LocalDate saleDate);

    /**
     * 为昨天生成快照（T+1 跑批入口）。
     * @return 写入行数
     */
    int snapshotYesterday();
}
