package com.mallmanagesystem.workflow.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.TaskCompleteDTO;
import com.mallmanagesystem.workflow.dto.TaskQueryDTO;
import com.mallmanagesystem.workflow.dto.TaskTransferDTO;
import com.mallmanagesystem.workflow.entity.WfApprovalRecord;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.handler.BusinessCallbackHandler;
import com.mallmanagesystem.workflow.mapper.WfTaskMapper;
import com.mallmanagesystem.workflow.service.IWfApprovalRecordService;
import com.mallmanagesystem.workflow.service.IWfProcessInstanceService;
import com.mallmanagesystem.workflow.service.IWfTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务Service实现类（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WfTaskServiceImpl extends ServiceImpl<WfTaskMapper, WfTask>
        implements IWfTaskService {

    private final WfTaskMapper taskMapper;
    private final BusinessCallbackHandler callbackHandler;

    private IWfProcessInstanceService processInstanceService;

    private IWfApprovalRecordService approvalRecordService;

    @Autowired
    @Lazy
    public void setProcessInstanceService(IWfProcessInstanceService processInstanceService) {
        this.processInstanceService = processInstanceService;
    }

    @Autowired
    @Lazy
    public void setApprovalRecordService(IWfApprovalRecordService approvalRecordService) {
        this.approvalRecordService = approvalRecordService;
    }

    @Override
    public PageResult<WfTask> getMyTodoPage(Long userId, TaskQueryDTO query) {
        try {
            IPage<WfTask> pageInfo = taskMapper.selectTodoPage(
                    new Page<>(query.getPage(), query.getSize()),
                    userId,
                    query.getKeyword()
            );
            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), query.getPage(), query.getSize());
        } catch (Exception e) {
            log.error("分页查询我的待办任务失败", e);
            throw BusinessException.systemError("查询待办任务失败");
        }
    }

    @Override
    public PageResult<WfTask> getMyDonePage(Long userId, TaskQueryDTO query) {
        try {
            IPage<WfTask> pageInfo = taskMapper.selectDonePage(
                    new Page<>(query.getPage(), query.getSize()),
                    userId,
                    query.getKeyword()
            );
            return PageResult.of(pageInfo.getRecords(), pageInfo.getTotal(), query.getPage(), query.getSize());
        } catch (Exception e) {
            log.error("分页查询我的已办任务失败", e);
            throw BusinessException.systemError("查询已办任务失败");
        }
    }

    @Override
    public WfTask getTaskById(Long taskId) {
        try {
            if (taskId == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            WfTask task = this.getById(taskId);
            if (task == null || task.getDeleted() == 1) {
                throw BusinessException.notFound("任务不存在");
            }

            return task;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("根据ID获取任务详情失败, taskId: {}", taskId, e);
            throw BusinessException.systemError("获取任务详情失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean claimTask(Long taskId, Long userId) {
        try {
            WfTask task = getTaskById(taskId);

            if (!"PENDING".equals(task.getTaskStatus())) {
                throw BusinessException.badRequest("任务状态不正确，无法签收");
            }

            task.setTaskStatus("PENDING");
            task.setAssigneeId(userId);

            return this.updateById(task);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("签收任务失败, taskId: {}", taskId, e);
            throw BusinessException.systemError("签收任务失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeTask(TaskCompleteDTO dto) {
        try {
            if (dto == null || dto.getTaskId() == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            WfTask task = getTaskById(dto.getTaskId());

            if (!"PENDING".equals(task.getTaskStatus())) {
                throw BusinessException.badRequest("任务已处理，无法重复操作");
            }

            Long currentUserId = getCurrentUserId();
            String currentUserName = getCurrentUserName();

            // 获取流程实例
            WfProcessInstance processInstance = processInstanceService.getProcessInstanceById(task.getProcessInstanceId());

            // 更新任务状态
            task.setTaskStatus("COMPLETED");
            task.setAction(dto.getAction());
            task.setComment(dto.getComment());
            task.setAssigneeId(currentUserId);
            task.setAssigneeName(currentUserName);
            task.setCompleteTime(LocalDateTime.now());
            this.updateById(task);

            // 创建审批记录
            WfApprovalRecord record = new WfApprovalRecord();
            record.setProcessInstanceId(task.getProcessInstanceId());
            record.setTaskId(task.getId());
            record.setNodeId(task.getNodeId());
            record.setNodeName(task.getTaskName());
            record.setBusinessType(task.getBusinessType());
            record.setBusinessId(task.getBusinessId());
            record.setOperatorId(currentUserId);
            record.setOperatorName(currentUserName);
            record.setAction(dto.getAction());
            record.setActionName("APPROVE".equals(dto.getAction()) ? "通过" : "驳回");
            record.setComment(dto.getComment());
            record.setOperateTime(LocalDateTime.now());
            approvalRecordService.createRecord(record);

            // 触发任务完成回调
            if (task.getBusinessType() != null && task.getBusinessId() != null) {
                callbackHandler.onTaskComplete(task.getBusinessType(), task.getBusinessId(), task, dto.getAction());
            }

            // 处理流程推进
            handleProcessAdvancement(task, processInstance, dto);

            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("完成任务失败, taskId: {}", dto.getTaskId(), e);
            throw BusinessException.systemError("完成任务失败: " + e.getMessage());
        }
    }

    private void handleProcessAdvancement(WfTask task, WfProcessInstance processInstance, TaskCompleteDTO dto) {
        // 如果是驳回操作，流程结束
        if ("REJECT".equals(dto.getAction())) {
            if (processInstanceService instanceof WfProcessInstanceServiceImpl) {
                ((WfProcessInstanceServiceImpl) processInstanceService)
                        .completeProcessInstance(processInstance.getId(), "REJECTED", dto.getComment());
            } else {
                processInstanceService.completeProcessInstance(processInstance.getId(), "REJECTED");
            }
            return;
        }

        // 检查是否是会签任务
        if ("COUNTERSIGN".equals(task.getTaskType())) {
            // 检查同一节点的其他任务是否都已完成
            List<WfTask> nodeTasks = taskMapper.selectByProcessInstanceAndNodeId(
                    task.getProcessInstanceId(), task.getNodeId());

            boolean allCompleted = true;
            boolean hasReject = false;
            String rejectComment = null;
            for (WfTask nodeTask : nodeTasks) {
                if ("PENDING".equals(nodeTask.getTaskStatus())) {
                    allCompleted = false;
                }
                if ("REJECT".equals(nodeTask.getAction())) {
                    hasReject = true;
                    rejectComment = nodeTask.getComment();
                }
            }

            if (!allCompleted) {
                // 还有未完成的会签任务，等待
                return;
            }

            if (hasReject) {
                // 有人驳回，流程结束
                if (processInstanceService instanceof WfProcessInstanceServiceImpl) {
                    ((WfProcessInstanceServiceImpl) processInstanceService)
                            .completeProcessInstance(processInstance.getId(), "REJECTED", rejectComment);
                } else {
                    processInstanceService.completeProcessInstance(processInstance.getId(), "REJECTED");
                }
                return;
            }
        }

        // 推进流程到下一个节点
        Map<String, Object> variables = dto.getVariables() != null ? dto.getVariables() : new HashMap<>();
        variables.put("approved", "APPROVE".equals(dto.getAction()));
        variables.put("lastComment", dto.getComment());

        // 调用流程推进（传递审批意见）
        if (processInstanceService instanceof WfProcessInstanceServiceImpl) {
            ((WfProcessInstanceServiceImpl) processInstanceService)
                    .advanceProcess(processInstance.getId(), task.getNodeId(), variables, dto.getComment());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean transferTask(TaskTransferDTO dto) {
        try {
            if (dto == null || dto.getTaskId() == null) {
                throw BusinessException.badRequest("任务ID不能为空");
            }

            WfTask task = getTaskById(dto.getTaskId());

            if (!"PENDING".equals(task.getTaskStatus())) {
                throw BusinessException.badRequest("任务状态不正确，无法转办");
            }

            Long currentUserId = getCurrentUserId();
            String currentUserName = getCurrentUserName();

            // 记录原处理人
            task.setOriginalAssigneeId(task.getAssigneeId());

            // 更新任务处理人
            task.setAssigneeId(dto.getTargetUserId());
            task.setAssigneeName(dto.getTargetUserName());
            task.setTaskStatus("PENDING");
            this.updateById(task);

            // 创建转办记录
            WfApprovalRecord record = new WfApprovalRecord();
            record.setProcessInstanceId(task.getProcessInstanceId());
            record.setTaskId(task.getId());
            record.setNodeId(task.getNodeId());
            record.setNodeName(task.getTaskName());
            record.setBusinessType(task.getBusinessType());
            record.setBusinessId(task.getBusinessId());
            record.setOperatorId(currentUserId);
            record.setOperatorName(currentUserName);
            record.setAction("TRANSFER");
            record.setActionName("转办");
            record.setComment(dto.getReason());
            record.setTargetUserId(dto.getTargetUserId());
            record.setTargetUserName(dto.getTargetUserName());
            record.setOperateTime(LocalDateTime.now());
            approvalRecordService.createRecord(record);

            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("转办任务失败, taskId: {}", dto.getTaskId(), e);
            throw BusinessException.systemError("转办任务失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delegateTask(TaskTransferDTO dto) {
        // 轻量级引擎中委托和转办处理方式相同
        return transferTask(dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean returnToInitiator(Long taskId, String comment) {
        try {
            TaskCompleteDTO dto = new TaskCompleteDTO();
            dto.setTaskId(taskId);
            dto.setAction("REJECT");
            dto.setComment(comment);

            Map<String, Object> variables = new HashMap<>();
            variables.put("approved", false);
            dto.setVariables(variables);

            return completeTask(dto);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("退回任务失败, taskId: {}", taskId, e);
            throw BusinessException.systemError("退回任务失败");
        }
    }

    @Override
    public List<WfTask> getTasksByProcessInstanceId(Long processInstanceId) {
        try {
            return taskMapper.selectByProcessInstanceId(processInstanceId);
        } catch (Exception e) {
            log.error("获取流程实例的任务列表失败, processInstanceId: {}", processInstanceId, e);
            throw BusinessException.systemError("获取任务列表失败");
        }
    }

    @Override
    public int countTodoByUser(Long userId) {
        try {
            return taskMapper.countTodoByAssignee(userId);
        } catch (Exception e) {
            log.error("统计用户的待办任务数量失败, userId: {}", userId, e);
            return 0;
        }
    }

    @Override
    public Map<String, Object> countTodoByBusinessType(Long userId) {
        try {
            List<Map<String, Object>> list = taskMapper.countTodoByBusinessType(userId);
            Map<String, Object> result = new HashMap<>();
            for (Map<String, Object> item : list) {
                result.put((String) item.get("businessType"), item.get("count"));
            }
            return result;
        } catch (Exception e) {
            log.error("统计各业务类型的待办任务数量失败, userId: {}", userId, e);
            return new HashMap<>();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WfTask createTask(WfTask task) {
        try {
            if (task == null) {
                throw BusinessException.badRequest("任务信息不能为空");
            }
            this.save(task);

            // 触发任务创建事件和回调
            if (task.getBusinessType() != null && task.getBusinessId() != null) {
                callbackHandler.onTaskCreated(
                        task.getBusinessType(),
                        task.getBusinessId(),
                        task.getProcessInstanceId(),
                        null, // businessTitle - 可以从processInstance获取
                        null, // variables
                        task.getId(),
                        task.getTaskName(),
                        task.getNodeId(),
                        task.getAssigneeId(),
                        task.getAssigneeName()
                );
            }

            return task;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("创建任务记录失败", e);
            throw BusinessException.systemError("创建任务记录失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelTasksByProcessInstanceId(Long processInstanceId) {
        try {
            taskMapper.cancelByProcessInstanceId(processInstanceId);
        } catch (Exception e) {
            log.error("取消流程实例下的所有待处理任务失败, processInstanceId: {}", processInstanceId, e);
        }
    }

    private Long getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof com.mallmanagesystem.security.LoginUser) {
                    return ((com.mallmanagesystem.security.LoginUser) principal).getUserId();
                }
            }
        } catch (Exception e) {
            log.warn("获取当前用户ID失败", e);
        }
        return 1L;
    }

    private String getCurrentUserName() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() != null) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof com.mallmanagesystem.security.LoginUser) {
                    return ((com.mallmanagesystem.security.LoginUser) principal).getUsername();
                }
            }
        } catch (Exception e) {
            log.warn("获取当前用户名失败", e);
        }
        return "系统管理员";
    }
}
