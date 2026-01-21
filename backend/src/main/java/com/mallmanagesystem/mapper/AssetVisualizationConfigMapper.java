package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.AssetVisualizationConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 资产可视化配置Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Mapper
public interface AssetVisualizationConfigMapper extends BaseMapper<AssetVisualizationConfig> {

    /**
     * 根据楼层ID和资产类型获取配置
     *
     * @param floorId 楼层ID
     * @param assetType 资产类型
     * @return 配置列表
     */
    List<AssetVisualizationConfig> selectByFloorIdAndAssetType(
            @Param("floorId") Long floorId,
            @Param("assetType") String assetType);

    /**
     * 根据楼层ID获取所有配置
     *
     * @param floorId 楼层ID
     * @return 配置列表
     */
    List<AssetVisualizationConfig> selectByFloorId(@Param("floorId") Long floorId);

    /**
     * 根据资产ID和资产类型获取配置
     *
     * @param assetId 资产ID
     * @param assetType 资产类型
     * @return 配置
     */
    AssetVisualizationConfig selectByAssetIdAndType(
            @Param("assetId") Long assetId,
            @Param("assetType") String assetType);
}
