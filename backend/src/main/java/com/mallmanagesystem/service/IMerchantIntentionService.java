package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantIntention;

import java.util.List;
import java.util.Map;

/**
 * 意向管理Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantIntentionService extends IService<MerchantIntention> {

    /**
     * 分页查询意向列表
     *
     * @param page            页码
     * @param size            每页大小
     * @param keyword         关键词搜索
     * @param merchantId      商户ID
     * @param assetId         资产ID
     * @param intentionStatus 意向状态
     * @return 分页结果
     */
    PageResult<MerchantIntention> getIntentionPage(Integer page, Integer size, String keyword, Long merchantId, Long assetId, String intentionStatus);

    /**
     * 获取所有意向列表
     *
     * @return 意向列表
     */
    List<MerchantIntention> getAllIntentions();

    /**
     * 根据ID获取意向详情
     *
     * @param id 意向ID
     * @return 意向详情
     */
    MerchantIntention getIntentionById(Long id);

    /**
     * 创建意向
     *
     * @param intention 意向信息
     * @return 创建结果
     */
    boolean createIntention(MerchantIntention intention);

    /**
     * 更新意向
     *
     * @param intention 意向信息
     * @return 更新结果
     */
    boolean updateIntention(MerchantIntention intention);

    /**
     * 删除意向
     *
     * @param id 意向ID
     * @return 删除结果
     */
    boolean deleteIntention(Long id);

    /**
     * 批量删除意向
     *
     * @param ids 意向ID列表
     * @return 删除结果
     */
    boolean deleteIntentions(List<Long> ids);

    /**
     * 更新意向状态
     *
     * @param id              意向ID
     * @param intentionStatus 意向状态
     * @return 更新结果
     */
    boolean updateIntentionStatus(Long id, String intentionStatus);

    /**
     * 检查意向书编号是否存在
     *
     * @param intentionNo 意向书编号
     * @param excludeId   排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkIntentionNoExists(String intentionNo, Long excludeId);

    /**
     * 根据商户ID获取意向列表
     *
     * @param merchantId 商户ID
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByMerchantId(Long merchantId);

    /**
     * 根据资产ID获取意向列表
     *
     * @param assetId 资产ID
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByAssetId(Long assetId);

    /**
     * 根据意向状态获取意向列表
     *
     * @param intentionStatus 意向状态
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByStatus(String intentionStatus);

    /**
     * 获取即将到期的意向列表
     *
     * @param days 天数
     * @return 即将到期的意向列表
     */
    List<MerchantIntention> getExpiringIntentions(int days);

    /**
     * 根据合同ID获取意向列表
     *
     * @param contractId 合同ID
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByContractId(Long contractId);

    /**
     * 获取有效的意向列表
     *
     * @return 有效的意向列表
     */
    List<MerchantIntention> getActiveIntentions();

    /**
     * 转意向为合同
     *
     * @param id        意向ID
     * @param contractId 合同ID
     * @return 转换结果
     */
    boolean convertToContract(Long id, Long contractId);

    /**
     * 取消意向
     *
     * @param id     意向ID
     * @param reason 取消原因
     * @return 取消结果
     */
    boolean cancelIntention(Long id, String reason);

    /**
     * 获取意向统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getIntentionStatistics();
}
