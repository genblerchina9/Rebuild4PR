package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.entity.MerchantPlan;

import java.util.List;
import java.util.Map;

/**
 * 招商计划Service接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-11
 */
public interface IMerchantPlanService extends IService<MerchantPlan> {

    /**
     * 分页查询招商计划列表
     *
     * @param page            页码
     * @param size            每页大小
     * @param keyword         关键词搜索
     * @param planType        计划类型
     * @param approvalStatus  审批状态
     * @return 分页结果
     */
    PageResult<MerchantPlan> getPlanPage(Integer page, Integer size, String keyword, String planType, String approvalStatus);

    /**
     * 获取所有招商计划列表
     *
     * @return 计划列表
     */
    List<MerchantPlan> getAllPlans();

    /**
     * 根据ID获取招商计划详情
     *
     * @param id 计划ID
     * @return 计划详情
     */
    MerchantPlan getPlanById(Long id);

    /**
     * 创建招商计划
     *
     * @param plan 计划信息
     * @return 创建结果
     */
    boolean createPlan(MerchantPlan plan);

    /**
     * 更新招商计划
     *
     * @param plan 计划信息
     * @return 更新结果
     */
    boolean updatePlan(MerchantPlan plan);

    /**
     * 删除招商计划
     *
     * @param id 计划ID
     * @return 删除结果
     */
    boolean deletePlan(Long id);

    /**
     * 批量删除招商计划
     *
     * @param ids 计划ID列表
     * @return 删除结果
     */
    boolean deletePlans(List<Long> ids);

    /**
     * 更新招商计划状态
     *
     * @param id     计划ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updatePlanStatus(Long id, Integer status);

    /**
     * 检查计划名称是否存在
     *
     * @param planName  计划名称
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkPlanNameExists(String planName, Long excludeId);

    /**
     * 根据审批状态获取计划列表
     *
     * @param approvalStatus 审批状态
     * @return 计划列表
     */
    List<MerchantPlan> getPlansByApprovalStatus(String approvalStatus);

    /**
     * 根据负责人获取计划列表
     *
     * @param responsiblePerson 负责人
     * @return 计划列表
     */
    List<MerchantPlan> getPlansByResponsiblePerson(String responsiblePerson);

    /**
     * 获取执行中的计划列表
     *
     * @return 执行中的计划列表
     */
    List<MerchantPlan> getActivePlans();

    /**
     * 审批招商计划
     *
     * @param id              计划ID
     * @param approvalStatus  审批状态
     * @param approvalComments 审批意见
     * @param approver        审批人
     * @return 审批结果
     */
    boolean approvePlan(Long id, String approvalStatus, String approvalComments, String approver);

    /**
     * 获取招商计划统计信息
     *
     * @return 统计信息
     */
    Map<String, Object> getPlanStatistics();
}
