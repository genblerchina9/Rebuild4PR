package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantNegotiation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商户洽谈记录Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Mapper
public interface MerchantNegotiationMapper extends BaseMapper<MerchantNegotiation> {

    /**
     * 根据商户ID获取洽谈记录列表
     *
     * @param merchantId 商户ID
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> selectNegotiationsByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 根据任务ID获取洽谈记录列表
     *
     * @param taskId 任务ID
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> selectNegotiationsByTaskId(@Param("taskId") Long taskId);

    /**
     * 根据洽谈结果获取记录列表
     *
     * @param result 洽谈结果
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> selectNegotiationsByResult(@Param("result") String result);

    /**
     * 根据洽谈负责人获取记录列表
     *
     * @param negotiator 洽谈负责人
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> selectNegotiationsByNegotiator(@Param("negotiator") String negotiator);

    /**
     * 获取需要跟进的洽谈记录
     *
     * @return 需要跟进的洽谈记录列表
     */
    List<MerchantNegotiation> selectPendingFollowUps();

    /**
     * 获取最近的洽谈记录
     *
     * @param limit 限制数量
     * @return 最近的洽谈记录列表
     */
    List<MerchantNegotiation> selectRecentNegotiations(@Param("limit") int limit);
}
