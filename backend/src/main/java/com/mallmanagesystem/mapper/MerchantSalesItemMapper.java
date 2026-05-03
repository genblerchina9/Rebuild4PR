package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantSalesItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MerchantSalesItemMapper extends BaseMapper<MerchantSalesItem> {
    List<MerchantSalesItem> selectByReportId(@Param("reportId") Long reportId);
}
