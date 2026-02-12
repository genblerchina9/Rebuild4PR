package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.AssetBuilding;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.common.PageResult;

import java.util.List;
import java.util.Map;

/**
 * 建筑物Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
public interface IAssetBuildingService extends IService<AssetBuilding> {

    /**
     * 分页查询建筑物列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @param orgId   组织ID（可选，为null时不过滤）
     * @return 分页结果
     */
    PageResult<AssetBuilding> getBuildingPage(Integer page, Integer size, String keyword, Long orgId);

    /**
     * 获取所有建筑物列表
     *
     * @param orgId 组织ID（可选，为null时不过滤）
     * @return 建筑物列表
     */
    List<AssetBuilding> getAllBuildings(Long orgId);

    /**
     * 根据ID获取建筑物详情
     *
     * @param id 建筑物ID
     * @return 建筑物详情
     */
    AssetBuilding getBuildingById(Long id);

    /**
     * 创建建筑物
     *
     * @param building 建筑物信息
     * @return 创建结果
     */
    boolean createBuilding(AssetBuilding building);

    /**
     * 更新建筑物
     *
     * @param building 建筑物信息
     * @return 更新结果
     */
    boolean updateBuilding(AssetBuilding building);

    /**
     * 删除建筑物
     *
     * @param id 建筑物ID
     * @return 删除结果
     */
    boolean deleteBuilding(Long id);

    /**
     * 批量删除建筑物
     *
     * @param ids 建筑物ID列表
     * @return 删除结果
     */
    boolean deleteBuildings(List<Long> ids);

    /**
     * 更新建筑物状态
     *
     * @param id     建筑物ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateBuildingStatus(Long id, Integer status);

    /**
     * 检查建筑物编码是否存在
     *
     * @param buildingCode 建筑物编码
     * @param excludeId     排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkBuildingCodeExists(String buildingCode, Long excludeId);

    /**
     * 根据建筑物类型获取建筑物列表
     *
     * @param buildingType 建筑物类型
     * @return 建筑物列表
     */
    List<AssetBuilding> getBuildingsByType(String buildingType);

    /**
     * 获取建筑物楼层列表
     *
     * @param buildingId 建筑物ID
     * @return 楼层列表
     */
    List<AssetFloor> getBuildingFloors(Long buildingId);

    /**
     * 获取建筑物统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getBuildingStatistics();

    /**
     * 批量更新建筑物状态
     *
     * @param buildingIds 建筑物ID数组
     * @param status 状态
     * @return 更新数量
     */
    int batchUpdateStatus(Long[] buildingIds, Integer status);

    /**
     * 获取建筑物详细信息（包含楼层信息）
     *
     * @param buildingId 建筑物ID
     * @return 建筑物详细信息
     */
    Object getBuildingDetail(Long buildingId);

    /**
     * 检查建筑物名称唯一性
     *
     * @param buildingName 建筑物名称
     * @param excludeId 排除的ID
     * @return 是否唯一
     */
    boolean checkBuildingNameUnique(String buildingName, Long excludeId);
}