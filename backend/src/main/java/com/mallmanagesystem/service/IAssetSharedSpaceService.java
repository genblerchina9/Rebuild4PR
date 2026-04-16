package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetSharedSpace;

import java.util.List;
import java.util.Map;

/**
 * 共享空间Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
public interface IAssetSharedSpaceService extends IService<AssetSharedSpace> {

    /**
     * 分页查询共享空间列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @param status  状态筛选
     * @return 分页结果
     */
    PageResult<AssetSharedSpace> getPage(Integer page, Integer size, String keyword, String status);

    /**
     * 获取所有共享空间列表
     *
     * @return 共享空间列表
     */
    List<AssetSharedSpace> getAll();

    /**
     * 根据ID获取共享空间详情
     *
     * @param id 共享空间ID
     * @return 共享空间详情
     */
    AssetSharedSpace getById(Long id);

    /**
     * 创建共享空间
     *
     * @param sharedSpace 共享空间信息
     * @return 创建结果
     */
    boolean create(AssetSharedSpace sharedSpace);

    /**
     * 更新共享空间
     *
     * @param sharedSpace 共享空间信息
     * @return 更新结果
     */
    boolean update(AssetSharedSpace sharedSpace);

    /**
     * 删除共享空间
     *
     * @param id 共享空间ID
     * @return 删除结果
     */
    boolean delete(Long id);

    /**
     * 批量删除共享空间
     *
     * @param ids 共享空间ID列表
     * @return 删除结果
     */
    boolean deleteBatch(List<Long> ids);

    /**
     * 更新共享空间状态
     *
     * @param id     共享空间ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateStatus(Long id, String status);

    /**
     * 检查空间编码是否存在
     *
     * @param spaceCode 空间编码
     * @param excludeId 排除的ID
     * @return 是否存在
     */
    boolean checkCodeExists(String spaceCode, Long excludeId);

    /**
     * 根据楼层ID获取共享空间列表
     *
     * @param floorId 楼层ID
     * @return 共享空间列表
     */
    List<AssetSharedSpace> getByFloorId(Long floorId);

    /**
     * 根据建筑物ID获取共享空间列表
     *
     * @param buildingId 建筑物ID
     * @return 共享空间列表
     */
    List<AssetSharedSpace> getByBuildingId(Long buildingId);

    /**
     * 获取共享空间统计信息
     *
     * @param floorId    楼层ID（可选）
     * @param buildingId 建筑物ID（可选）
     * @return 统计信息
     */
    Map<String, Object> getStatistics(Long floorId, Long buildingId);

    /**
     * 更新共享空间坐标信息
     *
     * @param id           共享空间ID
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
