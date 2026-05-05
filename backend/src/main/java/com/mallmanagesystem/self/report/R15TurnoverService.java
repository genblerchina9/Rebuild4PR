package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.self.entity.InventorySummaryDaily;
import com.mallmanagesystem.self.mapper.InventorySummaryDailyMapper;
import com.mallmanagesystem.self.report.dto.R15QueryDTO;
import com.mallmanagesystem.self.report.vo.R15TurnoverVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R15TurnoverService {

    private final InventorySummaryDailyMapper dailyMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public PageResult<R15TurnoverVO> query(R15QueryDTO dto) {
        LocalDate startDate = dto.getStartDate() != null ? LocalDate.parse(dto.getStartDate(), DATE_FMT) : LocalDate.now().minusMonths(1);
        LocalDate endDate = dto.getEndDate() != null ? LocalDate.parse(dto.getEndDate(), DATE_FMT) : LocalDate.now();

        LambdaQueryWrapper<InventorySummaryDaily> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(InventorySummaryDaily::getSnapshotDate, startDate)
                .le(InventorySummaryDaily::getSnapshotDate, endDate);
        if (dto.getWarehouseId() != null) {
            wrapper.eq(InventorySummaryDaily::getWarehouseId, dto.getWarehouseId());
        }

        List<InventorySummaryDaily> records = dailyMapper.selectList(wrapper);

        // Group by SKU
        Map<Long, List<InventorySummaryDaily>> skuMap = new HashMap<Long, List<InventorySummaryDaily>>();
        for (InventorySummaryDaily r : records) {
            Long skuId = r.getSkuId();
            if (!skuMap.containsKey(skuId)) {
                skuMap.put(skuId, new ArrayList<InventorySummaryDaily>());
            }
            skuMap.get(skuId).add(r);
        }

        int periodDays = (int) java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;

        List<R15TurnoverVO> vos = new ArrayList<R15TurnoverVO>();
        for (Map.Entry<Long, List<InventorySummaryDaily>> entry : skuMap.entrySet()) {
            List<InventorySummaryDaily> skuRecords = entry.getValue();

            BigDecimal totalCostOfSales = BigDecimal.ZERO;
            BigDecimal avgInventory = BigDecimal.ZERO;
            String warehouseName = null;
            Long warehouseId = null;

            for (InventorySummaryDaily r : skuRecords) {
                if (r.getOutboundCost() != null) {
                    totalCostOfSales = totalCostOfSales.add(r.getOutboundCost());
                }
                if (r.getClosingCost() != null) {
                    avgInventory = avgInventory.add(r.getClosingCost());
                }
                warehouseName = r.getWarehouseName();
                warehouseId = r.getWarehouseId();
            }

            if (!skuRecords.isEmpty()) {
                avgInventory = avgInventory.divide(BigDecimal.valueOf(skuRecords.size()), 4, RoundingMode.HALF_UP);
            }

            R15TurnoverVO vo = new R15TurnoverVO();
            vo.setSkuId(entry.getKey());
            vo.setWarehouseId(warehouseId);
            vo.setWarehouseName(warehouseName);
            vo.setTotalCostOfSales(totalCostOfSales);
            vo.setAvgInventory(avgInventory);

            if (avgInventory.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal turnoverRate = totalCostOfSales.divide(avgInventory, 4, RoundingMode.HALF_UP);
                vo.setTurnoverRate(turnoverRate);
                vo.setTurnoverDays(BigDecimal.valueOf(periodDays).divide(turnoverRate, 2, RoundingMode.HALF_UP));
            } else {
                vo.setTurnoverRate(BigDecimal.ZERO);
                vo.setTurnoverDays(BigDecimal.ZERO);
            }

            // Stale: turnover days > 90
            if (vo.getTurnoverDays() != null && vo.getTurnoverDays().compareTo(BigDecimal.valueOf(90)) > 0) {
                vo.setStatus("呆滞");
            } else {
                vo.setStatus("正常");
            }

            vos.add(vo);
        }

        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), vos.size());
        List<R15TurnoverVO> pageData = start < vos.size() ? vos.subList(start, end) : new ArrayList<R15TurnoverVO>();

        return new PageResult<>(pageData, (long) vos.size(), (long) dto.getPageSize(), (long) dto.getPageNum());
    }
}
