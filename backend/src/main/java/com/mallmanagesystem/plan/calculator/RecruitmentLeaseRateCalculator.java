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
 * 出租率计算器
 * 已租面积 / 总可租面积 * 100
 */
@Component
@RequiredArgsConstructor
public class RecruitmentLeaseRateCalculator implements KpiCalculator {

    private final AssetShopMapper assetShopMapper;

    @Override
    public String getIndicatorCode() {
        return "RECRUITMENT_LEASE_RATE";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<AssetShop> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetShop::getDeleted, 0);
        List<AssetShop> shops = assetShopMapper.selectList(wrapper);
        if (shops.isEmpty()) return BigDecimal.ZERO;

        int rented = 0;
        int total = shops.size();
        for (AssetShop shop : shops) {
            if ("RENTED".equals(shop.getStatus()) || "OCCUPIED".equals(shop.getStatus())) {
                rented++;
            }
        }
        return new BigDecimal(rented).multiply(new BigDecimal("100")).divide(new BigDecimal(total), 2, RoundingMode.HALF_UP);
    }
}
