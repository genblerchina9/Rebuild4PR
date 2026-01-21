package com.mallmanagesystem.workflow.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 节点配置DTO（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class NodeConfigDTO {

    /**
     * 节点配置ID
     */
    private Long id;

    /**
     * 节点标识
     */
    @NotBlank(message = "节点标识不能为空")
    private String nodeId;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    private String nodeName;

    /**
     * 节点类型: START/END/TASK/CONDITION
     */
    private String nodeType;

    /**
     * 审批人类型: USER-指定用户 / ROLE-角色 / DEPT-部门 / INITIATOR-发起人
     */
    private String assigneeType;

    /**
     * 审批人ID列表（逗号分隔）
     */
    private String assigneeIds;

    /**
     * 审批人名称列表（逗号分隔，用于显示）
     */
    private String assigneeNames;

    /**
     * 多实例类型: SEQUENTIAL-顺序 / PARALLEL-并行 / COUNTERSIGN-会签
     */
    private String multiInstanceType;

    /**
     * 通过比例（会签时使用，如50表示50%通过即可）
     */
    private Integer passRatio;

    /**
     * 超时时间（小时）
     */
    private Integer timeoutHours;

    /**
     * 超时动作: AUTO_PASS-自动通过 / AUTO_REJECT-自动驳回 / NOTIFY-仅通知
     */
    private String timeoutAction;

    /**
     * 节点扩展属性（JSON格式）
     */
    private String nodeProperties;
}
