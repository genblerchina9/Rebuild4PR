package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetWarehouse;

import java.util.List;
import java.util.Map;

/**
 * 仓库Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
public interface IAssetWarehouseService extends IService<AssetWarehouse> {

    /**
     * 分页查询仓库列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @param status  状态筛选
     * @return 分页结果
     */
    PageResult<AssetWarehouse> getPage(Integer page, Integer size, String keyword, String status);

    /**
     * 获取所有仓库列表
     *
     * @return 仓库列表
     */
    List<AssetWarehouse> getAll();

    /**
     * 根据ID获取仓库详情
     *
     * @param id 仓库ID
     * @return 仓库详情
     */
    AssetWarehouse getById(Long id);

    /**
     * 创建仓库
     *
     * @param warehouse 仓库信息
     * @return 创建结果
     */
    boolean create(AssetWarehouse warehouse);

    /**
     * 更新仓库
     *
     * @param warehouse 仓库信息
     * @return 更新结果
     */
    boolean update(AssetWarehouse warehouse);

    /**
     * 删除仓库
     *
     * @param id 仓库ID
     * @return 删除结果
     */
    boolean delete(Long id);

    /**
     * 批量删除仓库
     *
     * @param ids 仓库ID列表
     * @return 删除结果
     */
    boolean deleteBatch(List<Long> ids);

    /**
     * 更新仓库状态
     *
     * @param id     仓库ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateStatus(Long id, String status);

    /**
     * 检查仓库编码是否存在
     *
     * @param warehouseCode 仓库编码
     * @param excludeId     排除的ID
     * @return 是否存在
     */
    boolean checkCodeExists(String warehouseCode, Long excludeId);

    /**
     * 根据楼层ID获取仓库列表
     *
     * @param floorId 楼层ID
     * @return 仓库列表
     */
    List<AssetWarehouse> getByFloorId(Long floorId);

    /**
     * 根据建筑物ID获取仓库列表
     *
     * @param buildingId 建筑物ID
     * @return 仓库列表
     */
    List<AssetWarehouse> getByBuildingId(Long buildingId);

    /**
     * 获取仓库统计信息
     *
     * @param floorId    楼层ID（可选）
     * @param buildingId 建筑物ID（可选）
     * @return 统计信息
     */
    Map<String, Object> getStatistics(Long floorId, Long buildingId);

    /**
     * 更新仓库坐标信息
     *
     * @param id           仓库ID
     * @param positionJson 坐标JSON字符串
     * @return 更新结果
     */
    boolean updatePosition(Long id, String positionJson);

    /**
     * 更新dept_id为空的记录，设置deptId
     *
     * @param deptId 部门ID
     * @return 更新数量
     */
    int updateNullDeptId(Long deptId);
}
