package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.SalesItem;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.SalesItemMapper;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.report.dto.R16QueryDTO;
import com.mallmanagesystem.self.report.vo.R16GrossProfitVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class R16GrossProfitService {

    private final SalesRecordMapper salesRecordMapper;
    private final SalesItemMapper salesItemMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public PageResult<R16GrossProfitVO> query(R16QueryDTO dto) {
        LocalDate startDate = dto.getStartDate() != null ? LocalDate.parse(dto.getStartDate(), DATE_FMT) : LocalDate.now().minusMonths(1);
        LocalDate endDate = dto.getEndDate() != null ? LocalDate.parse(dto.getEndDate(), DATE_FMT) : LocalDate.now();

        LambdaQueryWrapper<SalesRecord> recordWrapper = new LambdaQueryWrapper<>();
        recordWrapper.eq(SalesRecord::getBusinessType, "SELF_OPERATED")
                .eq(SalesRecord::getStatus, "CONFIRMED")
                .ge(SalesRecord::getTransactionTime, startDate.atStartOfDay())
                .le(SalesRecord::getTransactionTime, endDate.atTime(23, 59, 59));
        if (dto.getWarehouseId() != null) {
            recordWrapper.eq(SalesRecord::getWarehouseId, dto.getWarehouseId());
        }

        List<SalesRecord> records = salesRecordMapper.selectList(recordWrapper);

        // Collect all record IDs and load items
        Map<Long, SalesRecord> recordMap = new HashMap<Long, SalesRecord>();
        for (SalesRecord r : records) {
            recordMap.put(r.getId(), r);
        }

        if (recordMap.isEmpty()) {
            return new PageResult<R16GrossProfitVO>(new ArrayList<R16GrossProfitVO>(), 0L, (long) dto.getPageSize(), (long) dto.getPageNum());
        }

        LambdaQueryWrapper<SalesItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.in(SalesItem::getReportId, recordMap.keySet());
        List<SalesItem> items = salesItemMapper.selectList(itemWrapper);

        // Group by SKU
        Map<Long, List<SalesItem>> skuMap = new HashMap<Long, List<SalesItem>>();
        for (SalesItem item : items) {
            Long skuId = item.getSkuId();
            if (!skuMap.containsKey(skuId)) {
                skuMap.put(skuId, new ArrayList<SalesItem>());
            }
            skuMap.get(skuId).add(item);
        }

        List<R16GrossProfitVO> vos = new ArrayList<R16GrossProfitVO>();
        for (Map.Entry<Long, List<SalesItem>> entry : skuMap.entrySet()) {
            BigDecimal totalRevenue = BigDecimal.ZERO;
            BigDecimal totalCost = BigDecimal.ZERO;
            int totalQty = 0;
            String productName = null;
            String skuCode = null;
            Long warehouseId = null;

            for (SalesItem item : entry.getValue()) {
                if (item.getGrossAmount() != null) totalRevenue = totalRevenue.add(item.getGrossAmount());
                if (item.getTotalCost() != null) totalCost = totalCost.add(item.getTotalCost());
                totalQty += item.getQuantity() != null ? item.getQuantity() : 0;
                productName = item.getProductName();
                skuCode = item.getSkuCode();
                warehouseId = item.getWarehouseId();
            }

            BigDecimal grossProfit = totalRevenue.subtract(totalCost);
            BigDecimal grossProfitRate = totalRevenue.compareTo(BigDecimal.ZERO) > 0
                    ? grossProfit.divide(totalRevenue, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100))
                    : BigDecimal.ZERO;

            R16GrossProfitVO vo = new R16GrossProfitVO();
            vo.setSkuId(entry.getKey());
            vo.setSkuCode(skuCode);
            vo.setProductName(productName);
            vo.setWarehouseId(warehouseId);
            vo.setTotalRevenue(totalRevenue);
            vo.setTotalCost(totalCost);
            vo.setGrossProfit(grossProfit);
            vo.setGrossProfitRate(grossProfitRate);
            vo.setTotalQuantity(totalQty);
            vos.add(vo);
        }

        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), vos.size());
        List<R16GrossProfitVO> pageData = start < vos.size() ? vos.subList(start, end) : new ArrayList<R16GrossProfitVO>();

        return new PageResult<>(pageData, (long) vos.size(), (long) dto.getPageSize(), (long) dto.getPageNum());
    }
}
