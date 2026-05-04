package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SalesPayment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SalesPaymentMapper extends BaseMapper<SalesPayment> {
    List<SalesPayment> selectByReportId(@Param("reportId") Long reportId);
}
