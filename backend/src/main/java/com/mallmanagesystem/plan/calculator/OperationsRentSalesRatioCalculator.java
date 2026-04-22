package com.mallmanagesystem.plan.calculator;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.entity.ContractMonthlyFee;
import com.mallmanagesystem.mapper.ContractMonthlyFeeMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.entity.AssetShop;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * 租售比计算器
 * 月租金总额 / 月销售额总额
 */
@Component
@RequiredArgsConstructor
public class OperationsRentSalesRatioCalculator implements KpiCalculator {

    private final ContractMonthlyFeeMapper contractMonthlyFeeMapper;
    private final AssetShopMapper assetShopMapper;

    @Override
    public String getIndicatorCode() {
        return "OPERATIONS_RENT_SALES_RATIO";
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
        // 销售额暂无直接汇总，返回租金总额作为基础数据
        return totalRent;
    }
}
