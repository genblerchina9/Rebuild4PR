package com.mallmanagesystem.ai.function.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mallmanagesystem.ai.dto.AiFunctionResult;
import com.mallmanagesystem.ai.function.AiFunction;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.service.IMerchantInfoService;
import com.mallmanagesystem.service.ISalesReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class GetSalesRankingFunction implements AiFunction {

    private final ISalesReportService salesReportService;
    private final IMerchantInfoService merchantInfoService;

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    public String getName() {
        return "get_sales_ranking";
    }

    @Override
    public String getDescription() {
        return "查询指定月份的商户销售额排行榜，按已审核通过的销售额降序排列";
    }

    @Override
    public String getParameterSchema() {
        return "{" +
                "\"type\":\"object\"," +
                "\"properties\":{" +
                    "\"period\":{" +
                        "\"type\":\"string\"," +
                        "\"description\":\"查询月份，格式 yyyy-MM，默认当月\"" +
                    "}," +
                    "\"topN\":{" +
                        "\"type\":\"integer\"," +
                        "\"description\":\"排名数量，默认 10\"" +
                    "}" +
                "}," +
                "\"required\":[]" +
                "}";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            String period = resolvePeriod(params);
            int topN = resolveTopN(params);

            QueryWrapper<MerchantSalesReport> wrapper = new QueryWrapper<>();
            wrapper.eq("report_month", period)
                    .eq("status", "APPROVED")
                    .eq("deleted", 0)
                    .select("merchant_id",
                            "SUM(total_amount) as total_amount",
                            "SUM(total_quantity) as total_quantity")
                    .groupBy("merchant_id")
                    .orderByDesc("SUM(total_amount)")
                    .last("LIMIT " + topN);

            List<Map<String, Object>> rawList = salesReportService.listMaps(wrapper);

            // 批量查询商户名称
            Set<Object> merchantIds = rawList.stream()
                    .map(row -> row.get("merchant_id"))
                    .collect(Collectors.toSet());
            Map<Object, String> nameMap = new LinkedHashMap<>();
            if (!merchantIds.isEmpty()) {
                List<MerchantInfo> merchants = merchantInfoService.listByIds(
                        merchantIds.stream().map(id -> Long.valueOf(id.toString())).collect(Collectors.toList()));
                for (MerchantInfo m : merchants) {
                    nameMap.put(m.getId(), m.getMerchantName());
                }
            }

            List<Map<String, Object>> ranking = new ArrayList<>();
            int rank = 1;
            for (Map<String, Object> row : rawList) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("rank", rank++);
                Object mId = row.get("merchant_id");
                item.put("merchantId", mId);
                item.put("merchantName", nameMap.getOrDefault(mId, "未知商户"));
                item.put("totalAmount", row.get("total_amount"));
                item.put("totalQuantity", row.get("total_quantity"));
                ranking.add(item);
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("period", period);
            data.put("topN", topN);
            data.put("ranking", ranking);

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("执行 get_sales_ranking 失败", e);
            return AiFunctionResult.error("查询销售排行失败: " + e.getMessage());
        }
    }

    @Override
    public String getRequiredPermission() {
        return "sales:report:list";
    }

    private String resolvePeriod(Map<String, Object> params) {
        if (params != null && params.containsKey("period") && params.get("period") != null) {
            return (String) params.get("period");
        }
        return LocalDate.now().format(MONTH_FMT);
    }

    private int resolveTopN(Map<String, Object> params) {
        if (params != null && params.containsKey("topN") && params.get("topN") != null) {
            Number n = (Number) params.get("topN");
            int val = n.intValue();
            return val > 0 ? Math.min(val, 100) : 10;
        }
        return 10;
    }
}
