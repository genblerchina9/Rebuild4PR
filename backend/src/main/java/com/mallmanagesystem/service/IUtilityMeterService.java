package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.UtilityMeter;
import com.mallmanagesystem.vo.UtilityMeterVO;

import java.util.List;

public interface IUtilityMeterService extends IService<UtilityMeter> {

    Page<UtilityMeterVO> selectPage(Page<UtilityMeterVO> page, String meterType, String meterUsage,
                                     Long buildingId, Long floorId, String status, String keyword);

    UtilityMeter createMeter(UtilityMeter meter);

    UtilityMeter updateMeter(UtilityMeter meter);

    void deleteMeter(Long id);

    void bindContract(Long meterId, Long contractId);

    /** 换表：停用旧表并记录最终读数，创建新表 */
    UtilityMeter replaceMeter(Long oldMeterId, UtilityMeter newMeter, java.math.BigDecimal finalReading);

    List<UtilityMeter> getByShopId(Long shopId);

    /** 查询分摊范围内的活跃商户自用表 */
    List<UtilityMeter> getPrivateMetersInScope(UtilityMeter publicMeter);
}
