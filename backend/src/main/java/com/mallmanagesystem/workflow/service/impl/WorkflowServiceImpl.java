package com.mallmanagesystem.workflow.service.impl;

import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.*;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 工作流核心服务实现类
 * 对外提供统一的工作流操作入口
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowServiceImpl implements IWorkflowService {

    private final IWfProcessInstanceService processInstanceService;
    private final IWfTaskService taskService;
    private final IWfApprovalRecordService approvalRecordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long startProcess(String processKey, String businessType, Long businessId,
                             String title, Map<String, Object> variables) {
        return startProcess(processKey, businessType, businessId, title, variables, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long startProcess(String processKey, String businessType, Long businessId,
                             String title, Map<String, Object> variables, Long merchantId) {
        try {
            ProcessStartDTO dto = new ProcessStartDTO();
            dto.setProcessKey(processKey);
            dto.setBusinessType(businessType);
            dto.setBusinessId(businessId);
            dto.setBusinessTitle(title);
            dto.setVariables(variables);
            dto.setMerchantId(merchantId);

            // 自动生成 businessUrl
            String businessUrl = generateBusinessUrl(businessType, businessId);
            dto.setBusinessUrl(businessUrl);

            return processInstanceService.startProcess(dto);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("启动流程失败: processKey={}, businessType={}, businessId={}, merchantId={}",
                    processKey, businessType, businessId, merchantId, e);
            throw BusinessException.systemError("启动流程失败: " + e.getMessage());
        }
    }

    /**
     * 根据业务类型生成业务详情URL
     */
    private String generateBusinessUrl(String businessType, Long businessId) {
        if (businessType == null || businessId == null) {
            return null;
        }
        // 联营合同类业务跳转联营合同详情
        if (businessType.startsWith("JOINT_CONTRACT")) {
            return "/contract/joint-contract?id=" + businessId;
        }
        // 租赁合同类业务统一跳转合同详情
        if (businessType.startsWith("CONTRACT")) {
            return "/contract/rent?id=" + businessId;
        }
        // 账单类业务跳转账单详情页
        if ("BILL".equals(businessType)) {
            return "/bill/detail/" + businessId;
        }
        // 退场类业务
        if ("CONTRACT_TERMINATION".equals(businessType)) {
            return "/merchant-exit?id=" + businessId;
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeTask(Long taskId, String action, String comment) {
        try {
            TaskCompleteDTO dto = new TaskCompleteDTO();
            dto.setTaskId(taskId);
            dto.setAction(action);
            dto.setComment(comment);

            return taskService.completeTask(dto);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("完成任务失败: taskId={}, action={}", taskId, action, e);
            throw BusinessException.systemError("完成任务失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeTask(TaskCompleteDTO dto) {
        return taskService.completeTask(dto);
    }

    @Override
    public PageResult<WfTask> getMyTodoTasks(Long userId, TaskQueryDTO query) {
        return taskService.getMyTodoPage(userId, query);
    }

    @Override
    public PageResult<WfTask> getMyDoneTasks(Long userId, TaskQueryDTO query) {
        return taskService.getMyDonePage(userId, query);
    }

    @Override
    public List<WfApprovalRecord> getApprovalRecords(Long processInstanceId) {
        return approvalRecordService.getByProcessInstanceId(processInstanceId);
    }

    @Override
    public List<WfApprovalRecord> getApprovalRecordsByBusiness(String businessType, Long businessId) {
        return approvalRecordService.getByBusiness(businessType, businessId);
    }

    @Override
    public ProcessProgressDTO getProcessProgress(Long processInstanceId) {
        return processInstanceService.getProcessProgress(processInstanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean withdrawProcess(Long processInstanceId, String reason) {
        return processInstanceService.withdrawProcess(processInstanceId, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean terminateProcess(Long processInstanceId, String reason) {
        return processInstanceService.terminateProcess(processInstanceId, reason);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean transferTask(Long taskId, Long targetUserId) {
        TaskTransferDTO dto = new TaskTransferDTO();
        dto.setTaskId(taskId);
        dto.setTargetUserId(targetUserId);
        return taskService.transferTask(dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delegateTask(Long taskId, Long targetUserId) {
        TaskTransferDTO dto = new TaskTransferDTO();
        dto.setTaskId(taskId);
        dto.setTargetUserId(targetUserId);
        return taskService.delegateTask(dto);
    }

    @Override
    public int getTodoCount(Long userId) {
        return taskService.countTodoByUser(userId);
    }

    @Override
    public Map<String, Object> getTodoCountByBusinessType(Long userId) {
        return taskService.countTodoByBusinessType(userId);
    }

    @Override
    public boolean hasRunningProcess(String businessType, Long businessId) {
        try {
            WfProcessInstance instance = processInstanceService.getByBusiness(businessType, businessId);
            return instance != null && "RUNNING".equals(instance.getInstanceStatus());
        } catch (Exception e) {
            log.error("检查业务是否有进行中的流程失败", e);
            return false;
        }
    }
}
