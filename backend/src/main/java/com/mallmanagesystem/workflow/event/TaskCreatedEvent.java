package com.mallmanagesystem.workflow.event;

import lombok.Getter;

import java.util.Map;

/**
 * 任务创建事件
 *
 * 当流程流转到某个审批节点时触发此事件
 * 可用于发送待办通知、消息推送等
 *
 * @author system
 * @version 1.0.0
 */
@Getter
public class TaskCreatedEvent extends WorkflowEvent {

    /**
     * 任务ID
     */
    private final Long taskId;

    /**
     * 任务名称
     */
    private final String taskName;

    /**
     * 节点ID
     */
    private final String nodeId;

    /**
     * 审批人ID
     */
    private final Long assigneeId;

    /**
     * 审批人姓名
     */
    private final String assigneeName;

    public TaskCreatedEvent(Object source, Long processInstanceId, String businessType,
                            Long businessId, String businessTitle, Map<String, Object> variables,
                            Long taskId, String taskName, String nodeId,
                            Long assigneeId, String assigneeName) {
        super(source, processInstanceId, businessType, businessId, businessTitle, variables);
        this.taskId = taskId;
        this.taskName = taskName;
        this.nodeId = nodeId;
        this.assigneeId = assigneeId;
        this.assigneeName = assigneeName;
    }

    @Override
    public String getEventType() {
        return "TASK_CREATED";
    }
}
