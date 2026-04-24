package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.service.IWorkOrderService;
import com.mallmanagesystem.vo.WorkOrderStatisticsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI Function: 工单统计
 * <p>
 * 查询工单统计数据，包括各状态数量、今日新建/完成数、超时数等。
 *
 * @author system
 * @since 2026-04-23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetWorkOrderStatsFunction implements AiFunction {

    private final IWorkOrderService workOrderService;

    @Override
    public String getName() {
        return "get_work_order_stats";
    }

    @Override
    public String getDescription() {
        return "查询工单统计数据，包括各状态数量、今日新建完成数、超时数和紧急工单数";
    }

    @Override
    public String getParameterSchema() {
        return "{" +
                "\"type\":\"object\"," +
                "\"properties\":{" +
                    "\"period\":{" +
                        "\"type\":\"string\"," +
                        "\"description\":\"查询月份，格式 yyyy-MM，默认当月（当前版本查询全局统计）\"" +
                    "}" +
                "}," +
                "\"required\":[]" +
                "}";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            WorkOrderStatisticsVO stats = workOrderService.getStatistics();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("totalCount", stats.getTotalCount());
            data.put("pendingCount", stats.getPendingCount());
            data.put("processingCount", stats.getProcessingCount());
            data.put("completedCount", stats.getCompletedCount());
            data.put("overdueCount", stats.getOverdueCount());
            data.put("todayCreated", stats.getTodayCreated());
            data.put("todayCompleted", stats.getTodayCompleted());
            data.put("urgentCount", stats.getUrgentCount());

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("执行 get_work_order_stats 失败", e);
            return AiFunctionResult.error("查询工单统计失败: " + e.getMessage());
        }
    }

    @Override
    public String getRequiredPermission() {
        return "work:order:list";
    }
}
