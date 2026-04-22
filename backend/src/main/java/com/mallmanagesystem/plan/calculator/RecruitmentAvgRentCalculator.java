package com.mallmanagesystem.plan.calculator;

import com.mallmanagesystem.mapper.ContractMonthlyFeeMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.entity.AssetShop;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * 平均租金单价计算器
 * 月租金总额 / 总可租面积
 */
@Component
@RequiredArgsConstructor
public class RecruitmentAvgRentCalculator implements KpiCalculator {

    private final ContractMonthlyFeeMapper contractMonthlyFeeMapper;
    private final AssetShopMapper assetShopMapper;

    @Override
    public String getIndicatorCode() {
        return "RECRUITMENT_AVG_RENT";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<ContractMonthlyFee> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(ContractMonthlyFee::getYearMonth, periodStart.substring(0, 7))
               .le(ContractMonthlyFee::getYearMonth, periodEnd.substring(0, 7));
        List<ContractMonthlyFee> fees = contractMonthlyFeeMapper.selectList(wrapper);

        BigDecimal totalRent = BigDecimal.ZERO;
        for (ContractMonthlyFee fee : fees) {
            if (fee.getActualAmount() != null) {
                totalRent = totalRent.add(fee.getActualAmount());
            }
        }

        // 获取总可租面积
        LambdaQueryWrapper<AssetShop> shopWrapper = new LambdaQueryWrapper<>();
        shopWrapper.eq(AssetShop::getDeleted, 0);
        List<AssetShop> shops = assetShopMapper.selectList(shopWrapper);
        BigDecimal totalArea = BigDecimal.ZERO;
        for (AssetShop shop : shops) {
            if (shop.getArea() != null) {
                totalArea = totalArea.add(shop.getArea());
            }
        }

        if (totalArea.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return totalRent.divide(totalArea, 2, RoundingMode.HALF_UP);
    }
}
