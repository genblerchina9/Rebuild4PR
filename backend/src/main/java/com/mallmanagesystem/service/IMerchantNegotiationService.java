package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantNegotiation;

import java.util.List;
import java.util.Map;

/**
 * 商户洽谈记录Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantNegotiationService extends IService<MerchantNegotiation> {

    /**
     * 分页查询洽谈记录列表
     *
     * @param page          页码
     * @param size          每页大小
     * @param keyword       关键词搜索
     * @param merchantId    商户ID
     * @param negotiationType 洽谈方式
     * @param result        洽谈结果
     * @return 分页结果
     */
    PageResult<MerchantNegotiation> getNegotiationPage(Integer page, Integer size, String keyword, Long merchantId, String brandId, Long assetId, String negotiationType, String result);

    /**
     * 获取所有洽谈记录列表
     *
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> getAllNegotiations();

    /**
     * 根据ID获取洽谈记录详情
     *
     * @param id 洽谈ID
     * @return 洽谈记录详情
     */
    MerchantNegotiation getNegotiationById(Long id);

    /**
     * 创建洽谈记录
     *
     * @param negotiation 洽谈记录信息
     * @return 创建结果
     */
    boolean createNegotiation(MerchantNegotiation negotiation);

    /**
     * 更新洽谈记录
     *
     * @param negotiation 洽谈记录信息
     * @return 更新结果
     */
    boolean updateNegotiation(MerchantNegotiation negotiation);

    /**
     * 删除洽谈记录
     *
     * @param id 洽谈ID
     * @return 删除结果
     */
    boolean deleteNegotiation(Long id);

    /**
     * 批量删除洽谈记录
     *
     * @param ids 洽谈ID列表
     * @return 删除结果
     */
    boolean deleteNegotiations(List<Long> ids);

    /**
     * 更新洽谈记录状态
     *
     * @param id     洽谈ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateNegotiationStatus(Long id, Integer status);

    /**
     * 根据商户ID获取洽谈记录列表
     *
     * @param merchantId 商户ID
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> getNegotiationsByMerchantId(Long merchantId);

    /**
     * 根据任务ID获取洽谈记录列表
     *
     * @param taskId 任务ID
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> getNegotiationsByTaskId(Long taskId);

    /**
     * 根据意向ID获取洽谈记录列表
     *
     * @param intentionId 意向ID
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> getNegotiationsByIntentionId(Long intentionId);

    /**
     * 根据洽谈结果获取记录列表
     *
     * @param result 洽谈结果
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> getNegotiationsByResult(String result);

    /**
     * 根据洽谈负责人获取记录列表
     *
     * @param negotiator 洽谈负责人
     * @return 洽谈记录列表
     */
    List<MerchantNegotiation> getNegotiationsByNegotiator(String negotiator);

    /**
     * 获取需要跟进的洽谈记录
     *
     * @return 需要跟进的洽谈记录列表
     */
    List<MerchantNegotiation> getPendingFollowUps();

    /**
     * 获取最近的洽谈记录
     *
     * @param limit 限制数量
     * @return 最近的洽谈记录列表
     */
    List<MerchantNegotiation> getRecentNegotiations(int limit);

    /**
     * 获取洽谈记录统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getNegotiationStatistics();
}
