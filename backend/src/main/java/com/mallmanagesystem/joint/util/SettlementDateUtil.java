package com.mallmanagesystem.joint.util;

import lombok.Data;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 结算日期工具类
 * 处理每月结算区间和提前结算日的区段计算
 *
 * @author system
 * @since 2026-03-30
 */
public class SettlementDateUtil {

    /**
     * 解析提前结算日字符串
     * "10,20" → [10, 20]
     */
    public static List<Integer> parseAdvanceDays(String advanceDays) {
        if (advanceDays == null || advanceDays.trim().isEmpty()) {
            return new ArrayList<>();
        }
        List<Integer> result = new ArrayList<>();
        String[] parts = advanceDays.split(",");
        for (String part : parts) {
            try {
                result.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        Collections.sort(result);
        return result;
    }

    /**
     * 计算指定月份的结算区段列表
     *
     * @param yearMonth    结算月份 "2026-04"
     * @param settlementDay 每月结算日(1-30, 31=月末)
     * @param advanceDays  提前结算日列表(已排序)
     * @return 区段列表
     */
    public static List<SettlementSegment> calculateSegments(String yearMonth, int settlementDay, List<Integer> advanceDays) {
        List<SettlementSegment> segments = new ArrayList<>();

        // 解析年月
        YearMonth ym = YearMonth.parse(yearMonth);
        int year = ym.getYear();
        int month = ym.getMonthValue();
        int monthLength = ym.lengthOfMonth();

        // 本期截止日
        int actualEndDay = resolveActualDay(settlementDay, year, month);
        LocalDate periodEnd = LocalDate.of(year, month, actualEndDay);

        // 上月截止日 → 本期起始日 = 上月截止日 + 1
        YearMonth prevYm = ym.minusMonths(1);
        int prevActualEndDay = resolveActualDay(settlementDay, prevYm.getYear(), prevYm.getMonthValue());
        LocalDate periodStart = LocalDate.of(prevYm.getYear(), prevYm.getMonthValue(), prevActualEndDay).plusDays(1);

        // 如果没有提前结算日，整月一个区段
        if (advanceDays == null || advanceDays.isEmpty()) {
            SettlementSegment seg = new SettlementSegment();
            seg.setSegmentIndex(1);
            seg.setStartDate(periodStart);
            seg.setEndDate(periodEnd);
            segments.add(seg);
            return segments;
        }

        // 在 periodStart ~ periodEnd 范围内插入提前结算断点
        List<LocalDate> breakpoints = new ArrayList<>();
        breakpoints.add(periodStart);

        for (int advanceDay : advanceDays) {
            int actualAdvance = resolveActualDay(advanceDay, year, month);
            LocalDate advanceDate = LocalDate.of(year, month, actualAdvance);
            // 过滤：提前结算日必须在区间内，且不等于起始日和截止日
            if (advanceDate.isAfter(periodStart) && advanceDate.isBefore(periodEnd)) {
                breakpoints.add(advanceDate);
            }
        }

        // 排序断点
        Collections.sort(breakpoints);

        // 根据断点生成区段
        int index = 1;
        for (int i = 0; i < breakpoints.size(); i++) {
            LocalDate segStart = breakpoints.get(i);
            LocalDate segEnd;
            if (i < breakpoints.size() - 1) {
                // 到下一个断点
                segEnd = breakpoints.get(i + 1);
            } else {
                // 最后一个区段到 periodEnd
                segEnd = periodEnd;
            }
            SettlementSegment seg = new SettlementSegment();
            seg.setSegmentIndex(index++);
            seg.setStartDate(segStart);
            seg.setEndDate(segEnd);
            segments.add(seg);
        }

        return segments;
    }

    /**
     * 将结算日解析为实际日期
     * 31 → 当月最后一天
     * 30 → min(30, 当月天数)
     */
    public static int resolveActualDay(int day, int year, int month) {
        int maxDay = YearMonth.of(year, month).lengthOfMonth();
        if (day >= 31) {
            return maxDay;
        }
        return Math.min(day, maxDay);
    }

    /**
     * 结算区段
     */
    @Data
    public static class SettlementSegment {
        /** 区段序号(从1开始) */
        private int segmentIndex;
        /** 区段起始日期 */
        private LocalDate startDate;
        /** 区段截止日期 */
        private LocalDate endDate;
    }
}
