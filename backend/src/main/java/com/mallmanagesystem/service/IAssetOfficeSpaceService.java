package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.AssetOfficeSpace;

import java.util.List;
import java.util.Map;

/**
 * 写字间Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-04-13
 */
public interface IAssetOfficeSpaceService extends IService<AssetOfficeSpace> {

    PageResult<AssetOfficeSpace> getPage(Integer page, Integer size, String keyword, String status);

    List<AssetOfficeSpace> getAll();

    AssetOfficeSpace getById(Long id);

    boolean create(AssetOfficeSpace officeSpace);

    boolean update(AssetOfficeSpace officeSpace);

    boolean delete(Long id);

    boolean deleteBatch(List<Long> ids);

    boolean updateStatus(Long id, String status);

    boolean checkCodeExists(String officeCode, Long excludeId);

    List<AssetOfficeSpace> getByFloorId(Long floorId);

    List<AssetOfficeSpace> getByBuildingId(Long buildingId);

    Map<String, Object> getStatistics(Long floorId, Long buildingId);

    boolean updatePosition(Long id, String positionJson);

    /**
     * 更新dept_id为空的记录，设置deptId
     *
     * @param deptId 部门ID
     * @return 更新数量
     */
    int updateNullDeptId(Long deptId);
}
