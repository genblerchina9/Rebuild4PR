package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.service.ISalesReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AI Function: 销售额查询
 * <p>
 * 查询指定月份的销售上报统计数据（各状态数量 + 未上报数）。
 *
 * @author system
 * @since 2026-04-23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetSalesReportFunction implements AiFunction {

    private final ISalesReportService salesReportService;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    public String getName() {
        return "get_sales_report";
    }

    @Override
    public String getDescription() {
        return "查询指定月份的销售额统计数据，包括各状态上报数量和未上报商户数";
    }

    @Override
    public String getParameterSchema() {
        return "{" +
                "\"type\":\"object\"," +
                "\"properties\":{" +
                    "\"period\":{" +
                        "\"type\":\"string\"," +
                        "\"description\":\"查询月份，格式 yyyy-MM，默认当月\"" +
                    "}" +
                "}," +
                "\"required\":[]" +
                "}";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            String period = params != null && params.containsKey("period")
                    ? (String) params.get("period")
                    : LocalDate.now().format(MONTH_FMT);

            Map<String, Long> statistics = salesReportService.getStatistics(period);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("period", period);
            data.put("statistics", statistics);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("执行 get_sales_report 失败", e);
            return AiFunctionResult.error("查询销售统计失败: " + e.getMessage());
        }
    }

    @Override
    public String getRequiredPermission() {
        return "sales:report:list";
    }
}
