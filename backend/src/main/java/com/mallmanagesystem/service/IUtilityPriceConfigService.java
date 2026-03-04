package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.UtilityPriceConfig;

import java.math.BigDecimal;
import java.util.List;

public interface IUtilityPriceConfigService extends IService<UtilityPriceConfig> {

    List<UtilityPriceConfig> listAll();

    UtilityPriceConfig saveOrUpdateConfig(UtilityPriceConfig config);

    void deleteConfig(Long id);

    /** 获取指定类型在指定月份的有效单价 */
    BigDecimal getEffectivePrice(String meterType, String yearMonth);
}
