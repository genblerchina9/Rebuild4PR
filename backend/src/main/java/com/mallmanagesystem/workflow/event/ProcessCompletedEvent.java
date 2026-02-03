package com.mallmanagesystem.workflow.event;

import lombok.Getter;

import java.util.Map;

/**
 * 流程完成事件（审批通过或拒绝）
 *
 * @author system
 * @version 1.0.0
 */
@Getter
public class ProcessCompletedEvent extends WorkflowEvent {

    /**
     * 流程结果：APPROVED-通过, REJECTED-拒绝
     */
    private final String result;

    /**
     * 最终审批意见
     */
    private final String comment;

    /**
     * 流程耗时（毫秒）
     */
    private final Long duration;

    public ProcessCompletedEvent(Object source, Long processInstanceId, String businessType,
                                 Long businessId, String businessTitle, Map<String, Object> variables,
                                 String result, String comment, Long duration) {
        super(source, processInstanceId, businessType, businessId, businessTitle, variables);
        this.result = result;
        this.comment = comment;
        this.duration = duration;
    }

    /**
     * 是否审批通过
     */
    public boolean isApproved() {
        return "APPROVED".equals(result);
    }

    /**
     * 是否审批拒绝
     */
    public boolean isRejected() {
        return "REJECTED".equals(result);
    }

    @Override
    public String getEventType() {
        return "PROCESS_COMPLETED";
    }
}
