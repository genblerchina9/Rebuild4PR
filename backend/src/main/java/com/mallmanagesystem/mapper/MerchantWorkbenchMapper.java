package com.mallmanagesystem.mapper;

import com.mallmanagesystem.vo.AssetLayerVO;
import com.mallmanagesystem.vo.AssetMerchantDetailVO;
import com.mallmanagesystem.vo.AssetTimelineEventVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 招商工作台Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Mapper
public interface MerchantWorkbenchMapper {

    /**
     * 根据楼层ID和图层类型查询资产列表（核心SQL，动态颜色计算）
     *
     * @param floorId 楼层ID
     * @param layerType 图层类型（BASIC/PLANNING/PROGRESS/OPERATION）
     * @return 资产图层VO列表（包含layerColor字段）
     */
    List<AssetLayerVO> selectFloorAssetsWithLayer(
            @Param("floorId") Long floorId,
            @Param("layerType") String layerType
    );

    /**
     * 根据资产ID查询资产详细信息（含招商信息）
     *
     * @param assetId 资产ID
     * @return 资产商户详情VO
     */
    AssetMerchantDetailVO selectAssetDetailById(@Param("assetId") Long assetId);

    /**
     * 查询招商进度分布
     *
     * @param floorId 楼层ID
     * @return 进度分布数据
     */
    List<Map<String, Object>> selectProgressDistribution(@Param("floorId") Long floorId);

    /**
     * 查询业态分布
     *
     * @param floorId 楼层ID
     * @return 业态分布数据
     */
    List<Map<String, Object>> selectBusinessTypeDistribution(@Param("floorId") Long floorId);

    /**
     * 查询面积统计
     *
     * @param floorId 楼层ID
     * @return 面积统计数据
     */
    Map<String, Object> selectAreaStatistics(@Param("floorId") Long floorId);

    /**
     * 查询各楼层出租率
     *
     * @return 各楼层出租率数据
     */
    List<Map<String, Object>> selectFloorLeaseRates();

    /**
     * 查询铺位档案时间线事件
     *
     * @param assetId 资产ID
     * @return 时间线事件列表
     */
    List<AssetTimelineEventVO> selectAssetTimelineEvents(@Param("assetId") Long assetId);

    /**
     * 查询铺位档案统计数据
     *
     * @param assetId 资产ID
     * @return 统计数据（totalMerchants, totalVacantDays, avgLeaseYears）
     */
    Map<String, Object> selectAssetArchiveStats(@Param("assetId") Long assetId);
}
