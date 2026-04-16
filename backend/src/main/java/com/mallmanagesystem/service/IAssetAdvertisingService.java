package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetAdvertising;

import java.util.List;
import java.util.Map;

/**
 * 广告位Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
public interface IAssetAdvertisingService extends IService<AssetAdvertising> {

    /**
     * 分页查询广告位列表
     *
     * @param page    页码
     * @param size    每页大小
     * @param keyword 关键词搜索
     * @param status  状态筛选
     * @return 分页结果
     */
    PageResult<AssetAdvertising> getPage(Integer page, Integer size, String keyword, String status);

    /**
     * 获取所有广告位列表
     *
     * @return 广告位列表
     */
    List<AssetAdvertising> getAll();

    /**
     * 根据ID获取广告位详情
     *
     * @param id 广告位ID
     * @return 广告位详情
     */
    AssetAdvertising getById(Long id);

    /**
     * 创建广告位
     *
     * @param advertising 广告位信息
     * @return 创建结果
     */
    boolean create(AssetAdvertising advertising);

    /**
     * 更新广告位
     *
     * @param advertising 广告位信息
     * @return 更新结果
     */
    boolean update(AssetAdvertising advertising);

    /**
     * 删除广告位
     *
     * @param id 广告位ID
     * @return 删除结果
     */
    boolean delete(Long id);

    /**
     * 批量删除广告位
     *
     * @param ids 广告位ID列表
     * @return 删除结果
     */
    boolean deleteBatch(List<Long> ids);

    /**
     * 更新广告位状态
     *
     * @param id     广告位ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateStatus(Long id, String status);

    /**
     * 检查广告位编码是否存在
     *
     * @param advertisingCode 广告位编码
     * @param excludeId       排除的ID
     * @return 是否存在
     */
    boolean checkCodeExists(String advertisingCode, Long excludeId);

    /**
     * 根据楼层ID获取广告位列表
     *
     * @param floorId 楼层ID
     * @return 广告位列表
     */
    List<AssetAdvertising> getByFloorId(Long floorId);

    /**
     * 根据建筑物ID获取广告位列表
     *
     * @param buildingId 建筑物ID
     * @return 广告位列表
     */
    List<AssetAdvertising> getByBuildingId(Long buildingId);

    /**
     * 获取广告位统计信息
     *
     * @param floorId    楼层ID（可选）
     * @param buildingId 建筑物ID（可选）
     * @return 统计信息
     */
    Map<String, Object> getStatistics(Long floorId, Long buildingId);

    /**
     * 更新广告位坐标信息
     *
     * @param id           广告位ID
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
