package com.mallmanagesystem.service;

import com.mallmanagesystem.vo.MerchantJourneyVO;

import java.util.List;
import java.util.Map;

/**
 * 商户旅程服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-24
 */
public interface IMerchantJourneyService {

    /**
     * 获取商户旅程详情
     *
     * @param merchantId 商户ID
     * @return 商户旅程VO
     */
    MerchantJourneyVO getJourney(Long merchantId);

    /**
     * 按关键词搜索商户
     *
     * @param keyword 关键词
     * @return 商户列表
     */
    List<Map<String, Object>> searchMerchants(String keyword);
}
