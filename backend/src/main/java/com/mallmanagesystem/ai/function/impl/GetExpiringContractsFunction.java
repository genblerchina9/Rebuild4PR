package com.mallmanagesystem.ai.function.impl;

import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.service.IReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * AI Function: 即将到期合同查询
 * <p>
 * 查询指定月数内到期的招商合同，用于合同续签预警。
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-23
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetExpiringContractsFunction implements AiFunction {

    private final IReportService reportService;

    @Override
    public String getName() {
        return "get_expiring_contracts";
    }

    @Override
    public String getDescription() {
        return "查询即将到期的招商合同列表，支持指定未来N个月内到期的合同筛选，返回到期合同明细及分桶统计";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{\"months\":{\"type\":\"integer\",\"description\":\"查询未来N个月内到期的合同数量\",\"default\":3}}}";
    }

    @Override
    public String getRequiredPermission() {
        return "merchant:contract:list";
    }

    @Override
    @SuppressWarnings("unchecked")
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        // 解析参数：months 默认 3
        int months = 3;
        if (params != null && params.containsKey("months")) {
            Object monthsObj = params.get("months");
            if (monthsObj instanceof Number) {
                months = ((Number) monthsObj).intValue();
            } else if (monthsObj instanceof String) {
                try {
                    months = Integer.parseInt((String) monthsObj);
                } catch (NumberFormatException e) {
                    return AiFunctionResult.error("参数 months 格式错误，应为整数");
                }
            }
        }
        if (months < 1) {
            months = 3;
        }

        try {
            // 构建报表查询参数
            Map<String, Object> queryParams = new HashMap<>();
            queryParams.put("months", months);
            Map<String, Object> result = reportService.getContractExpiry(queryParams);

            Map<String, Object> data = new HashMap<>();
            data.put("months", months);
            data.put("contracts", result.get("list"));
            data.put("expiryBuckets", result.get("buckets"));

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询即将到期合同失败", e);
            return AiFunctionResult.error("查询即将到期合同失败: " + e.getMessage());
        }
    }
}
