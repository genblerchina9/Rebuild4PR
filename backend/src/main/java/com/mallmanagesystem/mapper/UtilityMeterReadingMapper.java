package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.UtilityMeterReading;
import com.mallmanagesystem.vo.UtilityReadingVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

@Mapper
public interface UtilityMeterReadingMapper extends BaseMapper<UtilityMeterReading> {

    Page<UtilityReadingVO> selectReadingPage(Page<UtilityReadingVO> page,
                                              @Param("meterType") String meterType,
                                              @Param("readingMonth") String readingMonth,
                                              @Param("status") String status,
                                              @Param("meterUsage") String meterUsage,
                                              @Param("keyword") String keyword);

    BigDecimal sumUsageByShopAndMonth(@Param("shopId") Long shopId,
                                      @Param("readingMonth") String readingMonth,
                                      @Param("meterType") String meterType);
}
