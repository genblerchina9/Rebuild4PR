package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.UtilityMeterReading;
import com.mallmanagesystem.vo.UtilityReadingVO;
import com.mallmanagesystem.vo.UtilityStatisticsVO;

import java.util.List;
import java.util.Map;

public interface IUtilityReadingService extends IService<UtilityMeterReading> {

    Page<UtilityReadingVO> selectPage(Page<UtilityReadingVO> page, String meterType,
                                       String readingMonth, String status, String meterUsage, String keyword);

    UtilityMeterReading submitReading(UtilityMeterReading reading);

    List<UtilityMeterReading> batchSubmit(List<UtilityMeterReading> readings);

    void confirmReading(Long id);

    void batchConfirm(List<Long> ids);

    /** 生成费用 → 写入 contract_monthly_fee */
    void generateFee(Long readingId);

    void batchGenerateFee(List<Long> ids);

    /** 公摊计算 */
    int calculateShare(Long publicReadingId);

    /** 导入 */
    Map<String, Object> importReadings(List<Map<String, String>> dataRows);

    UtilityStatisticsVO getStatistics(String readingMonth, String meterType);
}
