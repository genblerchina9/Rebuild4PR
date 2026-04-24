package com.mallmanagesystem.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 商户旅程数据聚合Mapper
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
@Mapper
public interface MerchantJourneyMapper {

    /** 获取商户首次接触日期（最早的洽谈记录） */
    Map<String, Object> selectFirstContactDate(@Param("merchantId") Long merchantId);

    /** 获取商户意向阶段数据 */
    List<Map<String, Object>> selectIntentionStages(@Param("merchantId") Long merchantId);

    /** 获取商户合同阶段数据（含铺位和品牌信息） */
    List<Map<String, Object>> selectContractStages(@Param("merchantId") Long merchantId);

    /** 根据合同ID列表获取装修阶段数据 */
    List<Map<String, Object>> selectRenovationStages(@Param("contractIds") List<Long> contractIds);

    /** 获取商户月度销售趋势（最近12个月） */
    List<Map<String, Object>> selectSalesMonthlyTrend(@Param("merchantId") Long merchantId);

    /** 获取付款记录数量 */
    Integer selectPaymentRecordCount(@Param("merchantId") Long merchantId);

    /** 获取退场/终止阶段数据 */
    List<Map<String, Object>> selectTerminationStages(@Param("merchantId") Long merchantId);

    /** 获取关联铺位编号列表 */
    List<String> selectRelatedShopCodes(@Param("merchantId") Long merchantId);

    /** 获取合同数量 */
    Integer selectContractCount(@Param("merchantId") Long merchantId);

    /** 按关键词搜索商户 */
    List<Map<String, Object>> searchMerchants(@Param("keyword") String keyword);
}
