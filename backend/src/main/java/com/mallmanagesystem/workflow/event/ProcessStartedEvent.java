package com.mallmanagesystem.workflow.event;

import lombok.Getter;

import java.util.Map;

/**
 * 流程启动事件
 *
 * @author system
 * @version 1.0.0
 */
@Getter
public class ProcessStartedEvent extends WorkflowEvent {

    /**
     * 流程定义ID
     */
    private final Long processDefinitionId;

    /**
     * 流程标识
     */
    private final String processKey;

    /**
     * 发起人ID
     */
    private final Long initiatorId;

    /**
     * 发起人姓名
     */
    private final String initiatorName;

    public ProcessStartedEvent(Object source, Long processInstanceId, String businessType,
                               Long businessId, String businessTitle, Map<String, Object> variables,
                               Long processDefinitionId, String processKey,
                               Long initiatorId, String initiatorName) {
        super(source, processInstanceId, businessType, businessId, businessTitle, variables);
        this.processDefinitionId = processDefinitionId;
        this.processKey = processKey;
        this.initiatorId = initiatorId;
        this.initiatorName = initiatorName;
    }

    @Override
    public String getEventType() {
        return "PROCESS_STARTED";
    }
}
