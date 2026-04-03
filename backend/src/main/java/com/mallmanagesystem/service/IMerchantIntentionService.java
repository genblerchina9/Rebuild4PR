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
    PageResult<MerchantIntention> getIntentionPage(Integer page, Integer size, String keyword, Long merchantId, Long assetId, String intentionStatus, String confirmationStatus, Long effectiveOrgId);

    /**
     * 获取所有意向列表
     *
     * @return 意向列表
     */
    List<MerchantIntention> getAllIntentions(Long effectiveOrgId);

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
    List<MerchantIntention> getIntentionsByMerchantId(Long merchantId, Long effectiveOrgId);

    /**
     * 根据资产ID获取意向列表
     *
     * @param assetId 资产ID
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByAssetId(Long assetId, Long effectiveOrgId);

    /**
     * 根据意向状态获取意向列表
     *
     * @param intentionStatus 意向状态
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByStatus(String intentionStatus, Long effectiveOrgId);

    /**
     * 获取即将到期的意向列表
     *
     * @param days 天数
     * @return 即将到期的意向列表
     */
    List<MerchantIntention> getExpiringIntentions(int days, Long effectiveOrgId);

    /**
     * 根据合同ID获取意向列表
     *
     * @param contractId 合同ID
     * @return 意向列表
     */
    List<MerchantIntention> getIntentionsByContractId(Long contractId, Long effectiveOrgId);

    /**
     * 获取有效的意向列表
     *
     * @return 有效的意向列表
     */
    List<MerchantIntention> getActiveIntentions(Long effectiveOrgId);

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
    Map<String, Object> getIntentionStatistics(Long effectiveOrgId);

    // ========================================
    // 意向确认相关方法
    // ========================================

    /**
     * 生成意向确认单编号
     *
     * @return 确认单编号
     */
    String generateConfirmNo();

    /**
     * 提交意向确认审核
     *
     * @param id 意向ID
     * @return 提交结果
     */
    boolean submitConfirm(Long id);

    /**
     * 审核通过意向确认单
     *
     * @param id     意向ID
     * @param remark 审核备注
     * @return 审核结果
     */
    boolean approveConfirm(Long id, String remark);

    /**
     * 拒绝意向确认单
     *
     * @param id     意向ID
     * @param reason 拒绝原因
     * @return 拒绝结果
     */
    boolean rejectConfirm(Long id, String reason);

    /**
     * 品牌方确认
     *
     * @param id     意向ID
     * @param remark 确认备注
     * @return 确认结果
     */
    boolean brandConfirm(Long id, String remark);

    /**
     * 作废意向确认单
     *
     * @param id     意向ID
     * @param reason 作废原因
     * @return 作废结果
     */
    boolean voidConfirm(Long id, String reason);

    /**
     * 检查意向确认单编号是否存在
     *
     * @param confirmationNo 确认单编号
     * @param excludeId      排除的ID
     * @return 是否存在
     */
    boolean checkConfirmationNoExists(String confirmationNo, Long excludeId);
}
