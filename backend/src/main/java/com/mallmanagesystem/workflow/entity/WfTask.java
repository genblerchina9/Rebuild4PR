package com.mallmanagesystem.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 任务实体类
 *
 * @author system
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wf_task")
public class WfTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 流程实例ID
     */
    @TableField("process_instance_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long processInstanceId;

    /**
     * 流程定义ID
     */
    @TableField("process_definition_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long processDefinitionId;

    /**
     * 节点ID
     */
    @TableField("node_id")
    private String nodeId;

    /**
     * 任务名称
     */
    @TableField("task_name")
    private String taskName;

    /**
     * 任务类型（APPROVAL审批 COUNTERSIGN会签 NOTIFY知会）
     */
    @TableField("task_type")
    private String taskType;

    /**
     * 业务类型
     */
    @TableField("business_type")
    private String businessType;

    /**
     * 业务ID
     */
    @TableField("business_id")
    private Long businessId;

    /**
     * 业务标题
     */
    @TableField("business_title")
    private String businessTitle;

    /**
     * 当前处理人ID
     */
    @TableField("assignee_id")
    private Long assigneeId;

    /**
     * 当前处理人姓名
     */
    @TableField("assignee_name")
    private String assigneeName;

    /**
     * 原处理人ID（转办前）
     */
    @TableField("original_assignee_id")
    private Long originalAssigneeId;

    /**
     * 任务状态（PENDING待处理 COMPLETED已完成 CANCELLED已取消 TRANSFERRED已转办）
     */
    @TableField("task_status")
    private String taskStatus;

    /**
     * 操作动作（APPROVE通过 REJECT驳回 TRANSFER转办）
     */
    @TableField("action")
    private String action;

    /**
     * 审批意见
     */
    @TableField("comment")
    private String comment;

    /**
     * 表单数据JSON
     */
    @TableField("form_data")
    private String formData;

    /**
     * 接收时间
     */
    @TableField("receive_time")
    private LocalDateTime receiveTime;

    /**
     * 完成时间
     */
    @TableField("complete_time")
    private LocalDateTime completeTime;

    /**
     * 截止日期
     */
    @TableField("due_date")
    private LocalDateTime dueDate;

    /**
     * 优先级（0-100，越大越优先）
     */
    @TableField("priority")
    private Integer priority;

    /**
     * 显示顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 删除标志：0未删除 1已删除
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleted;

    /**
     * 创建者
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 是否允许转办（来自节点配置，非数据库字段）
     */
    @TableField(exist = false)
    private Boolean allowTransfer;

    /**
     * 是否允许加签（来自节点配置，非数据库字段）
     */
    @TableField(exist = false)
    private Boolean allowDelegate;
}
