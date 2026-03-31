package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.AssetFloor;
import com.mallmanagesystem.common.PageResult;

import java.util.List;
import java.util.Map;

/**
 * 楼层Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
public interface IAssetFloorService extends IService<AssetFloor> {

    /**
     * 分页查询楼层列表
     *
     * @param page 页码
     * @param size 每页大小
     * @param buildingId 建筑物ID
     * @param keyword 关键词搜索
     * @param status 状态
     * @return 分页结果
     */
    PageResult<AssetFloor> getFloorPage(Integer page, Integer size, Long buildingId, String keyword, Integer status, Long effectiveOrgId);

    /**
     * 获取所有楼层列表
     *
     * @return 楼层列表
     */
    List<AssetFloor> getAllFloors();

    /**
     * 根据建筑物ID获取楼层列表
     *
     * @param buildingId 建筑物ID
     * @return 楼层列表
     */
    List<AssetFloor> getFloorsByBuildingId(Long buildingId);

    /**
     * 根据ID获取楼层详情
     *
     * @param id 楼层ID
     * @return 楼层详情
     */
    AssetFloor getFloorById(Long id);

    /**
     * 创建楼层
     *
     * @param floor 楼层信息
     * @return 创建结果
     */
    boolean createFloor(AssetFloor floor);

    /**
     * 更新楼层
     *
     * @param floor 楼层信息
     * @return 更新结果
     */
    boolean updateFloor(AssetFloor floor);

    /**
     * 删除楼层
     *
     * @param id 楼层ID
     * @return 删除结果
     */
    boolean deleteFloor(Long id);

    /**
     * 批量删除楼层
     *
     * @param ids 楼层ID列表
     * @return 删除结果
     */
    boolean deleteFloors(List<Long> ids);

    /**
     * 更新楼层状态
     *
     * @param id 楼层ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateFloorStatus(Long id, Integer status);

    /**
     * 检查楼层编码是否存在
     *
     * @param floorCode 楼层编码
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkFloorCodeExists(String floorCode, Long excludeId);

    /**
     * 检查楼层号在建筑物内是否重复
     *
     * @param buildingId 建筑物ID
     * @param floorNumber 楼层号
     * @param excludeId 排除的ID
     * @return 是否重复
     */
    boolean checkFloorNumberExists(Long buildingId, Integer floorNumber, Long excludeId);

    /**
     * 获取楼层统计信息
     *
     * @param buildingId 建筑物ID（可选）
     * @return 统计信息
     */
    Map<String, Object> getFloorStatistics(Long buildingId);

    /**
     * 批量更新楼层状态
     *
     * @param floorIds 楼层ID数组
     * @param status 状态
     * @return 更新数量
     */
    int batchUpdateStatus(Long[] floorIds, Integer status);

    /**
     * 获取楼层详细信息（包含建筑物信息）
     *
     * @param floorId 楼层ID
     * @return 楼层详细信息
     */
    Object getFloorDetail(Long floorId);

    /**
     * 获取楼层列表（包含建筑物信息）
     *
     * @return 楼层列表
     */
    List<AssetFloor> getFloorListWithBuilding();
}