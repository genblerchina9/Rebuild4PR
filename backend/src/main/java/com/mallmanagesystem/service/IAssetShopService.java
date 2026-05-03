package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.common.PageResult;

import java.util.List;
import java.util.Map;

/**
 * 铺位Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IAssetShopService extends IService<AssetShop> {

    /**
     * 分页查询铺位列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @param status  状态筛选
     * @return 分页结果
     */
    PageResult<AssetShop> getShopPage(Integer page, Integer size, String keyword, String status);

    /**
     * 获取所有铺位列表
     *
     * @return 铺位列表
     */
    List<AssetShop> getAllShops();

    /**
     * 获取铺位列表（可按状态筛选）
     */
    List<AssetShop> getAllShops(String status);

    /**
     * 根据ID获取铺位详情
     *
     * @param id 铺位ID
     * @return 铺位详情
     */
    AssetShop getShopById(Long id);

    /**
     * 创建铺位
     *
     * @param shop 铺位信息
     * @return 创建结果
     */
    boolean createShop(AssetShop shop);

    /**
     * 更新铺位
     *
     * @param shop 铺位信息
     * @return 更新结果
     */
    boolean updateShop(AssetShop shop);

    /**
     * 删除铺位
     *
     * @param id 铺位ID
     * @return 删除结果
     */
    boolean deleteShop(Long id);

    /**
     * 批量删除铺位
     *
     * @param ids 铺位ID列表
     * @return 删除结果
     */
    boolean deleteShops(List<Long> ids);

    /**
     * 更新铺位状态
     *
     * @param id     铺位ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateShopStatus(Long id, String status);

    /**
     * 检查铺位编码是否存在
     *
     * @param code      铺位编码
     * @param floorId   楼层ID（可选）
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkShopCodeExists(String code, Long floorId, Long excludeId);

    /**
     * 根据楼层ID获取铺位列表
     *
     * @param floorId 楼层ID
     * @return 铺位列表
     */
    List<AssetShop> getShopsByFloorId(Long floorId);

    /**
     * 根据建筑物ID获取铺位列表
     *
     * @param buildingId 建筑物ID
     * @return 铺位列表
     */
    List<AssetShop> getShopsByBuildingId(Long buildingId);

    /**
     * 根据状态获取铺位列表
     *
     * @param status 状态
     * @return 铺位列表
     */
    List<AssetShop> getShopsByStatus(String status);

    /**
     * 获取已设置招商政策的铺位列表
     *
     * @return 有政策的铺位列表
     */
    List<AssetShop> getShopsWithPolicy();

    /**
     * 获取铺位统计信息
     *
     * @param floorId    楼层ID（可选）
     * @param buildingId 建筑物ID（可选）
     * @return 统计信息
     */
    Map<String, Object> getShopStatistics(Long floorId, Long buildingId);

    /**
     * 批量更新铺位状态
     *
     * @param shopIds 铺位ID数组
     * @param status  状态
     * @return 更新数量
     */
    int batchUpdateStatus(Long[] shopIds, String status);

    /**
     * 更新铺位坐标信息（用于可视化）
     *
     * @param shopId     铺位ID
     * @param positionJson 坐标JSON字符串
     * @return 更新结果
     */
    boolean updateShopPosition(Long shopId, String positionJson);

    /**
     * 根据建筑物ID获取铺位统计信息
     *
     * @param buildingId 建筑物ID
     * @return 统计信息
     */
    Map<String, Object> getBuildingShopStatistics(Long buildingId);

    /**
     * 根据楼层ID获取铺位统计信息
     *
     * @param floorId 楼层ID
     * @return 统计信息
     */
    Map<String, Object> getFloorShopStatistics(Long floorId);

    /**
     * 根据组织ID获取铺位列表
     *
     * @param orgId 组织ID
     * @return 铺位列表
     */
    List<AssetShop> getShopsByOrgId(Long orgId);

    /**
     * 更新dept_id为空的记录，设置deptId
     *
     * @param deptId 部门ID
     * @return 更新数量
     */
    int updateNullDeptId(Long deptId);
}
