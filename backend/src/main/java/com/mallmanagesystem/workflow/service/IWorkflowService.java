package com.mallmanagesystem.workflow.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.*;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.entity.WfTask;

import java.util.List;
import java.util.Map;

/**
 * 工作流核心服务接口
 * 对外提供统一的工作流操作入口
 *
 * @author system
 * @version 1.0.0
 */
public interface IWorkflowService {

    /**
     * 启动流程
     *
     * @param processKey   流程标识
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @param title        业务标题
     * @param variables    流程变量
     * @return 流程实例ID
     */
    Long startProcess(String processKey, String businessType, Long businessId,
                      String title, Map<String, Object> variables);

    /**
     * 启动流程（带商户ID）
     *
     * @param processKey   流程标识
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @param title        业务标题
     * @param variables    流程变量
     * @param merchantId   商户ID（用于工作流通知解析商户收件人）
     * @return 流程实例ID
     */
    Long startProcess(String processKey, String businessType, Long businessId,
                      String title, Map<String, Object> variables, Long merchantId);

    /**
     * 完成任务
     *
     * @param taskId  任务ID
     * @param action  操作动作
     * @param comment 审批意见
     * @return 完成结果
     */
    boolean completeTask(Long taskId, String action, String comment);

    /**
     * 完成任务（带表单数据）
     *
     * @param dto 任务完成DTO
     * @return 完成结果
     */
    boolean completeTask(TaskCompleteDTO dto);

    /**
     * 获取用户的待办任务列表
     *
     * @param userId 用户ID
     * @param query  查询条件
     * @return 待办任务分页列表
     */
    PageResult<WfTask> getMyTodoTasks(Long userId, TaskQueryDTO query);

    /**
     * 获取用户的已办任务列表
     *
     * @param userId 用户ID
     * @param query  查询条件
     * @return 已办任务分页列表
     */
    PageResult<WfTask> getMyDoneTasks(Long userId, TaskQueryDTO query);

    /**
     * 获取流程实例的审批记录
     *
     * @param processInstanceId 流程实例ID
     * @return 审批记录列表
     */
    List<WfApprovalRecord> getApprovalRecords(Long processInstanceId);

    /**
     * 获取业务的审批记录
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 审批记录列表
     */
    List<WfApprovalRecord> getApprovalRecordsByBusiness(String businessType, Long businessId);

    /**
     * 获取流程进度
     *
     * @param processInstanceId 流程实例ID
     * @return 流程进度
     */
    ProcessProgressDTO getProcessProgress(Long processInstanceId);

    /**
     * 撤回流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason            撤回原因
     * @return 撤回结果
     */
    boolean withdrawProcess(Long processInstanceId, String reason);

    /**
     * 终止流程
     *
     * @param processInstanceId 流程实例ID
     * @param reason            终止原因
     * @return 终止结果
     */
    boolean terminateProcess(Long processInstanceId, String reason);

    /**
     * 转办任务
     *
     * @param taskId       任务ID
     * @param targetUserId 目标用户ID
     * @return 转办结果
     */
    boolean transferTask(Long taskId, Long targetUserId);

    /**
     * 委托任务
     *
     * @param taskId       任务ID
     * @param targetUserId 目标用户ID
     * @return 委托结果
     */
    boolean delegateTask(Long taskId, Long targetUserId);

    /**
     * 获取用户的待办任务数量
     *
     * @param userId 用户ID
     * @return 待办数量
     */
    int getTodoCount(Long userId);

    /**
     * 按业务类型统计待办任务数量
     *
     * @param userId 用户ID
     * @return 统计结果
     */
    Map<String, Object> getTodoCountByBusinessType(Long userId);

    /**
     * 检查业务是否有进行中的流程
     *
     * @param businessType 业务类型
     * @param businessId   业务ID
     * @return 是否有进行中的流程
     */
    boolean hasRunningProcess(String businessType, Long businessId);
}
