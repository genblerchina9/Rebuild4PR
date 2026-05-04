package com.mallmanagesystem.scheduler;

import com.mallmanagesystem.service.ISalesSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 销售日级快照定时任务（spec §4.2）。
 * 每日 T+1 02:00 跑批，把昨日的 sales_record + sales_item 聚合写入 sales_summary_daily。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SalesSummaryScheduler {

    private final ISalesSummaryService salesSummaryService;

    @Scheduled(cron = "0 0 2 * * ?")
    public void runDailySnapshot() {
        try {
            int rows = salesSummaryService.snapshotYesterday();
            log.info("Daily sales snapshot completed: {} rows", rows);
        } catch (Exception e) {
            log.error("Daily sales snapshot failed", e);
        }
    }
}
