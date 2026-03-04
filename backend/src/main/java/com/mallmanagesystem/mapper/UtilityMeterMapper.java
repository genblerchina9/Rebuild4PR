package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.entity.UtilityMeter;
import com.mallmanagesystem.vo.UtilityMeterVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UtilityMeterMapper extends BaseMapper<UtilityMeter> {

    Page<UtilityMeterVO> selectMeterPage(Page<UtilityMeterVO> page,
                                          @Param("meterType") String meterType,
                                          @Param("meterUsage") String meterUsage,
                                          @Param("buildingId") Long buildingId,
                                          @Param("floorId") Long floorId,
                                          @Param("status") String status,
                                          @Param("keyword") String keyword);
}
