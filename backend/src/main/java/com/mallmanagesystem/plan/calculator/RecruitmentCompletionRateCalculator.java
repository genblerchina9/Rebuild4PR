package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.mapper.AssetShopMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * 招商完成率计算器
 * 已租商铺数 / 总商铺数 * 100
 */
@Component
@RequiredArgsConstructor
public class RecruitmentCompletionRateCalculator implements KpiCalculator {

    private final AssetShopMapper assetShopMapper;

    @Override
    public String getIndicatorCode() {
        return "RECRUITMENT_COMPLETION_RATE";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<AssetShop> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetShop::getDeleted, 0);
        List<AssetShop> shops = assetShopMapper.selectList(wrapper);
        if (shops.isEmpty()) return BigDecimal.ZERO;

        long rented = shops.stream().filter(s -> "RENTED".equals(s.getStatus()) || "OCCUPIED".equals(s.getStatus())).count();
        return new BigDecimal(rented).multiply(new BigDecimal("100")).divide(new BigDecimal(shops.size()), 2, RoundingMode.HALF_UP);
    }
}
