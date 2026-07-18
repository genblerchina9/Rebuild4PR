package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface JointReportMapper {

    List<SalesCommissionVO> selectR9Commission(@Param("p") Map<String, Object> params);

    List<GuaranteeTrackingVO> selectR10Guarantee(@Param("p") Map<String, Object> params);

    List<SettlementProgressVO> selectR11Settlement(@Param("p") Map<String, Object> params);

    Map<String, Object> selectR12CurrentMonthSales(@Param("p") Map<String, Object> params);

    Map<String, Object> selectR12YtdSales(@Param("p") Map<String, Object> params);

    Map<String, Object> selectR12LatestSettlement(@Param("p") Map<String, Object> params);

    Map<String, Object> selectR12CurrentGuarantee(@Param("p") Map<String, Object> params);

    List<Map<String, Object>> selectR12SalesTrend(@Param("p") Map<String, Object> params);

    List<Map<String, Object>> selectR12MerchantList(@Param("p") Map<String, Object> params);
}
