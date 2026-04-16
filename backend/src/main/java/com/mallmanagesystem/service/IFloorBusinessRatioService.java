package com.mallmanagesystem.service;

import com.mallmanagesystem.entity.FloorBusinessRatio;

import java.util.List;

/**
 * 楼层业态配比Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-14
 */
public interface IFloorBusinessRatioService {

    /**
     * 根据楼层ID获取业态配比列表
     *
     * @param floorId 楼层ID
     * @param year    年度（可选）
     * @return 配比列表
     */
    List<FloorBusinessRatio> getByFloorId(Long floorId, Integer year);

    /**
     * 批量保存业态配比
     *
     * @param list 配比列表
     * @return 是否成功
     */
    boolean batchSave(List<FloorBusinessRatio> list);

    /**
     * 初始化楼层业态配比（从项目级复制或平均分配）
     *
     * @param floorId  楼层ID
     * @param orgId    项目ID
     * @param copyFromOrg 是否从项目级复制
     * @return 初始化后的配比列表
     */
    List<FloorBusinessRatio> initFloorRatio(Long floorId, Long orgId, boolean copyFromOrg);

    /**
     * 刷新楼层业态实际占比
     *
     * @param floorId 楼层ID
     * @return 是否成功
     */
    boolean refreshCurrentRatio(Long floorId);

    /**
     * 重置为平均分配
     *
     * @param floorId 楼层ID
     * @return 重置后的配比列表
     */
    List<FloorBusinessRatio> resetToAverage(Long floorId);

    /**
     * 计算偏差值
     *
     * @param ratio 配比对象
     * @return 偏差值
     */
    FloorBusinessRatio calculateDeviation(FloorBusinessRatio ratio);

    /**
     * 获取楼层统计信息（铺位数、总面积等）
     *
     * @param floorId 楼层ID
     * @return 统计信息
     */
    java.util.Map<String, Object> getFloorStats(Long floorId);

    /**
     * 创建楼层业态配比
     *
     * @param ratio 配比对象
     * @return 是否成功
     */
    boolean createRatio(FloorBusinessRatio ratio);

    /**
     * 删除楼层业态配比
     *
     * @param id 配比ID
     * @return 是否成功
     */
    boolean deleteRatio(Long id);
}
