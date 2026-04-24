package com.mallmanagesystem.kpi;

import com.mallmanagesystem.mapper.ReportMapper;
import com.mallmanagesystem.vo.report.KpiIndicatorVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 招商经理 KPI 计算器 (8 indicators)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecruitmentKpiCalculator implements KpiCalculator {

    private final ReportMapper reportMapper;

    private static final String ROLE_KEY = "recruitment_manager";

    @Override
    public String getRoleKey() {
        return ROLE_KEY;
    }

    @Override
    public List<KpiIndicatorVO> calculate(Long userId, String username,
                                          String periodType, Integer year, Integer month) {
        String[] dateRange = resolveDateRange(periodType, year, month);
        String startDate = dateRange[0];
        String endDate = dateRange[1];

        List<KpiIndicatorVO> indicators = new ArrayList<KpiIndicatorVO>();

        // 1. 新增意向数（全量统计，不按用户过滤）
        Integer intentionCount = reportMapper.selectIntentionCountAll(startDate, endDate);
        indicators.add(buildIndicator("new_intention_count", "新增意向数",
                toBigDecimal(intentionCount), "个", "merchant_intention"));

        // 2. 洽谈带看次数（全量统计）
        Integer negotiationCount = reportMapper.selectNegotiationCountAll(startDate, endDate);
        indicators.add(buildIndicator("negotiation_count", "洽谈带看次数",
                toBigDecimal(negotiationCount), "次", "merchant_negotiation"));

        // 3. 签约数量（全量统计）
        Integer contractCount = reportMapper.selectContractCountAll(startDate, endDate);
        indicators.add(buildIndicator("contract_count", "签约数量",
                toBigDecimal(contractCount), "个", "merchant_contract"));

        // 4. 意向转化率（全量统计）
        Integer converted = reportMapper.selectConvertedIntentionAll(startDate, endDate);
        Integer totalFollowed = intentionCount;
        BigDecimal conversionRate = BigDecimal.ZERO;
        if (totalFollowed != null && totalFollowed > 0 && converted != null) {
            conversionRate = new BigDecimal(converted)
                    .multiply(new BigDecimal("100"))
                    .divide(new BigDecimal(totalFollowed), 2, RoundingMode.HALF_UP);
        }
        indicators.add(buildIndicator("conversion_rate", "意向转化率",
                conversionRate, "%", "merchant_intention"));

        // 5. 签约面积（全量统计）
        BigDecimal contractArea = reportMapper.selectContractAreaAll(startDate, endDate);
        indicators.add(buildIndicator("contract_area", "签约面积",
                nullSafe(contractArea), "㎡", "merchant_contract"));

        // 6. 签约租金总额（全量统计）
        BigDecimal contractRent = reportMapper.selectContractRentAll(startDate, endDate);
        indicators.add(buildIndicator("contract_rent", "签约租金总额",
                nullSafe(contractRent), "元", "merchant_contract"));

        // 7. 品牌引进数（全量统计）
        Integer brandCount = reportMapper.selectBrandCountAll(startDate, endDate);
        indicators.add(buildIndicator("brand_introduced", "品牌引进数",
                toBigDecimal(brandCount), "个", "merchant_brand"));

        return indicators;
    }

    // ========== helpers ==========

    private KpiIndicatorVO buildIndicator(String key, String name,
                                          BigDecimal value, String unit, String dataSource) {
        KpiIndicatorVO vo = new KpiIndicatorVO();
        vo.setIndicatorKey(key);
        vo.setIndicatorName(name);
        vo.setActualValue(value);
        vo.setUnit(unit);
        vo.setDataSource(dataSource);
        return vo;
    }

    private String[] resolveDateRange(String periodType, Integer year, Integer month) {
        if ("QUARTER".equals(periodType)) {
            int qStart = ((month - 1) / 3) * 3 + 1;
            int qEnd = qStart + 2;
            String lastDay = String.valueOf(LocalDate.of(year, qEnd, 1).lengthOfMonth());
            return new String[]{
                    year + "-" + pad(qStart) + "-01",
                    year + "-" + pad(qEnd) + "-" + lastDay + " 23:59:59"
            };
        }
        int lastDay = LocalDate.of(year, month, 1).lengthOfMonth();
        return new String[]{
                year + "-" + pad(month) + "-01",
                year + "-" + pad(month) + "-" + pad(lastDay) + " 23:59:59"
        };
    }

    private String pad(int n) {
        return n < 10 ? "0" + n : String.valueOf(n);
    }

    private BigDecimal toBigDecimal(Integer val) {
        return val == null ? BigDecimal.ZERO : new BigDecimal(val);
    }

    private BigDecimal nullSafe(BigDecimal val) {
        return val == null ? BigDecimal.ZERO : val;
    }
}
