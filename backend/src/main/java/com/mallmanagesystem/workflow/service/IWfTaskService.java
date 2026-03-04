package com.mallmanagesystem.workflow.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.TaskCompleteDTO;
import com.mallmanagesystem.workflow.dto.TaskQueryDTO;
import com.mallmanagesystem.workflow.dto.TaskTransferDTO;
import com.mallmanagesystem.workflow.entity.WfTask;

import java.util.List;
import java.util.Map;

/**
 * 任务Service接口
 *
 * @author system
 * @version 1.0.0
 */
public interface IWfTaskService extends IService<WfTask> {

    /**
     * 分页查询我的待办任务
     *
     * @param userId 用户ID
     * @param query  查询条件
     * @return 分页结果
     */
    PageResult<WfTask> getMyTodoPage(Long userId, TaskQueryDTO query);

    /**
     * 分页查询我的已办任务
     *
     * @param userId 用户ID
     * @param query  查询条件
     * @return 分页结果
     */
    PageResult<WfTask> getMyDonePage(Long userId, TaskQueryDTO query);

    /**
     * 根据ID获取任务详情
     *
     * @param taskId 任务ID
     * @return 任务详情
     */
    WfTask getTaskById(Long taskId);

    /**
     * 签收任务
     *
     * @param taskId 任务ID
     * @param userId 用户ID
     * @return 签收结果
     */
    boolean claimTask(Long taskId, Long userId);

    /**
     * 完成任务
     *
     * @param dto 任务完成DTO
     * @return 完成结果
     */
    boolean completeTask(TaskCompleteDTO dto);

    /**
     * 转办任务
     *
     * @param dto 任务转办DTO
     * @return 转办结果
     */
    boolean transferTask(TaskTransferDTO dto);

    /**
     * 委托任务
     *
     * @param dto 任务委托DTO
     * @return 委托结果
     */
    boolean delegateTask(TaskTransferDTO dto);

    /**
     * 退回任务到发起人
     *
     * @param taskId  任务ID
     * @param comment 退回原因
     * @return 退回结果
     */
    boolean returnToInitiator(Long taskId, String comment);

    /**
     * 获取流程实例的任务列表
     *
     * @param processInstanceId 流程实例ID
     * @return 任务列表
     */
    List<WfTask> getTasksByProcessInstanceId(Long processInstanceId);

    /**
     * 统计用户的待办任务数量
     *
     * @param userId 用户ID
     * @return 待办数量
     */
    int countTodoByUser(Long userId);

    /**
     * 统计各业务类型的待办任务数量
     *
     * @param userId 用户ID
     * @return 统计结果
     */
    Map<String, Object> countTodoByBusinessType(Long userId);

    /**
     * 查询指定用户在指定业务上的待办任务ID
     *
     * @param userId       用户ID
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 任务ID，无待办返回null
     */
    Long getMyTodoTaskIdByBusiness(Long userId, String businessType, Long businessId);

    /**
     * 创建任务记录
     *
     * @param task 任务实体
     * @return 创建的任务
     */
    WfTask createTask(WfTask task);

    /**
     * 取消流程实例下的所有待处理任务
     *
     * @param processInstanceId 流程实例ID
     */
    void cancelTasksByProcessInstanceId(Long processInstanceId);
}
