package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.service.IReportService;
import com.mallmanagesystem.vo.report.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 报表服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements IReportService {

    private final ReportMapper reportMapper;

    @Override
    public Map<String, Object> getShopLedger(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        // 明细列表
        List<ShopLedgerVO> list = reportMapper.selectShopLedger(params);
        result.put("list", list);
        // 汇总统计
        Map<String, Object> summary = reportMapper.selectShopLedgerSummary(params);
        result.put("summary", summary != null ? summary : new HashMap<>());
        return result;
    }

    @Override
    public Map<String, Object> getLeaseRateAnalysis() {
        Map<String, Object> result = new HashMap<>();
        result.put("byFloor", reportMapper.selectLeaseRateByFloor());
        result.put("byBusinessType", reportMapper.selectLeaseRateByBusinessType());
        return result;
    }

    @Override
    public Map<String, Object> getContractExpiry(Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("list", reportMapper.selectContractExpiry(params));
        result.put("buckets", reportMapper.selectContractExpiryBuckets());
        return result;
    }

    @Override
    public LeasingProgressVO getLeasingProgress() {
        LeasingProgressVO vo = new LeasingProgressVO();

        // 进度分布
        List<LeasingProgressVO.StatusCount> distribution = reportMapper.selectGlobalProgressDistribution();
        vo.setProgressDistribution(distribution);

        // 计算KPI
        int total = 0;
        int signed = 0; // SIGNED + ENTERED + RENOVATING
        int entered = 0; // ENTERED
        for (LeasingProgressVO.StatusCount sc : distribution) {
            total += sc.getCount();
            if ("SIGNED".equals(sc.getStatus()) || "ENTERED".equals(sc.getStatus()) || "RENOVATING".equals(sc.getStatus())) {
                signed += sc.getCount();
            }
            if ("ENTERED".equals(sc.getStatus())) {
                entered += sc.getCount();
            }
        }
        vo.setTotalShops(total);

        // 签约率和开业率用面积计算更准确，但此处先用铺位数近似
        vo.setSignRate(total > 0
                ? BigDecimal.valueOf(signed).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        vo.setOpenRate(total > 0
                ? BigDecimal.valueOf(entered).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);

        // 各楼层签约率
        vo.setFloorSignRates(reportMapper.selectFloorSignRates());

        // 各业态签约情况
        vo.setBusinessTypeSigns(reportMapper.selectBusinessTypeSignStats());

        return vo;
    }

    @Override
    public RevenueMonthlyVO getRevenueMonthly(String startMonth, String endMonth) {
        // 默认最近12个月
        if (startMonth == null || endMonth == null) {
            LocalDate now = LocalDate.now();
            endMonth = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            startMonth = now.minusMonths(11).format(DateTimeFormatter.ofPattern("yyyy-MM"));
        }

        RevenueMonthlyVO vo = new RevenueMonthlyVO();

        // 月度趋势
        List<RevenueMonthlyVO.MonthlyTrend> trends = reportMapper.selectMonthlyRevenueTrend(startMonth, endMonth);
        vo.setMonthlyTrends(trends);

        // 当月汇总
        if (!trends.isEmpty()) {
            RevenueMonthlyVO.MonthlyTrend latest = trends.get(trends.size() - 1);
            vo.setTotalReceivable(latest.getReceivable());
            vo.setTotalReceived(latest.getReceived());
            BigDecimal outstanding = latest.getReceivable().subtract(latest.getReceived());
            vo.setOutstanding(outstanding.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : outstanding);
            vo.setCollectionRate(latest.getReceivable().compareTo(BigDecimal.ZERO) > 0
                    ? latest.getReceived().multiply(BigDecimal.valueOf(100)).divide(latest.getReceivable(), 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
        }

        // 费用项构成（当月）
        vo.setFeeItemBreakdowns(reportMapper.selectFeeItemBreakdown(endMonth));

        // 各楼层收入（当月）
        vo.setFloorRevenues(reportMapper.selectFloorRevenue(endMonth));

        return vo;
    }

    @Override
    public CollectionAlertVO getCollectionAlert() {
        CollectionAlertVO vo = new CollectionAlertVO();

        // 汇总统计
        Map<String, Object> summary = reportMapper.selectCollectionSummary();
        if (summary != null) {
            vo.setTotalReceivable(toBigDecimal(summary.get("totalReceivable")));
            vo.setTotalReceived(toBigDecimal(summary.get("totalReceived")));
            vo.setOverdueAmount(toBigDecimal(summary.get("overdueAmount")));
            vo.setOverdueCount(toInteger(summary.get("overdueCount")));
            vo.setAvgOverdueDays(toBigDecimal(summary.get("avgOverdueDays")));
        }

        // 逾期天数分布
        vo.setOverdueBuckets(reportMapper.selectOverdueBuckets());

        return vo;
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal) return (BigDecimal) val;
        return new BigDecimal(val.toString());
    }

    private Integer toInteger(Object val) {
        if (val == null) return 0;
        if (val instanceof Integer) return (Integer) val;
        return Integer.parseInt(val.toString());
    }
}
