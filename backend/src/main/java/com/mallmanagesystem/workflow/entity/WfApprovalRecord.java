package com.mallmanagesystem.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 审批记录实体类
 *
 * @author system
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wf_approval_record")
public class WfApprovalRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 审批记录ID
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
     * 任务ID
     */
    @TableField("task_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long taskId;

    /**
     * 节点ID
     */
    @TableField("node_id")
    private String nodeId;

    /**
     * 节点名称
     */
    @TableField("node_name")
    private String nodeName;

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
     * 操作人ID
     */
    @TableField("operator_id")
    private Long operatorId;

    /**
     * 操作人姓名
     */
    @TableField("operator_name")
    private String operatorName;

    /**
     * 操作人部门ID
     */
    @TableField("operator_dept_id")
    private Long operatorDeptId;

    /**
     * 操作人部门名称
     */
    @TableField("operator_dept_name")
    private String operatorDeptName;

    /**
     * 操作动作（START发起 APPROVE通过 REJECT驳回 TRANSFER转办 DELEGATE委托 RECALL撤回 CANCEL取消 TERMINATE终止）
     */
    @TableField("action")
    private String action;

    /**
     * 操作动作名称
     */
    @TableField("action_name")
    private String actionName;

    /**
     * 审批意见
     */
    @TableField("comment")
    private String comment;

    /**
     * 附件列表JSON
     */
    @TableField("attachments")
    private String attachments;

    /**
     * 目标用户ID（转办/委托时）
     */
    @TableField("target_user_id")
    private Long targetUserId;

    /**
     * 目标用户姓名
     */
    @TableField("target_user_name")
    private String targetUserName;

    /**
     * 表单数据JSON
     */
    @TableField("form_data")
    private String formData;

    /**
     * 流程变量JSON
     */
    @TableField("variables")
    private String variables;

    /**
     * 操作时间
     */
    @TableField("operate_time")
    private LocalDateTime operateTime;

    /**
     * 处理耗时（毫秒）
     */
    @TableField("duration")
    private Long duration;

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
}
