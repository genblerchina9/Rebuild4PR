package com.mallmanagesystem.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 流程通知配置实体类
 *
 * @author system
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wf_process_notification_config")
public class WfProcessNotificationConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 流程定义ID
     */
    @TableField("process_definition_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long processDefinitionId;

    /**
     * 流程标识
     */
    @TableField("process_key")
    private String processKey;

    /**
     * 是否通知申请人
     */
    @TableField("notify_creator")
    private Boolean notifyCreator;

    /**
     * 是否通知上一步审批人
     */
    @TableField("notify_prev_approver")
    private Boolean notifyPrevApprover;

    /**
     * 通知角色,逗号分隔
     */
    @TableField("notify_roles")
    private String notifyRoles;

    /**
     * 驳回时是否必须填写原因
     */
    @TableField("comment_required")
    private Boolean commentRequired;

    /**
     * 是否启用流程级通知
     */
    @TableField("enable_notification")
    private Boolean enableNotification;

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
     * 删除标志：0未删除 1已删除
     */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    @TableLogic
    private Integer deleted;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;
}
