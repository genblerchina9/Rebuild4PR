package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.AssetVisualizationConfig;

import java.util.List;

/**
 * 资产可视化配置Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
public interface IAssetVisualizationConfigService extends IService<AssetVisualizationConfig> {

    /**
     * 根据楼层ID获取所有配置
     *
     * @param floorId 楼层ID
     * @return 配置列表
     */
    List<AssetVisualizationConfig> getByFloorId(Long floorId);

    /**
     * 根据楼层ID和资产类型获取配置
     *
     * @param floorId   楼层ID
     * @param assetType 资产类型
     * @return 配置列表
     */
    List<AssetVisualizationConfig> getByFloorIdAndAssetType(Long floorId, String assetType);

    /**
     * 根据资产ID和资产类型获取配置
     *
     * @param assetId   资产ID
     * @param assetType 资产类型
     * @return 配置
     */
    AssetVisualizationConfig getByAssetIdAndType(Long assetId, String assetType);

    /**
     * 保存或更新配置
     *
     * @param config 配置信息
     * @return 操作结果
     */
    boolean saveOrUpdateConfig(AssetVisualizationConfig config);

    /**
     * 删除配置
     *
     * @param id 配置ID
     * @return 删除结果
     */
    boolean deleteConfig(Long id);

    /**
     * 根据资产ID和类型删除配置
     *
     * @param assetId   资产ID
     * @param assetType 资产类型
     * @return 删除结果
     */
    boolean deleteByAssetIdAndType(Long assetId, String assetType);
}
