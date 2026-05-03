package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantSalesPayment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MerchantSalesPaymentMapper extends BaseMapper<MerchantSalesPayment> {
    List<MerchantSalesPayment> selectByReportId(@Param("reportId") Long reportId);
}
