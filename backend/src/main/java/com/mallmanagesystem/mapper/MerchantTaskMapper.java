package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.MerchantTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 招商任务Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
@Mapper
public interface MerchantTaskMapper extends BaseMapper<MerchantTask> {

    /**
     * 根据计划ID获取任务列表
     *
     * @param planId 计划ID
     * @return 任务列表
     */
    List<MerchantTask> selectTasksByPlanId(@Param("planId") Long planId);

    /**
     * 根据任务状态获取任务列表
     *
     * @param taskStatus 任务状态
     * @return 任务列表
     */
    List<MerchantTask> selectTasksByStatus(@Param("taskStatus") String taskStatus);

    /**
     * 根据指派人获取任务列表
     *
     * @param assignedTo 指派人
     * @return 任务列表
     */
    List<MerchantTask> selectTasksByAssignedTo(@Param("assignedTo") String assignedTo);

    /**
     * 获取逾期任务列表
     *
     * @return 逾期任务列表
     */
    List<MerchantTask> selectOverdueTasks();

    /**
     * 根据目标商户ID获取任务列表
     *
     * @param merchantId 商户ID
     * @return 任务列表
     */
    List<MerchantTask> selectTasksByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 根据目标资产获取任务列表
     *
     * @param assetId 资产ID
     * @param assetType 资产类型
     * @return 任务列表
     */
    List<MerchantTask> selectTasksByAsset(@Param("assetId") Long assetId, @Param("assetType") String assetType);
}
