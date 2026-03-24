package com.mallmanagesystem.workflow.handler;

import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.event.*;
import com.mallmanagesystem.workflow.service.IWfBusinessTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 业务回调处理器
 *
 * 统一管理和分发业务回调，同时发布Spring事件
 * 业务模块可以选择：
 * 1. 实现 WorkflowBusinessCallback 接口注册回调
 * 2. 使用 @EventListener 监听工作流事件
 *
 * @author system
 * @version 2.0.0
 */
@Slf4j
@Component
public class BusinessCallbackHandler {

    @Autowired(required = false)
    private List<WorkflowBusinessCallback> callbacks;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired(required = false)
    private IWfBusinessTypeService wfBusinessTypeService;

    private final Map<String, WorkflowBusinessCallback> callbackMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        if (callbacks != null && !callbacks.isEmpty()) {
            // 按优先级排序后注册
            callbacks.stream()
                    .sorted(Comparator.comparingInt(WorkflowBusinessCallback::getOrder))
                    .forEach(callback -> {
                        String businessType = callback.getBusinessType();
                        if (businessType != null && !businessType.isEmpty()) {
                            callbackMap.put(businessType, callback);
                            log.info("注册工作流回调处理器: businessType={}, class={}",
                                    businessType, callback.getClass().getSimpleName());
                        }
                    });
            log.info("业务回调处理器初始化完成，共注册 {} 个回调", callbackMap.size());
        } else {
            log.info("业务回调处理器初始化完成，未发现回调处理器");
        }
    }

    /**
     * 手动注册回调处理器
     *
     * @param callback 回调处理器
     */
    public void registerCallback(WorkflowBusinessCallback callback) {
        if (callback != null && callback.getBusinessType() != null) {
            callbackMap.put(callback.getBusinessType(), callback);
            log.info("手动注册工作流回调处理器: businessType={}", callback.getBusinessType());
        }
    }

    /**
     * 获取业务回调
     * <p>
     * 支持父类型回退：当 businessType 为 "CONTRACT_RENEWAL" 且未找到精确匹配时，
     * 自动回退到父类型 "CONTRACT" 查找回调。
     * </p>
     *
     * @param businessType 业务类型
     * @return 业务回调实现
     */
    public WorkflowBusinessCallback getCallback(String businessType) {
        WorkflowBusinessCallback callback = callbackMap.get(businessType);
        // 父类型回退：通过业务类型字典表查找父级编码
        if (callback == null && businessType != null && wfBusinessTypeService != null) {
            String parentType = wfBusinessTypeService.getParentCode(businessType);
            if (parentType != null) {
                callback = callbackMap.get(parentType);
                if (callback != null) {
                    log.debug("业务回调父类型回退: {} → {}", businessType, parentType);
                }
            }
        }
        return callback;
    }

    /**
     * 检查是否存在回调处理器
     *
     * @param businessType 业务类型
     * @return 是否存在
     */
    public boolean hasCallback(String businessType) {
        return callbackMap.containsKey(businessType);
    }

    // ==================== 流程事件触发方法 ====================

    /**
     * 触发流程启动回调和事件
     */
    public void onProcessStart(String businessType, Long businessId, Long processInstanceId) {
        onProcessStartFull(businessType, businessId, processInstanceId, null, null, null, null, null, null);
    }

    /**
     * 触发流程启动回调和事件（完整参数）
     */
    public void onProcessStart(String businessType, Long businessId, Long processInstanceId,
                                String businessTitle, Map<String, Object> variables,
                                Long processDefinitionId, String processKey,
                                Long initiatorId, String initiatorName) {
        onProcessStartFull(businessType, businessId, processInstanceId, businessTitle, variables,
                processDefinitionId, processKey, initiatorId, initiatorName);
    }

    /**
     * 触发流程启动回调和事件（内部方法）
     */
    private void onProcessStartFull(String businessType, Long businessId, Long processInstanceId,
                                String businessTitle, Map<String, Object> variables,
                                Long processDefinitionId, String processKey,
                                Long initiatorId, String initiatorName) {
        // 发布Spring事件
        try {
            ProcessStartedEvent event = new ProcessStartedEvent(
                    this, processInstanceId, businessType, businessId, businessTitle, variables,
                    processDefinitionId, processKey, initiatorId, initiatorName
            );
            eventPublisher.publishEvent(event);
            log.debug("发布流程启动事件: processInstanceId={}, businessType={}", processInstanceId, businessType);
        } catch (Exception e) {
            log.error("发布流程启动事件失败: {}", e.getMessage(), e);
        }

        // 触发回调
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessStart(businessId, processInstanceId);
            } catch (Exception e) {
                log.error("流程启动回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 触发流程完成回调和事件
     */
    public void onProcessComplete(String businessType, Long businessId, String result) {
        onProcessCompleteFull(businessType, businessId, result, null, null, null, null, null);
    }

    /**
     * 触发流程完成回调和事件（完整参数）
     */
    public void onProcessComplete(String businessType, Long businessId, String result,
                                   Long processInstanceId, String businessTitle,
                                   Map<String, Object> variables, String comment, Long duration) {
        onProcessCompleteFull(businessType, businessId, result, processInstanceId, businessTitle,
                variables, comment, duration);
    }

    /**
     * 触发流程完成回调和事件（内部方法）
     */
    private void onProcessCompleteFull(String businessType, Long businessId, String result,
                                   Long processInstanceId, String businessTitle,
                                   Map<String, Object> variables, String comment, Long duration) {
        // 发布Spring事件
        try {
            ProcessCompletedEvent event = new ProcessCompletedEvent(
                    this, processInstanceId, businessType, businessId, businessTitle, variables,
                    result, comment, duration
            );
            eventPublisher.publishEvent(event);
            log.info("发布流程完成事件: processInstanceId={}, businessType={}, result={}",
                    processInstanceId, businessType, result);
        } catch (Exception e) {
            log.error("发布流程完成事件失败: {}", e.getMessage(), e);
        }

        // 触发回调
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                // 先触发通用完成回调
                callback.onProcessComplete(businessId, result);

                // 再根据结果触发具体回调
                if ("APPROVED".equals(result)) {
                    callback.onApproved(businessId, comment, variables);
                    log.info("审批通过回调执行成功: businessType={}, businessId={}", businessType, businessId);
                } else if ("REJECTED".equals(result)) {
                    callback.onRejected(businessId, comment, variables);
                    log.info("审批拒绝回调执行成功: businessType={}, businessId={}", businessType, businessId);
                }
            } catch (Exception e) {
                log.error("流程完成回调执行失败: businessType={}, businessId={}, result={}",
                        businessType, businessId, result, e);
            }
        } else {
            log.debug("未找到业务回调处理器: businessType={}", businessType);
        }
    }

    /**
     * 触发任务创建回调和事件
     */
    public void onTaskCreated(String businessType, Long businessId, Long processInstanceId,
                               String businessTitle, Map<String, Object> variables,
                               Long taskId, String taskName, String nodeId,
                               Long assigneeId, String assigneeName) {
        // 发布Spring事件
        try {
            TaskCreatedEvent event = new TaskCreatedEvent(
                    this, processInstanceId, businessType, businessId, businessTitle, variables,
                    taskId, taskName, nodeId, assigneeId, assigneeName
            );
            eventPublisher.publishEvent(event);
            System.out.println("========== BusinessCallbackHandler 发布任务创建事件: taskId=" + taskId + ", taskName=" + taskName + ", assigneeId=" + assigneeId);
            log.info("发布任务创建事件: taskId={}, taskName={}, assigneeId={}", taskId, taskName, assigneeId);
        } catch (Exception e) {
            log.error("发布任务创建事件失败: {}", e.getMessage(), e);
        }

        // 触发回调
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onTaskCreated(businessId, taskName, assigneeId, assigneeName);
            } catch (Exception e) {
                log.error("任务创建回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 触发任务完成回调
     */
    public void onTaskComplete(String businessType, Long businessId, WfTask task, String action) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onTaskComplete(businessId, task, action);
            } catch (Exception e) {
                log.error("任务完成回调执行失败: businessType={}, businessId={}, taskId={}",
                        businessType, businessId, task.getId(), e);
            }
        }
    }

    /**
     * 触发流程撤回回调
     */
    public void onProcessWithdraw(String businessType, Long businessId) {
        onProcessWithdraw(businessType, businessId, null);
    }

    /**
     * 触发流程撤回回调（带原因）
     */
    public void onProcessWithdraw(String businessType, Long businessId, String comment) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessWithdraw(businessId, comment);
                log.info("流程撤回回调执行成功: businessType={}, businessId={}", businessType, businessId);
            } catch (Exception e) {
                log.error("流程撤回回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    /**
     * 触发流程终止回调
     */
    public void onProcessTerminate(String businessType, Long businessId) {
        onProcessTerminate(businessType, businessId, null);
    }

    /**
     * 触发流程终止回调（带原因）
     */
    public void onProcessTerminate(String businessType, Long businessId, String comment) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                callback.onProcessTerminate(businessId, comment);
                log.info("流程终止回调执行成功: businessType={}, businessId={}", businessType, businessId);
            } catch (Exception e) {
                log.error("流程终止回调执行失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
    }

    // ==================== 业务辅助方法 ====================

    /**
     * 解析节点审批人
     */
    public List<Long> resolveAssignees(String businessType, Long businessId, String nodeId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                return callback.resolveAssignees(businessId, nodeId);
            } catch (Exception e) {
                log.error("解析审批人失败: businessType={}, businessId={}, nodeId={}",
                        businessType, businessId, nodeId, e);
            }
        }
        return null;
    }

    /**
     * 获取业务标题
     */
    public String getBusinessTitle(String businessType, Long businessId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                return callback.getBusinessTitle(businessId);
            } catch (Exception e) {
                log.error("获取业务标题失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
        return null;
    }

    /**
     * 获取业务详情URL
     */
    public String getBusinessUrl(String businessType, Long businessId) {
        WorkflowBusinessCallback callback = getCallback(businessType);
        if (callback != null) {
            try {
                return callback.getBusinessUrl(businessId);
            } catch (Exception e) {
                log.error("获取业务URL失败: businessType={}, businessId={}", businessType, businessId, e);
            }
        }
        return null;
    }
}
