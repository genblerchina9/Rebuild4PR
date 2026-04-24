package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.BatchIntentionDTO;
import com.mallmanagesystem.dto.MerchantEntryDTO;
import com.mallmanagesystem.dto.MerchantExitDTO;
import com.mallmanagesystem.dto.QuickIntentionDTO;
import com.mallmanagesystem.vo.AssetArchiveVO;
import com.mallmanagesystem.vo.AssetLifecycleVO;
import com.mallmanagesystem.vo.AssetMerchantDetailVO;
import com.mallmanagesystem.vo.MerchantStatisticsVO;
import com.mallmanagesystem.vo.MerchantWorkbenchFloorVO;

/**
 * 招商工作台Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public interface IMerchantWorkbenchService {

    /**
     * 根据楼层ID和图层类型获取楼层数据
     *
     * @param floorId 楼层ID
     * @param layerType 图层类型（BASIC/PLANNING/PROGRESS/OPERATION）
     * @return 楼层数据VO（包含资产列表和统计信息）
     */
    MerchantWorkbenchFloorVO getFloorDataByLayer(Long floorId, String layerType);

    /**
     * 根据资产ID获取资产详细信息
     *
     * @param assetId 资产ID
     * @return 资产商户详情VO
     */
    AssetMerchantDetailVO getAssetDetail(Long assetId);

    /**
     * 根据资产ID获取生命周期数据
     *
     * @param assetId 资产ID
     * @return 生命周期VO（包含当前阶段和7个阶段状态）
     */
    AssetLifecycleVO getLifecycleData(Long assetId);

    /**
     * 快速创建意向
     *
     * @param dto 快速创建意向DTO
     */
    void quickCreateIntention(QuickIntentionDTO dto);

    /**
     * 批量创建意向（多铺位）
     *
     * @param dto 批量创建意向DTO
     */
    void batchCreateIntention(BatchIntentionDTO dto);

    /**
     * 获取楼层统计数据
     *
     * @param floorId 楼层ID
     * @return 统计数据VO
     */
    MerchantStatisticsVO getStatistics(Long floorId);

    /**
     * 设置铺位关联政策
     *
     * @param assetId 资产ID
     * @param policyId 政策ID
     */
    void setAssetPolicy(Long assetId, Long policyId);

    /**
     * 设置铺位业态规划
     *
     * @param assetId 资产ID
     * @param businessTypeId 业态类型ID（null或0表示清除）
     */
    void setAssetBusinessType(Long assetId, Long businessTypeId);

    /**
     * 商户进场
     *
     * @param dto 进场DTO
     */
    void merchantEntry(MerchantEntryDTO dto);

    /**
     * 商户退场
     *
     * @param dto 退场DTO
     */
    void merchantExit(MerchantExitDTO dto);

    /**
     * 获取铺位档案（完整历史时间线）
     *
     * @param assetId 资产ID
     * @return 铺位档案VO
     */
    AssetArchiveVO getAssetArchive(Long assetId);
}
