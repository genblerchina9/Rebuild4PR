package com.mallmanagesystem.workflow.event;

import com.mallmanagesystem.workflow.handler.BusinessCallbackHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 工作流事件发布器
 *
 * 统一发布工作流事件，同时触发回调和Spring事件
 *
 * <p>使用方式：</p>
 * <ul>
 *   <li>业务模块实现 WorkflowBusinessCallback 接口注册回调</li>
 *   <li>或使用 @EventListener 监听工作流事件</li>
 * </ul>
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;
    private final BusinessCallbackHandler callbackHandler;

    /**
     * 发布流程启动事件
     */
    public void publishProcessStarted(Long processInstanceId, String businessType,
                                      Long businessId, String businessTitle,
                                      Map<String, Object> variables,
                                      Long processDefinitionId, String processKey,
                                      Long initiatorId, String initiatorName) {
        ProcessStartedEvent event = new ProcessStartedEvent(
                this, processInstanceId, businessType, businessId, businessTitle, variables,
                processDefinitionId, processKey, initiatorId, initiatorName
        );
        publishEvent(event);
        log.info("发布流程启动事件: processInstanceId={}, businessType={}, businessId={}",
                processInstanceId, businessType, businessId);
    }

    /**
     * 发布流程完成事件（审批通过或拒绝）
     */
    public void publishProcessCompleted(Long processInstanceId, String businessType,
                                        Long businessId, String businessTitle,
                                        Map<String, Object> variables,
                                        String result, String comment, Long duration) {
        // 使用统一的回调处理器触发回调和事件
        callbackHandler.onProcessComplete(businessType, businessId, result,
                processInstanceId, businessTitle, variables, comment, duration);
    }

    /**
     * 发布任务创建事件
     */
    public void publishTaskCreated(Long processInstanceId, String businessType,
                                   Long businessId, String businessTitle,
                                   Map<String, Object> variables,
                                   Long taskId, String taskName, String nodeId,
                                   Long assigneeId, String assigneeName) {
        // 使用统一的回调处理器触发回调和事件
        callbackHandler.onTaskCreated(businessType, businessId, processInstanceId,
                businessTitle, variables, taskId, taskName, nodeId, assigneeId, assigneeName);
    }

    /**
     * 发布流程撤回事件
     */
    public void publishProcessWithdrawn(Long processInstanceId, String businessType,
                                        Long businessId, String comment) {
        callbackHandler.onProcessWithdraw(businessType, businessId, comment);
        log.info("发布流程撤回事件: processInstanceId={}, businessType={}, businessId={}",
                processInstanceId, businessType, businessId);
    }

    /**
     * 发布流程终止事件
     */
    public void publishProcessTerminated(Long processInstanceId, String businessType,
                                         Long businessId, String comment) {
        callbackHandler.onProcessTerminate(businessType, businessId, comment);
        log.info("发布流程终止事件: processInstanceId={}, businessType={}, businessId={}",
                processInstanceId, businessType, businessId);
    }

    /**
     * 异步发布事件
     */
    @Async
    protected void publishEventAsync(WorkflowEvent event) {
        try {
            applicationEventPublisher.publishEvent(event);
        } catch (Exception e) {
            log.error("发布工作流事件失败: eventType={}, error={}",
                    event.getEventType(), e.getMessage(), e);
        }
    }

    /**
     * 同步发布事件
     */
    protected void publishEvent(WorkflowEvent event) {
        try {
            applicationEventPublisher.publishEvent(event);
        } catch (Exception e) {
            log.error("发布工作流事件失败: eventType={}, error={}",
                    event.getEventType(), e.getMessage(), e);
        }
    }
}
