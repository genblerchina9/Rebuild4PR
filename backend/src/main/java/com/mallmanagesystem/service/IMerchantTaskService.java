package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantTask;

import java.util.List;
import java.util.Map;

/**
 * 招商任务Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantTaskService extends IService<MerchantTask> {

    /**
     * 分页查询招商任务列表
     *
     * @param page          页码
     * @param size          每页大小
     * @param keyword       关键词搜索
     * @param taskType      任务类型
     * @param taskStatus    任务状态
     * @param assignedTo    指派人
     * @return 分页结果
     */
    PageResult<MerchantTask> getTaskPage(Integer page, Integer size, String keyword, String taskType, String taskStatus, String assignedTo);

    /**
     * 获取所有招商任务列表
     *
     * @return 任务列表
     */
    List<MerchantTask> getAllTasks();

    /**
     * 根据ID获取招商任务详情
     *
     * @param id 任务ID
     * @return 任务详情
     */
    MerchantTask getTaskById(Long id);

    /**
     * 创建招商任务
     *
     * @param task 任务信息
     * @return 创建结果
     */
    boolean createTask(MerchantTask task);

    /**
     * 更新招商任务
     *
     * @param task 任务信息
     * @return 更新结果
     */
    boolean updateTask(MerchantTask task);

    /**
     * 删除招商任务
     *
     * @param id 任务ID
     * @return 删除结果
     */
    boolean deleteTask(Long id);

    /**
     * 批量删除招商任务
     *
     * @param ids 任务ID列表
     * @return 删除结果
     */
    boolean deleteTasks(List<Long> ids);

    /**
     * 更新招商任务状态
     *
     * @param id        任务ID
     * @param taskStatus 任务状态
     * @return 更新结果
     */
    boolean updateTaskStatus(Long id, String taskStatus);

    /**
     * 更新任务进度
     *
     * @param id       任务ID
     * @param progress 进度百分比
     * @return 更新结果
     */
    boolean updateTaskProgress(Long id, Integer progress);

    /**
     * 完成任务
     *
     * @param id            任务ID
     * @param actualResults 实际完成情况
     * @return 完成结果
     */
    boolean completeTask(Long id, String actualResults);

    /**
     * 根据计划ID获取任务列表
     *
     * @param planId 计划ID
     * @return 任务列表
     */
    List<MerchantTask> getTasksByPlanId(Long planId);

    /**
     * 根据任务状态获取任务列表
     *
     * @param taskStatus 任务状态
     * @return 任务列表
     */
    List<MerchantTask> getTasksByStatus(String taskStatus);

    /**
     * 根据指派人获取任务列表
     *
     * @param assignedTo 指派人
     * @return 任务列表
     */
    List<MerchantTask> getTasksByAssignedTo(String assignedTo);

    /**
     * 获取逾期任务列表
     *
     * @return 逾期任务列表
     */
    List<MerchantTask> getOverdueTasks();

    /**
     * 根据目标商户ID获取任务列表
     *
     * @param merchantId 商户ID
     * @return 任务列表
     */
    List<MerchantTask> getTasksByMerchantId(Long merchantId);

    /**
     * 根据目标资产获取任务列表
     *
     * @param assetId   资产ID
     * @param assetType 资产类型
     * @return 任务列表
     */
    List<MerchantTask> getTasksByAsset(Long assetId, String assetType);

    /**
     * 获取招商任务统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getTaskStatistics();
}
