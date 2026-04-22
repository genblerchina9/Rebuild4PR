package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.entity.AssetShop;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 品牌引进数计算器
 * 统计已租/已入驻的不同商户数量
 */
@Component
@RequiredArgsConstructor
public class RecruitmentBrandCountCalculator implements KpiCalculator {

    private final AssetShopMapper assetShopMapper;

    @Override
    public String getIndicatorCode() {
        return "RECRUITMENT_BRAND_COUNT";
    }

    @Override
    public BigDecimal calculate(String periodStart, String periodEnd, Map<String, Object> params) {
        LambdaQueryWrapper<AssetShop> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AssetShop::getDeleted, 0)
               .in(AssetShop::getStatus, "RENTED", "OCCUPIED");
        List<AssetShop> shops = assetShopMapper.selectList(wrapper);
        // 统计不同的计划商户数
        long brandCount = shops.stream()
                .map(AssetShop::getPlannedBusiness)
                .filter(n -> n != null && !n.isEmpty())
                .distinct()
                .count();
        return new BigDecimal(brandCount);
    }
}
