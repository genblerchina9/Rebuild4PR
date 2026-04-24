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
import java.util.HashMap;
import java.util.Map;

/**
 * AI Function: 收租率查询
 * <p>
 * 查询指定月份的收缴率数据，包括应收总额、已收总额、逾期金额、收租率等指标。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetRentCollectionRateFunction implements AiFunction {

    private final IReportService reportService;

    @Override
    public String getName() {
        return "get_rent_collection_rate";
    }

    @Override
    public String getDescription() {
        return "查询收租率及欠租预警数据，返回应收总额、已收金额、逾期金额、收租率和逾期分布";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{\"period\":{\"type\":\"string\",\"description\":\"查询月份，格式YYYY-MM，默认当月\"}}}";
    }

    @Override
    public String getRequiredPermission() {
        return "report:finance:collection";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            Map<String, Object> queryParams = new HashMap<>();
            if (params != null && params.containsKey("period")) {
                Object periodObj = params.get("period");
                if (periodObj != null && !periodObj.toString().isEmpty()) {
                    queryParams.put("period", periodObj.toString());
                }
            }

            CollectionAlertVO alert = reportService.getCollectionAlert(queryParams);

            // 计算收租率
            BigDecimal totalReceivable = alert.getTotalReceivable() != null ? alert.getTotalReceivable() : BigDecimal.ZERO;
            BigDecimal totalReceived = alert.getTotalReceived() != null ? alert.getTotalReceived() : BigDecimal.ZERO;
            BigDecimal collectionRate = BigDecimal.ZERO;
            if (totalReceivable.compareTo(BigDecimal.ZERO) > 0) {
                collectionRate = totalReceived.multiply(BigDecimal.valueOf(100))
                        .divide(totalReceivable, 1, RoundingMode.HALF_UP);
            }

            Map<String, Object> data = new HashMap<>();
            data.put("totalReceivable", totalReceivable);
            data.put("totalReceived", totalReceived);
            data.put("overdueAmount", alert.getOverdueAmount() != null ? alert.getOverdueAmount() : BigDecimal.ZERO);
            data.put("overdueCount", alert.getOverdueCount() != null ? alert.getOverdueCount() : 0);
            data.put("avgOverdueDays", alert.getAvgOverdueDays() != null ? alert.getAvgOverdueDays() : BigDecimal.ZERO);
            data.put("collectionRate", collectionRate);
            data.put("overdueBuckets", alert.getOverdueBuckets());

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询收租率失败", e);
            return AiFunctionResult.error("查询收租率失败: " + e.getMessage());
        }
    }
}
