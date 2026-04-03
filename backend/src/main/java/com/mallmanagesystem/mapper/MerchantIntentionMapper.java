package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantIntention;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 意向管理Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Mapper
public interface MerchantIntentionMapper extends BaseMapper<MerchantIntention> {

    /**
     * 检查意向书编号是否存在
     *
     * @param intentionNo 意向书编号
     * @param excludeId   排除的ID（用于更新时检查）
     * @return 存在数量
     */
    int checkIntentionNoExists(@Param("intentionNo") String intentionNo, @Param("excludeId") Long excludeId);

    /**
     * 根据商户ID获取意向列表
     *
     * @param merchantId 商户ID
     * @return 意向列表
     */
    List<MerchantIntention> selectIntentionsByMerchantId(@Param("merchantId") Long merchantId, @Param("effectiveOrgId") Long effectiveOrgId);

    /**
     * 根据资产ID获取意向列表
     *
     * @param assetId 资产ID
     * @return 意向列表
     */
    List<MerchantIntention> selectIntentionsByAssetId(@Param("assetId") Long assetId, @Param("effectiveOrgId") Long effectiveOrgId);

    /**
     * 根据意向状态获取意向列表
     *
     * @param intentionStatus 意向状态
     * @return 意向列表
     */
    List<MerchantIntention> selectIntentionsByStatus(@Param("intentionStatus") String intentionStatus, @Param("effectiveOrgId") Long effectiveOrgId);

    /**
     * 获取即将到期的意向列表
     *
     * @param days 天数
     * @return 即将到期的意向列表
     */
    List<MerchantIntention> selectExpiringIntentions(@Param("days") int days, @Param("effectiveOrgId") Long effectiveOrgId);

    /**
     * 根据合同ID获取意向列表
     *
     * @param contractId 合同ID
     * @return 意向列表
     */
    List<MerchantIntention> selectIntentionsByContractId(@Param("contractId") Long contractId, @Param("effectiveOrgId") Long effectiveOrgId);

    /**
     * 获取有效的意向列表
     *
     * @return 有效的意向列表
     */
    List<MerchantIntention> selectActiveIntentions(@Param("effectiveOrgId") Long effectiveOrgId);

    /**
     * 检查意向确认单编号是否存在
     *
     * @param confirmationNo 意向确认单编号
     * @param excludeId      排除的ID
     * @return 存在数量
     */
    int checkConfirmationNoExists(@Param("confirmationNo") String confirmationNo, @Param("excludeId") Long excludeId);

    /**
     * 根据确认状态获取意向列表
     *
     * @param confirmationStatus 确认状态
     * @return 意向列表
     */
    List<MerchantIntention> selectByConfirmationStatus(@Param("confirmationStatus") String confirmationStatus, @Param("effectiveOrgId") Long effectiveOrgId);
}
