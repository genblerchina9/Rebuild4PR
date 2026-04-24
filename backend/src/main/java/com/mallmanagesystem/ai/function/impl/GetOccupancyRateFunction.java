package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.service.IReportService;
import com.mallmanagesystem.vo.report.LeaseRateVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Function: 出租率查询
 * <p>
 * 调用 IReportService.getLeaseRateAnalysis() 获取整体出租率数据，
 * 从 byFloor 汇总计算总铺位数、已租铺位数和出租率。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetOccupancyRateFunction implements AiFunction {

    private final IReportService reportService;

    @Override
    public String getName() {
        return "get_occupancy_rate";
    }

    @Override
    public String getDescription() {
        return "查询商场整体出租率，包括总铺位数、已租铺位数和出租率百分比";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{"
                + "\"period\":{\"type\":\"string\",\"description\":\"统计月份，格式 yyyy-MM，如 2026-04，不传则查询最新数据\"}"
                + "},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "report:asset:ledger";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            Map<String, Object> queryParams = new HashMap<>();
            if (params != null && params.get("period") != null) {
                queryParams.put("period", params.get("period"));
            }

            Map<String, Object> leaseRateData = reportService.getLeaseRateAnalysis(queryParams);
            List<?> byFloor = (List<?>) leaseRateData.get("byFloor");

            int totalShops = 0;
            int rentedShops = 0;
            BigDecimal totalArea = BigDecimal.ZERO;
            BigDecimal rentedArea = BigDecimal.ZERO;

            if (byFloor != null) {
                for (Object obj : byFloor) {
                    if (obj instanceof LeaseRateVO) {
                        LeaseRateVO item = (LeaseRateVO) obj;
                        totalShops += item.getTotalShops() != null ? item.getTotalShops() : 0;
                        rentedShops += item.getRentedShops() != null ? item.getRentedShops() : 0;
                        totalArea = totalArea.add(item.getTotalArea() != null ? item.getTotalArea() : BigDecimal.ZERO);
                        rentedArea = rentedArea.add(item.getRentedArea() != null ? item.getRentedArea() : BigDecimal.ZERO);
                    }
                }
            }

            // 计算出租率（基于面积）
            double rate = totalArea.compareTo(BigDecimal.ZERO) > 0
                    ? rentedArea.divide(totalArea, 4, RoundingMode.HALF_UP).doubleValue()
                    : 0.0;

            Map<String, Object> data = new HashMap<>();
            data.put("rate", rate);
            data.put("totalShops", totalShops);
            data.put("rentedShops", rentedShops);
            data.put("totalArea", totalArea);
            data.put("rentedArea", rentedArea);
            data.put("ratePercent", totalArea.compareTo(BigDecimal.ZERO) > 0
                    ? rentedArea.multiply(BigDecimal.valueOf(100))
                        .divide(totalArea, 1, RoundingMode.HALF_UP).doubleValue()
                    : 0.0);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询出租率失败", e);
            return AiFunctionResult.error("查询出租率失败: " + e.getMessage());
        }
    }
}
