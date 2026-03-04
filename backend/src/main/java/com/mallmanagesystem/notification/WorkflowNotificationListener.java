package com.mallmanagesystem.notification;

import com.mallmanagesystem.workflow.event.ProcessCompletedEvent;
import com.mallmanagesystem.workflow.event.TaskCreatedEvent;
import com.mallmanagesystem.workflow.handler.BusinessCallbackHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * 工作流通知监听器
 * <p>
 * 监听工作流事件，自动按 businessType 查找通知模板并发送通知。
 * <ul>
 *   <li>流程完成（通过/驳回）：自动拼接 "{BUSINESS_TYPE}_APPROVED" 或 "{BUSINESS_TYPE}_REJECTED" 模板Key</li>
 *   <li>任务创建：使用 "WORKFLOW_TASK_ASSIGNED" 模板通知被分配人</li>
 * </ul>
 * 新业务接入工作流审批时，只需在 {@link NotificationTemplateRegistry} 中注册
 * "{BUSINESS_TYPE}_APPROVED" 和 "{BUSINESS_TYPE}_REJECTED" 模板，通知会自动触发。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowNotificationListener {

    private final NotificationHelper notificationHelper;
    private final NotificationTemplateRegistry registry;
    private final BusinessCallbackHandler businessCallbackHandler;

    /**
     * 工作流审批完成 → 自动查找模板 → 发送通知
     */
    @Async
    @EventListener
    public void onProcessCompleted(ProcessCompletedEvent event) {
        String suffix = event.isApproved() ? "_APPROVED" : "_REJECTED";
        String templateKey = event.getBusinessType() + suffix;

        // 检查模板是否存在（避免未注册的业务类型产生警告）
        if (registry.getTemplate(templateKey) == null) {
            log.debug("工作流通知模板未注册: {}, 跳过通知", templateKey);
            return;
        }

        try {
            notificationHelper.notify(templateKey, event.getBusinessId(), event.getBusinessTitle());
            log.info("工作流通知已发送: template={}, bizId={}, result={}",
                    templateKey, event.getBusinessId(), event.getResult());
        } catch (Exception e) {
            log.error("工作流通知发送失败: template={}, bizId={}", templateKey, event.getBusinessId(), e);
        }
    }

    /**
     * 工作流任务创建 → 通知被分配人
     */
    @Async
    @EventListener
    public void onTaskCreated(TaskCreatedEvent event) {
        if (event.getAssigneeId() == null) {
            log.debug("任务无指定审批人, 跳过通知, taskId={}", event.getTaskId());
            return;
        }

        try {
            // 解析业务详情URL，使通知点击能跳转到具体业务页面
            String businessUrl = null;
            try {
                businessUrl = businessCallbackHandler.getBusinessUrl(
                        event.getBusinessType(), event.getBusinessId());
            } catch (Exception ex) {
                log.debug("解析业务URL失败, 使用默认链接: {}", ex.getMessage());
            }

            notificationHelper.notifyUsers("WORKFLOW_TASK_ASSIGNED",
                    Collections.singletonList(event.getAssigneeId()),
                    event.getBusinessId(), event.getTaskName(), businessUrl);
            log.info("工作流任务通知已发送: taskName={}, assigneeId={}, link={}",
                    event.getTaskName(), event.getAssigneeId(), businessUrl);
        } catch (Exception e) {
            log.error("工作流任务通知发送失败: taskId={}", event.getTaskId(), e);
        }
    }
}
