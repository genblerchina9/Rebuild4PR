package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.service.IReportService;
import com.mallmanagesystem.vo.report.CollectionAlertVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * AI Function: 租金收入统计
 * <p>
 * 调用 IReportService.getCollectionAlert() 获取收缴数据，
 * 包括应收总额、已收总额、收缴率等。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetRentStatisticsFunction implements AiFunction {

    private final IReportService reportService;

    @Override
    public String getName() {
        return "get_rent_statistics";
    }

    @Override
    public String getDescription() {
        return "查询租金收入统计，包括应收总额、已收总额、收缴率、逾期金额等";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{"
                + "\"period\":{\"type\":\"string\",\"description\":\"统计月份，格式 yyyy-MM，如 2026-04，不传则默认当月\"}"
                + "},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "report:finance:collection";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            // 解析周期参数，默认当月
            String period;
            if (params != null && params.get("period") != null) {
                period = (String) params.get("period");
            } else {
                period = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            }

            Map<String, Object> queryParams = new HashMap<>();
            queryParams.put("period", period);

            CollectionAlertVO collection = reportService.getCollectionAlert(queryParams);

            BigDecimal totalReceivable = collection.getTotalReceivable() != null
                    ? collection.getTotalReceivable() : BigDecimal.ZERO;
            BigDecimal totalReceived = collection.getTotalReceived() != null
                    ? collection.getTotalReceived() : BigDecimal.ZERO;
            BigDecimal overdueAmount = collection.getOverdueAmount() != null
                    ? collection.getOverdueAmount() : BigDecimal.ZERO;
            Integer overdueCount = collection.getOverdueCount() != null
                    ? collection.getOverdueCount() : 0;

            double collectionRate = totalReceivable.compareTo(BigDecimal.ZERO) > 0
                    ? totalReceived.divide(totalReceivable, 4, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;

            Map<String, Object> data = new HashMap<>();
            data.put("period", period);
            data.put("totalReceivable", totalReceivable.longValue());
            data.put("totalReceived", totalReceived.longValue());
            data.put("overdueAmount", overdueAmount.longValue());
            data.put("overdueCount", overdueCount);
            data.put("collectionRate", collectionRate);
            data.put("collectionRatePercent", totalReceivable.compareTo(BigDecimal.ZERO) > 0
                    ? totalReceived.multiply(BigDecimal.valueOf(100))
                        .divide(totalReceivable, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0.0);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询租金收入统计失败", e);
            return AiFunctionResult.error("查询租金收入统计失败: " + e.getMessage());
        }
    }
}
