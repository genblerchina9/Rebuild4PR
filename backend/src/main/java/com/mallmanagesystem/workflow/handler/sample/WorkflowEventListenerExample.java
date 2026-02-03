package com.mallmanagesystem.workflow.handler.sample;

import com.mallmanagesystem.workflow.event.ProcessCompletedEvent;
import com.mallmanagesystem.workflow.event.ProcessStartedEvent;
import com.mallmanagesystem.workflow.event.TaskCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 工作流事件监听器示例
 *
 * <p>除了实现 WorkflowBusinessCallback 接口外，业务模块还可以通过监听
 * Spring 事件来响应工作流状态变化。这种方式适合：</p>
 * <ul>
 *   <li>需要异步处理的场景</li>
 *   <li>跨业务模块的通用处理（如统一的通知服务）</li>
 *   <li>需要监听多种业务类型的场景</li>
 *   <li>需要解耦的场景</li>
 * </ul>
 *
 * <h3>事件类型：</h3>
 * <ul>
 *   <li>ProcessStartedEvent - 流程启动事件</li>
 *   <li>ProcessCompletedEvent - 流程完成事件（通过或拒绝）</li>
 *   <li>TaskCreatedEvent - 任务创建事件</li>
 * </ul>
 *
 * <h3>使用方式：</h3>
 * <pre>
 * {@code
 * @EventListener
 * public void onProcessCompleted(ProcessCompletedEvent event) {
 *     if ("CONTRACT".equals(event.getBusinessType())) {
 *         // 处理合同审批完成事件
 *     }
 * }
 * }
 * </pre>
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Component
public class WorkflowEventListenerExample {

    /**
     * 监听流程启动事件
     * 所有业务类型的流程启动都会触发此方法
     */
    @EventListener
    public void onProcessStarted(ProcessStartedEvent event) {
        log.info("【事件监听】流程启动: businessType={}, businessId={}, processInstanceId={}, initiator={}",
                event.getBusinessType(),
                event.getBusinessId(),
                event.getProcessInstanceId(),
                event.getInitiatorName());

        // 示例：记录流程启动日志
        // auditLogService.logProcessStart(event);

        // 示例：发送流程启动通知
        // notificationService.notifyProcessStarted(event);
    }

    /**
     * 监听流程完成事件
     * 可以根据 businessType 过滤特定业务
     */
    @EventListener
    public void onProcessCompleted(ProcessCompletedEvent event) {
        log.info("【事件监听】流程完成: businessType={}, businessId={}, result={}, duration={}ms",
                event.getBusinessType(),
                event.getBusinessId(),
                event.getResult(),
                event.getDuration());

        // 示例：根据业务类型分别处理
        switch (event.getBusinessType()) {
            case "CONTRACT":
                handleContractCompleted(event);
                break;
            case "TENANT":
                handleTenantCompleted(event);
                break;
            case "ASSET":
                handleAssetCompleted(event);
                break;
            default:
                log.debug("未处理的业务类型: {}", event.getBusinessType());
        }

        // 示例：统一的流程统计
        // workflowStatisticsService.recordCompletion(event);
    }

    /**
     * 异步监听任务创建事件
     * 使用 @Async 注解实现异步处理，不阻塞主流程
     */
    @Async
    @EventListener
    public void onTaskCreated(TaskCreatedEvent event) {
        log.info("【事件监听-异步】任务创建: businessType={}, businessId={}, taskName={}, assignee={}",
                event.getBusinessType(),
                event.getBusinessId(),
                event.getTaskName(),
                event.getAssigneeName());

        // 示例：异步发送待办提醒（短信、邮件、推送等）
        // notificationService.sendTodoReminder(event.getAssigneeId(), event.getTaskName());

        // 示例：异步更新待办统计
        // todoStatisticsService.incrementTodoCount(event.getAssigneeId());
    }

    /**
     * 条件监听示例
     * 使用 SpEL 表达式过滤特定条件的事件
     */
    @EventListener(condition = "#event.approved")
    public void onProcessApproved(ProcessCompletedEvent event) {
        log.info("【事件监听-条件】审批通过: businessType={}, businessId={}",
                event.getBusinessType(),
                event.getBusinessId());

        // 只处理审批通过的事件
        // notificationService.sendApprovalSuccessNotification(event);
    }

    @EventListener(condition = "#event.rejected")
    public void onProcessRejected(ProcessCompletedEvent event) {
        log.info("【事件监听-条件】审批拒绝: businessType={}, businessId={}",
                event.getBusinessType(),
                event.getBusinessId());

        // 只处理审批拒绝的事件
        // notificationService.sendApprovalRejectedNotification(event);
    }

    // =============== 私有方法：分业务处理 ===============

    private void handleContractCompleted(ProcessCompletedEvent event) {
        // 合同审批完成的特殊处理
        log.debug("处理合同审批完成事件");
    }

    private void handleTenantCompleted(ProcessCompletedEvent event) {
        // 租户审批完成的特殊处理
        log.debug("处理租户审批完成事件");
    }

    private void handleAssetCompleted(ProcessCompletedEvent event) {
        // 资产审批完成的特殊处理
        log.debug("处理资产审批完成事件");
    }
}
