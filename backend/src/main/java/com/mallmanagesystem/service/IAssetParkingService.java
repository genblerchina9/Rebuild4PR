package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetParking;

import java.util.List;
import java.util.Map;

/**
 * 车位Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
public interface IAssetParkingService extends IService<AssetParking> {

    /**
     * 分页查询车位列表
     */
    PageResult<AssetParking> getPage(Integer page, Integer size, String keyword, String status);

    /**
     * 获取所有车位列表
     */
    List<AssetParking> getAll();

    /**
     * 根据ID获取车位详情
     */
    AssetParking getById(Long id);

    /**
     * 创建车位
     */
    boolean create(AssetParking parking);

    /**
     * 更新车位
     */
    boolean update(AssetParking parking);

    /**
     * 删除车位
     */
    boolean delete(Long id);

    /**
     * 批量删除车位
     */
    boolean deleteBatch(List<Long> ids);

    /**
     * 更新车位状态
     */
    boolean updateStatus(Long id, String status);

    /**
     * 检查车位编码是否存在
     */
    boolean checkCodeExists(String parkingCode, Long excludeId);

    /**
     * 根据楼层ID获取车位列表
     */
    List<AssetParking> getByFloorId(Long floorId);

    /**
     * 根据建筑物ID获取车位列表
     */
    List<AssetParking> getByBuildingId(Long buildingId);

    /**
     * 获取车位统计信息
     */
    Map<String, Object> getStatistics(Long floorId, Long buildingId);

    /**
     * 更新车位坐标信息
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
