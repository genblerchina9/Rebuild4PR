package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.SalesRecord;
import com.mallmanagesystem.mapper.SalesRecordMapper;
import com.mallmanagesystem.self.report.dto.R20QueryDTO;
import com.mallmanagesystem.self.report.vo.R20SalesComparisonVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class R20SalesComparisonService {

    private final SalesRecordMapper salesRecordMapper;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final SimpleDateFormat WEEK_FMT = new SimpleDateFormat("yyyy-ww");
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private static final String BUSINESS_TYPE_JOINT = "JOINT";
    private static final String BUSINESS_TYPE_SELF = "SELF_OPERATED";
    private static final String BUSINESS_TYPE_RENTAL = "RENTAL";
    private static final String BUSINESS_TYPE_TOTAL = "TOTAL";

    public PageResult<R20SalesComparisonVO> query(R20QueryDTO dto) {
        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SalesRecord::getStatus, "CONFIRMED");
        wrapper.eq(SalesRecord::getDeleted, 0);

        if (dto.getStartDate() != null) {
            wrapper.ge(SalesRecord::getTransactionTime, LocalDate.parse(dto.getStartDate(), DATE_FMT).atStartOfDay());
        }
        if (dto.getEndDate() != null) {
            wrapper.le(SalesRecord::getTransactionTime, LocalDate.parse(dto.getEndDate(), DATE_FMT).atTime(23, 59, 59));
        }
        if (dto.getStoreId() != null) {
            wrapper.eq(SalesRecord::getStoreId, dto.getStoreId());
        }
        if (dto.getBusinessType() != null) {
            wrapper.eq(SalesRecord::getBusinessType, dto.getBusinessType());
        }

        List<SalesRecord> records = salesRecordMapper.selectList(wrapper);

        // Group by period and businessType
        Map<String, Map<String, List<SalesRecord>>> groupedData = new HashMap<String, Map<String, List<SalesRecord>>>();
        for (SalesRecord record : records) {
            String period = formatPeriod(record.getTransactionTime(), dto.getGroupBy());
            String businessType = record.getBusinessType();

            if (!groupedData.containsKey(period)) {
                groupedData.put(period, new HashMap<String, List<SalesRecord>>());
            }
            if (!groupedData.get(period).containsKey(businessType)) {
                groupedData.get(period).put(businessType, new ArrayList<SalesRecord>());
            }
            groupedData.get(period).get(businessType).add(record);
        }

        // Aggregate to VOs
        List<R20SalesComparisonVO> vos = new ArrayList<R20SalesComparisonVO>();
        for (Map.Entry<String, Map<String, List<SalesRecord>>> periodEntry : groupedData.entrySet()) {
            String period = periodEntry.getKey();
            Map<String, List<SalesRecord>> businessTypeMap = periodEntry.getValue();

            BigDecimal totalSalesAmount = BigDecimal.ZERO;
            BigDecimal totalNetAmount = BigDecimal.ZERO;
            BigDecimal totalCostAmount = BigDecimal.ZERO;
            BigDecimal totalGrossProfit = BigDecimal.ZERO;
            Integer totalTransactionCount = 0;

            // Create row for each business type in this period
            for (Map.Entry<String, List<SalesRecord>> typeEntry : businessTypeMap.entrySet()) {
                String businessType = typeEntry.getKey();
                List<SalesRecord> typeRecords = typeEntry.getValue();

                BigDecimal salesAmount = BigDecimal.ZERO;
                BigDecimal netAmount = BigDecimal.ZERO;
                BigDecimal costAmount = BigDecimal.ZERO;
                BigDecimal grossProfit = BigDecimal.ZERO;

                for (SalesRecord record : typeRecords) {
                    BigDecimal grossAmt = record.getGrossAmount() != null ? record.getGrossAmount() : BigDecimal.ZERO;
                    BigDecimal netAmt = record.getNetAmount() != null ? record.getNetAmount() : BigDecimal.ZERO;
                    BigDecimal cost = record.getCostTotalAmount() != null ? record.getCostTotalAmount() : BigDecimal.ZERO;
                    BigDecimal profit = record.getGrossProfit() != null ? record.getGrossProfit() : BigDecimal.ZERO;

                    salesAmount = salesAmount.add(grossAmt);
                    netAmount = netAmount.add(netAmt);
                    costAmount = costAmount.add(cost);
                    grossProfit = grossProfit.add(profit);
                }

                totalSalesAmount = totalSalesAmount.add(salesAmount);
                totalNetAmount = totalNetAmount.add(netAmount);
                totalCostAmount = totalCostAmount.add(costAmount);
                totalGrossProfit = totalGrossProfit.add(grossProfit);
                totalTransactionCount += typeRecords.size();

                R20SalesComparisonVO vo = new R20SalesComparisonVO();
                vo.setPeriod(period);
                vo.setBusinessType(businessType);
                vo.setBusinessTypeName(getBusinessTypeName(businessType));
                vo.setSalesAmount(salesAmount);
                vo.setNetAmount(netAmount);
                vo.setCostAmount(costAmount);
                vo.setGrossProfit(grossProfit);
                vo.setTransactionCount(typeRecords.size());
                vos.add(vo);
            }

            // Add TOTAL row for this period
            R20SalesComparisonVO totalVo = new R20SalesComparisonVO();
            totalVo.setPeriod(period);
            totalVo.setBusinessType(BUSINESS_TYPE_TOTAL);
            totalVo.setBusinessTypeName("合计");
            totalVo.setSalesAmount(totalSalesAmount);
            totalVo.setNetAmount(totalNetAmount);
            totalVo.setCostAmount(totalCostAmount);
            totalVo.setGrossProfit(totalGrossProfit);
            totalVo.setTransactionCount(totalTransactionCount);
            vos.add(totalVo);
        }

        // Manual pagination
        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), vos.size());
        List<R20SalesComparisonVO> pageData = start < vos.size() ? vos.subList(start, end) : new ArrayList<R20SalesComparisonVO>();

        return new PageResult<>(pageData, (long) vos.size(), (long) dto.getPageSize(), (long) dto.getPageNum());
    }

    private String formatPeriod(LocalDateTime transactionTime, String groupBy) {
        if ("DAY".equals(groupBy)) {
            return transactionTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } else if ("WEEK".equals(groupBy)) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.YEAR, transactionTime.getYear());
            cal.set(Calendar.WEEK_OF_YEAR, getWeekOfYear(transactionTime));
            return WEEK_FMT.format(cal.getTime());
        } else {
            return transactionTime.format(MONTH_FMT);
        }
    }

    private int getWeekOfYear(LocalDateTime dateTime) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, dateTime.getYear());
        cal.set(Calendar.MONTH, dateTime.getMonthValue() - 1);
        cal.set(Calendar.DAY_OF_MONTH, dateTime.getDayOfMonth());
        return cal.get(Calendar.WEEK_OF_YEAR);
    }

    private String getBusinessTypeName(String businessType) {
        if (BUSINESS_TYPE_JOINT.equals(businessType)) {
            return "联营";
        } else if (BUSINESS_TYPE_SELF.equals(businessType)) {
            return "自营";
        } else if (BUSINESS_TYPE_RENTAL.equals(businessType)) {
            return "租赁";
        } else if (BUSINESS_TYPE_TOTAL.equals(businessType)) {
            return "合计";
        }
        return businessType;
    }
}
