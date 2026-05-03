package com.mallmanagesystem.joint.calculator;

import com.mallmanagesystem.joint.entity.JointCommissionRate;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.entity.JointGuaranteeMonthly;
import lombok.Data;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 联营分成计算器
 *
 * @author system
 * @since 2026-03-28
 */
@Component
public class JointCommissionCalculator {

    /**
     * 根据合同、当前阶段、销售额匹配扣率
     *
     * @param rates         扣率设置列表
     * @param currentPeriod 当前阶段（如："第1年 (2024-01-01~2024-12-31)"）
     * @param sales         销售额
     * @return 匹配的扣率
     */
    public BigDecimal findMatchingRate(List<JointCommissionRate> rates, String currentPeriod, BigDecimal sales) {
        if (rates == null || rates.isEmpty()) {
            return BigDecimal.ZERO;
        }
        // 1. 筛选匹配当前阶段的扣率
        final String period = currentPeriod;
        List<JointCommissionRate> matchedRates = rates.stream()
                .filter(r -> "全部阶段".equals(r.getApplicableStage())
                        || (r.getApplicableStage() != null && period != null && r.getApplicableStage().contains(period)))
                .collect(Collectors.toList());
        if (matchedRates.isEmpty()) {
            // 如果没有匹配的，使用第一个扣率
            return rates.get(0).getCommissionRate();
        }
        // 2. 按扣率名称分组
        String rateName = matchedRates.get(0).getRateName();
        final String groupRateName = rateName;
        List<JointCommissionRate> sameRateGroup = matchedRates.stream()
                .filter(r -> r.getRateName().equals(groupRateName))
                .collect(Collectors.toList());
        // 3. 根据销售额匹配阶梯金额
        return applyTieredRate(sameRateGroup, sales);
    }

    /**
     * 应用阶梯扣率
     *
     * @param rates 同一扣率名称的多阶梯设置
     * @param sales 销售额
     * @return 匹配的扣率
     */
    public BigDecimal applyTieredRate(List<JointCommissionRate> rates, BigDecimal sales) {
        if (rates == null || rates.isEmpty()) {
            return BigDecimal.ZERO;
        }
        // 直接使用 tierAmountStart/tierAmountEnd 构建 RateTier
        List<RateTier> tiers = new ArrayList<>();
        for (JointCommissionRate r : rates) {
            RateTier tier = new RateTier();
            tier.setRate(r.getCommissionRate());
            tier.setMinSales(r.getTierAmountStart() != null ? r.getTierAmountStart() : BigDecimal.ZERO);
            tier.setMaxSales(r.getTierAmountEnd());
            tiers.add(tier);
        }
        // 按 minSales 排序
        Collections.sort(tiers, (t1, t2) -> t1.getMinSales().compareTo(t2.getMinSales()));
        // 销售额匹配阶梯
        for (RateTier tier : tiers) {
            if (tier.getMaxSales() == null || tier.getMaxSales().compareTo(BigDecimal.ZERO) == 0) {
                // 无上限
                if (sales.compareTo(tier.getMinSales()) >= 0) {
                    return tier.getRate();
                }
            } else {
                // 有上限
                if (sales.compareTo(tier.getMinSales()) >= 0
                    && sales.compareTo(tier.getMaxSales()) < 0) {
                    return tier.getRate();
                }
            }
        }
        // 默认返回最后一档
        return tiers.get(tiers.size() - 1).getRate();
    }

    /**
     * 计算分成金额
     *
     * @param contract 合同信息
     * @param monthly  月度数据
     * @param sales    实际销售额
     * @param rates    扣率设置列表
     * @return 计算结果
     */
    public CommissionResult calculate(JointContract contract, JointGuaranteeMonthly monthly,
                                       BigDecimal sales, List<JointCommissionRate> rates) {
        CommissionResult result = new CommissionResult();
        result.setActualSales(sales);
        // 获取匹配的扣率
        String periodName = null;
        if (monthly != null) {
            // 通过periodId查找对应的区段名称（简化处理，使用null）
            periodName = null;
        }
        BigDecimal effectiveRate = findMatchingRate(rates, periodName, sales);
        result.setAppliedRate(effectiveRate);
        // 根据结算模式计算
        String mode = contract.getSettlementMode();
        if ("COMMISSION".equals(mode)) {
            // 纯扣率：销售额 * 扣率
            BigDecimal commission = sales.multiply(effectiveRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            result.setTotalCommission(commission);
            result.setGuaranteeMet(null);
        } else if ("SALES_GUARANTEE".equals(mode) || "GROSS_PROFIT_GUARANTEE".equals(mode)) {
            // 保底/毛利保底
            if (monthly == null || monthly.getGuaranteedSales() == null) {
                // 无月度保底数据时，按纯扣率计算
                BigDecimal commission = sales.multiply(effectiveRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                result.setTotalCommission(commission);
                result.setGuaranteeMet(null);
                return result;
            }
            BigDecimal guaranteeAmount = monthly.getGuaranteedSales();
            BigDecimal guaranteeRate = monthly.getGuaranteedGrossProfit() != null
                    ? monthly.getGuaranteedGrossProfit() : effectiveRate;
            if (sales.compareTo(guaranteeAmount) >= 0) {
                // 达成保底：销售额 * 扣率
                BigDecimal commission = sales.multiply(effectiveRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                result.setTotalCommission(commission);
                result.setGuaranteeMet(true);
            } else {
                // 未达成保底：保底销售额 * 保底扣率
                BigDecimal commission = guaranteeAmount.multiply(guaranteeRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                result.setTotalCommission(commission);
                result.setGuaranteeMet(false);
                result.setSalesShortfall(guaranteeAmount.subtract(sales));
            }
        }
        return result;
    }

    // ========== 内部类 ==========

    /**
     * 阶梯扣率内部类
     */
    @Data
    public static class RateTier {
        /** 最小销售额 */
        private BigDecimal minSales;
        /** 最大销售额 */
        private BigDecimal maxSales;
        /** 扣率 */
        private BigDecimal rate;
    }

    /**
     * 分成计算结果
     */
    @Data
    public static class CommissionResult {
        /** 实际销售额 */
        private BigDecimal actualSales;
        /** 应用扣率 */
        private BigDecimal appliedRate;
        /** 是否达成保底 */
        private Boolean guaranteeMet;
        /** 销售差额 */
        private BigDecimal salesShortfall;
        /** 总分成 */
        private BigDecimal totalCommission;
    }
}
