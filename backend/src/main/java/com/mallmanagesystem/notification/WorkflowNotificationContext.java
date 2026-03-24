package com.mallmanagesystem.notification;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.Map;

/**
 * 工作流通知上下文
 * <p>
 * 在工作流节点触发通知时，承载所有与工作流相关的上下文信息，
 * 用于解析收件人、替换占位符等。
 * </p>
 */
@Getter
@Builder
public class WorkflowNotificationContext {

    /**
     * 流程实例ID
     */
    private Long processInstanceId;

    /**
     * 业务类型（BILL / CONTRACT / EXIT 等）
     */
    private String businessType;

    /**
     * 业务ID
     */
    private Long businessId;

    /**
     * 业务编号（如账单号、合同号）
     */
    private String businessNo;

    /**
     * 当前任务ID
     */
    private Long taskId;

    /**
     * 当前任务名称
     */
    private String taskName;

    /**
     * 当前节点ID
     */
    private String nodeId;

    /**
     * 当前任务审批人ID
     */
    private Long assigneeId;

    /**
     * 当前任务审批人姓名
     */
    private String assigneeName;

    /**
     * 流程发起人ID
     */
    private Long initiatorId;

    /**
     * 流程发起人姓名
     */
    private String initiatorName;

    /**
     * 流程变量（可用于占位符替换）
     */
    private Map<String, Object> variables;

    /**
     * 上一节点审批人ID列表
     */
    private List<Long> prevAssigneeIds;

    /**
     * 下一节点审批人ID列表
     */
    private List<Long> nextAssigneeIds;

    /**
     * 商户ID（部分业务如 BILL / CONTRACT 关联）
     */
    private Long merchantId;

    /**
     * 商户名称（用于占位符替换）
     */
    private String merchantName;

    /**
     * 收件人扩展参数（从节点配置传入，如 roleKeys、userIds）
     */
    private Map<String, Object> recipientParams;
}
