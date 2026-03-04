package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.UtilityPriceConfig;
import com.mallmanagesystem.mapper.UtilityPriceConfigMapper;
import com.mallmanagesystem.service.IUtilityPriceConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UtilityPriceConfigServiceImpl extends ServiceImpl<UtilityPriceConfigMapper, UtilityPriceConfig> implements IUtilityPriceConfigService {

    @Override
    public List<UtilityPriceConfig> listAll() {
        LambdaQueryWrapper<UtilityPriceConfig> w = new LambdaQueryWrapper<>();
        w.eq(UtilityPriceConfig::getDeleted, 0).orderByAsc(UtilityPriceConfig::getMeterType)
         .orderByDesc(UtilityPriceConfig::getEffectiveDate);
        return this.list(w);
    }

    @Override
    public UtilityPriceConfig saveOrUpdateConfig(UtilityPriceConfig config) {
        if (config.getUnitPrice() == null || config.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw BusinessException.badRequest("单价必须大于0");
        }
        if (config.getId() != null) {
            this.updateById(config);
        } else {
            this.save(config);
        }
        return this.getById(config.getId());
    }

    @Override
    public void deleteConfig(Long id) {
        UtilityPriceConfig config = this.getById(id);
        if (config == null) {
            throw BusinessException.notFound("单价配置不存在");
        }
        config.setDeleted(1);
        this.updateById(config);
    }

    @Override
    public BigDecimal getEffectivePrice(String meterType, String yearMonth) {
        LocalDate parsedDate;
        try {
            parsedDate = YearMonth.parse(yearMonth).atDay(1);
        } catch (Exception e) {
            parsedDate = LocalDate.now();
        }
        final LocalDate targetDate = parsedDate;

        LambdaQueryWrapper<UtilityPriceConfig> w = new LambdaQueryWrapper<>();
        w.eq(UtilityPriceConfig::getMeterType, meterType)
         .eq(UtilityPriceConfig::getDeleted, 0)
         .le(UtilityPriceConfig::getEffectiveDate, targetDate)
         .and(ww -> ww.isNull(UtilityPriceConfig::getExpireDate)
                      .or().ge(UtilityPriceConfig::getExpireDate, targetDate))
         .orderByDesc(UtilityPriceConfig::getEffectiveDate)
         .last("LIMIT 1");
        UtilityPriceConfig config = this.getOne(w);
        if (config != null) {
            return config.getUnitPrice();
        }

        // 回退到默认单价
        LambdaQueryWrapper<UtilityPriceConfig> dw = new LambdaQueryWrapper<>();
        dw.eq(UtilityPriceConfig::getMeterType, meterType)
          .eq(UtilityPriceConfig::getIsDefault, 1)
          .eq(UtilityPriceConfig::getDeleted, 0)
          .last("LIMIT 1");
        UtilityPriceConfig defaultConfig = this.getOne(dw);
        return defaultConfig != null ? defaultConfig.getUnitPrice() : null;
    }
}
