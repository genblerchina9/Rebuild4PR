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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Function: 各楼层出租率
 * <p>
 * 调用 IReportService.getLeaseRateAnalysis() 获取按楼层维度的出租率数据。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GetFloorOccupancyFunction implements AiFunction {

    private final IReportService reportService;

    @Override
    public String getName() {
        return "get_floor_occupancy";
    }

    @Override
    public String getDescription() {
        return "查询各楼层的出租率明细，包括每个楼层的总铺位数、已租铺位数和出租率";
    }

    @Override
    public String getParameterSchema() {
        return "{\"type\":\"object\",\"properties\":{},\"required\":[]}";
    }

    @Override
    public String getRequiredPermission() {
        return "report:asset:ledger";
    }

    @Override
    public AiFunctionResult execute(Map<String, Object> params, Long userId) {
        try {
            Map<String, Object> leaseRateData = reportService.getLeaseRateAnalysis(new HashMap<>());
            List<?> byFloor = (List<?>) leaseRateData.get("byFloor");

            List<Map<String, Object>> floors = new ArrayList<>();
            if (byFloor != null) {
                for (Object obj : byFloor) {
                    if (obj instanceof LeaseRateVO) {
                        LeaseRateVO item = (LeaseRateVO) obj;

                        int total = item.getTotalShops() != null ? item.getTotalShops() : 0;
                        int rented = item.getRentedShops() != null ? item.getRentedShops() : 0;
                        BigDecimal totalArea = item.getTotalArea() != null ? item.getTotalArea() : BigDecimal.ZERO;
                        BigDecimal rentedArea = item.getRentedArea() != null ? item.getRentedArea() : BigDecimal.ZERO;

                        double rate = totalArea.compareTo(BigDecimal.ZERO) > 0
                                ? rentedArea.divide(totalArea, 4, RoundingMode.HALF_UP).doubleValue()
                                : 0.0;

                        Map<String, Object> floorData = new HashMap<>();
                        floorData.put("floorName", item.getName());
                        floorData.put("total", total);
                        floorData.put("rented", rented);
                        floorData.put("vacant", total - rented);
                        floorData.put("totalArea", totalArea);
                        floorData.put("rentedArea", rentedArea);
                        floorData.put("rate", rate);
                        floors.add(floorData);
                    }
                }
            }

            Map<String, Object> data = new HashMap<>();
            data.put("floors", floors);
            data.put("floorCount", floors.size());

            return AiFunctionResult.success(data);
        } catch (Exception e) {
            log.error("查询楼层出租率失败", e);
            return AiFunctionResult.error("查询楼层出租率失败: " + e.getMessage());
        }
    }
}
