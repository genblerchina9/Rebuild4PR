package com.mallmanagesystem.self.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.self.entity.SelfStock;
import com.mallmanagesystem.self.mapper.SelfStockMapper;
import com.mallmanagesystem.self.report.dto.R23QueryDTO;
import com.mallmanagesystem.self.report.vo.R23ExecutiveDashboardVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * R23 经营驾驶舱 Service
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class R23ExecutiveDashboardService {

    private final SalesRecordMapper salesRecordMapper;
    private final AssetShopMapper assetShopMapper;
    private final BillMapper billMapper;
    private final MerchantContractMapper merchantContractMapper;
    private final SelfStockMapper selfStockMapper;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    /**
     * 构建经营驾驶舱数据
     */
    public R23ExecutiveDashboardVO buildDashboard(R23QueryDTO dto) {
        R23ExecutiveDashboardVO vo = new R23ExecutiveDashboardVO();

        // Parse month (default to current month)
        String monthStr = dto.getMonth();
        if (monthStr == null || monthStr.isEmpty()) {
            monthStr = LocalDate.now().format(MONTH_FORMATTER);
        }

        YearMonth yearMonth = YearMonth.parse(monthStr, MONTH_FORMATTER);
        LocalDate startDate = yearMonth.atDay(1);
        LocalDate endDate = yearMonth.atEndOfMonth();
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59);

        // Build KPI cards
        buildKpiCards(vo, yearMonth, startDateTime, endDateTime);

        // Build mode shares
        buildModeShares(vo, startDateTime, endDateTime);

        // Build monthly trends (last 12 months)
        buildMonthlyTrends(vo);

        // Build alerts
        buildAlerts(vo);

        return vo;
    }

    /**
     * 构建 KPI 指标卡片
     */
    private void buildKpiCards(R23ExecutiveDashboardVO vo, YearMonth currentYearMonth,
                               LocalDateTime startDateTime, LocalDateTime endDateTime) {
        // Total sales for current month
        LambdaQueryWrapper<SalesRecord> currentMonthWrapper = new LambdaQueryWrapper<>();
        currentMonthWrapper.eq(SalesRecord::getStatus, "CONFIRMED")
                .eq(SalesRecord::getDeleted, 0)
                .ge(SalesRecord::getTransactionTime, startDateTime)
                .le(SalesRecord::getTransactionTime, endDateTime);

        List<SalesRecord> currentMonthRecords = salesRecordMapper.selectList(currentMonthWrapper);
        BigDecimal totalSales = currentMonthRecords.stream()
                .map(SalesRecord::getGrossAmount)
                .filter(Objects::nonNull)
                .filter(amount -> amount.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        vo.setTotalSales(totalSales);
        vo.setTotalRevenue(totalSales); // Simplified: total revenue = total sales

        // Revenue YoY (Year-over-Year)
        YearMonth lastYearSameMonth = currentYearMonth.minusYears(1);
        LocalDateTime lastYearStart = lastYearSameMonth.atDay(1).atStartOfDay();
        LocalDateTime lastYearEnd = lastYearSameMonth.atEndOfMonth().atTime(23, 59, 59);

        LambdaQueryWrapper<SalesRecord> lastYearWrapper = new LambdaQueryWrapper<>();
        lastYearWrapper.eq(SalesRecord::getStatus, "CONFIRMED")
                .eq(SalesRecord::getDeleted, 0)
                .ge(SalesRecord::getTransactionTime, lastYearStart)
                .le(SalesRecord::getTransactionTime, lastYearEnd);

        List<SalesRecord> lastYearRecords = salesRecordMapper.selectList(lastYearWrapper);
        BigDecimal lastYearSales = lastYearRecords.stream()
                .map(SalesRecord::getGrossAmount)
                .filter(Objects::nonNull)
                .filter(amount -> amount.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (lastYearSales.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal yoy = totalSales.subtract(lastYearSales)
                    .divide(lastYearSales, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
            vo.setRevenueYoY(yoy);
        } else {
            vo.setRevenueYoY(totalSales.compareTo(BigDecimal.ZERO) > 0 ? new BigDecimal("100") : BigDecimal.ZERO);
        }

        // Sales MoM (Month-over-Month)
        YearMonth prevMonth = currentYearMonth.minusMonths(1);
        LocalDateTime prevMonthStart = prevMonth.atDay(1).atStartOfDay();
        LocalDateTime prevMonthEnd = prevMonth.atEndOfMonth().atTime(23, 59, 59);

        LambdaQueryWrapper<SalesRecord> prevMonthWrapper = new LambdaQueryWrapper<>();
        prevMonthWrapper.eq(SalesRecord::getStatus, "CONFIRMED")
                .eq(SalesRecord::getDeleted, 0)
                .ge(SalesRecord::getTransactionTime, prevMonthStart)
                .le(SalesRecord::getTransactionTime, prevMonthEnd);

        List<SalesRecord> prevMonthRecords = salesRecordMapper.selectList(prevMonthWrapper);
        BigDecimal prevMonthSales = prevMonthRecords.stream()
                .map(SalesRecord::getGrossAmount)
                .filter(Objects::nonNull)
                .filter(amount -> amount.compareTo(BigDecimal.ZERO) > 0)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (prevMonthSales.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal mom = totalSales.subtract(prevMonthSales)
                    .divide(prevMonthSales, 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
            vo.setSalesMoM(mom);
        } else {
            vo.setSalesMoM(totalSales.compareTo(BigDecimal.ZERO) > 0 ? new BigDecimal("100") : BigDecimal.ZERO);
        }

        // Occupancy rate
        LambdaQueryWrapper<AssetShop> totalShopsWrapper = new LambdaQueryWrapper<>();
        totalShopsWrapper.eq(AssetShop::getDeleted, 0);
        Integer totalShops = assetShopMapper.selectCount(totalShopsWrapper).intValue();
        vo.setTotalShops(totalShops);

        LambdaQueryWrapper<AssetShop> rentedShopsWrapper = new LambdaQueryWrapper<>();
        rentedShopsWrapper.eq(AssetShop::getStatus, "RENTED")
                .eq(AssetShop::getDeleted, 0);
        Integer activeShops = assetShopMapper.selectCount(rentedShopsWrapper).intValue();
        vo.setActiveShops(activeShops);

        if (totalShops > 0) {
            BigDecimal occupancyRate = new BigDecimal(activeShops)
                    .divide(new BigDecimal(totalShops), 4, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal("100"));
            vo.setOccupancyRate(occupancyRate);
        } else {
            vo.setOccupancyRate(BigDecimal.ZERO);
        }
    }

    /**
     * 构建经营模式占比
     */
    private void buildModeShares(R23ExecutiveDashboardVO vo, LocalDateTime startDateTime, LocalDateTime endDateTime) {
        // Query sales records grouped by business type
        LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SalesRecord::getStatus, "CONFIRMED")
                .eq(SalesRecord::getDeleted, 0)
                .ge(SalesRecord::getTransactionTime, startDateTime)
                .le(SalesRecord::getTransactionTime, endDateTime);

        List<SalesRecord> records = salesRecordMapper.selectList(wrapper);

        // Group by business type
        Map<String, BigDecimal> typeAmounts = new HashMap<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (SalesRecord record : records) {
            if (record.getGrossAmount() != null && record.getGrossAmount().compareTo(BigDecimal.ZERO) > 0) {
                String businessType = record.getBusinessType();
                if (businessType == null || businessType.isEmpty()) {
                    businessType = "UNKNOWN";
                }
                BigDecimal amount = typeAmounts.getOrDefault(businessType, BigDecimal.ZERO);
                typeAmounts.put(businessType, amount.add(record.getGrossAmount()));
                totalAmount = totalAmount.add(record.getGrossAmount());
            }
        }

        // Build mode shares
        List<R23ExecutiveDashboardVO.BusinessModeShare> modeShares = new ArrayList<>();

        for (Map.Entry<String, BigDecimal> entry : typeAmounts.entrySet()) {
            R23ExecutiveDashboardVO.BusinessModeShare share = new R23ExecutiveDashboardVO.BusinessModeShare();
            share.setBusinessType(entry.getKey());
            share.setBusinessTypeName(getBusinessTypeName(entry.getKey()));
            share.setAmount(entry.getValue());

            if (totalAmount.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal percentage = entry.getValue()
                        .divide(totalAmount, 4, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal("100"));
                share.setPercentage(percentage);
            } else {
                share.setPercentage(BigDecimal.ZERO);
            }

            modeShares.add(share);
        }

        vo.setModeShares(modeShares);
    }

    /**
     * 构建月度趋势（最近12个月）
     */
    private void buildMonthlyTrends(R23ExecutiveDashboardVO vo) {
        List<R23ExecutiveDashboardVO.MonthlyTrend> trends = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = 11; i >= 0; i--) {
            YearMonth yearMonth = YearMonth.from(today.minus(i, ChronoUnit.MONTHS));
            String monthStr = yearMonth.format(MONTH_FORMATTER);
            LocalDateTime startDateTime = yearMonth.atDay(1).atStartOfDay();
            LocalDateTime endDateTime = yearMonth.atEndOfMonth().atTime(23, 59, 59);

            // Query sales for this month grouped by business type
            LambdaQueryWrapper<SalesRecord> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SalesRecord::getStatus, "CONFIRMED")
                    .eq(SalesRecord::getDeleted, 0)
                    .ge(SalesRecord::getTransactionTime, startDateTime)
                    .le(SalesRecord::getTransactionTime, endDateTime);

            List<SalesRecord> records = salesRecordMapper.selectList(wrapper);

            BigDecimal jointAmount = BigDecimal.ZERO;
            BigDecimal selfAmount = BigDecimal.ZERO;
            BigDecimal leaseAmount = BigDecimal.ZERO;

            for (SalesRecord record : records) {
                if (record.getGrossAmount() != null && record.getGrossAmount().compareTo(BigDecimal.ZERO) > 0) {
                    String businessType = record.getBusinessType();
                    if ("JOINT".equals(businessType)) {
                        jointAmount = jointAmount.add(record.getGrossAmount());
                    } else if ("SELF_OPERATED".equals(businessType)) {
                        selfAmount = selfAmount.add(record.getGrossAmount());
                    } else if ("RENTAL".equals(businessType)) {
                        leaseAmount = leaseAmount.add(record.getGrossAmount());
                    }
                }
            }

            BigDecimal totalAmount = jointAmount.add(selfAmount).add(leaseAmount);

            R23ExecutiveDashboardVO.MonthlyTrend trend = new R23ExecutiveDashboardVO.MonthlyTrend();
            trend.setMonth(monthStr);
            trend.setJointAmount(jointAmount);
            trend.setSelfAmount(selfAmount);
            trend.setLeaseAmount(leaseAmount);
            trend.setTotalAmount(totalAmount);

            trends.add(trend);
        }

        vo.setMonthlyTrends(trends);
    }

    /**
     * 构建告警信息
     */
    private void buildAlerts(R23ExecutiveDashboardVO vo) {
        List<R23ExecutiveDashboardVO.AlertItem> alerts = new ArrayList<>();

        // OVERDUE_BILL: 逾期应收账款
        LambdaQueryWrapper<Bill> overdueBillWrapper = new LambdaQueryWrapper<>();
        overdueBillWrapper.eq(Bill::getDirection, "RECEIVABLE")
                .eq(Bill::getDeleted, 0)
                .lt(Bill::getDueDate, LocalDate.now())
                .apply("(paid_amount < gross_amount OR paid_amount IS NULL)");

        List<Bill> overdueBills = billMapper.selectList(overdueBillWrapper);
        if (!overdueBills.isEmpty()) {
            R23ExecutiveDashboardVO.AlertItem alert = new R23ExecutiveDashboardVO.AlertItem();
            alert.setType("OVERDUE_BILL");
            alert.setMessage("有" + overdueBills.size() + "笔逾期应收账款");
            alert.setSeverity("HIGH");
            alerts.add(alert);
        }

        // EXPIRING_CONTRACT: 即将到期的合同
        LocalDate thirtyDaysLater = LocalDate.now().plusDays(30);
        LambdaQueryWrapper<MerchantContract> expiringContractWrapper = new LambdaQueryWrapper<>();
        expiringContractWrapper.eq(MerchantContract::getDeleted, 0)
                .ge(MerchantContract::getContractEnd, LocalDate.now())
                .le(MerchantContract::getContractEnd, thirtyDaysLater);

        List<MerchantContract> expiringContracts = merchantContractMapper.selectList(expiringContractWrapper);
        if (!expiringContracts.isEmpty()) {
            R23ExecutiveDashboardVO.AlertItem alert = new R23ExecutiveDashboardVO.AlertItem();
            alert.setType("EXPIRING_CONTRACT");
            alert.setMessage("有" + expiringContracts.size() + "份合同即将到期");
            alert.setSeverity("MEDIUM");
            alerts.add(alert);
        }

        // LOW_STOCK: 库存低于安全库存
        LambdaQueryWrapper<SelfStock> lowStockWrapper = new LambdaQueryWrapper<>();
        lowStockWrapper.isNotNull(SelfStock::getSafetyStock)
                .gt(SelfStock::getSafetyStock, 0)
                .apply("qty <= safety_stock");

        List<SelfStock> lowStocks = selfStockMapper.selectList(lowStockWrapper);
        if (!lowStocks.isEmpty()) {
            R23ExecutiveDashboardVO.AlertItem alert = new R23ExecutiveDashboardVO.AlertItem();
            alert.setType("LOW_STOCK");
            alert.setMessage("有" + lowStocks.size() + "个SKU库存低于安全库存");
            alert.setSeverity("MEDIUM");
            alerts.add(alert);
        }

        vo.setAlerts(alerts);
    }

    /**
     * 获取经营类型名称
     */
    private String getBusinessTypeName(String businessType) {
        if (businessType == null) {
            return "未知";
        }
        switch (businessType) {
            case "JOINT":
                return "联营";
            case "SELF_OPERATED":
                return "自营";
            case "RENTAL":
                return "租赁";
            default:
                return businessType;
        }
    }
}
