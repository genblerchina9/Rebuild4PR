package com.mallmanagesystem.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 流程节点配置实体类
 *
 * @author system
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wf_node_config")
public class WfNodeConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 节点配置ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 流程定义ID
     */
    @TableField("process_definition_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long processDefinitionId;

    /**
     * 节点标识（LogicFlow节点ID）
     */
    @TableField("node_id")
    private String nodeId;

    /**
     * 节点名称
     */
    @TableField("node_name")
    private String nodeName;

    /**
     * 节点类型（START开始 END结束 TASK任务 CONDITION条件）
     */
    @TableField("node_type")
    private String nodeType;

    /**
     * 审批人类型（SPECIFIC_USER指定用户 ROLE角色 DEPT部门 INITIATOR发起人）
     */
    @TableField("assignee_type")
    private String assigneeType;

    /**
     * 审批人ID列表（逗号分隔）
     */
    @TableField("assignee_ids")
    private String assigneeIds;

    /**
     * 审批人名称列表（逗号分隔）
     */
    @TableField("assignee_names")
    private String assigneeNames;

    /**
     * 多实例类型（SEQUENTIAL顺序审批 PARALLEL并行审批）
     */
    @TableField("multi_instance_type")
    private String multiInstanceType;

    /**
     * 通过比例（并行审批时，通过的比例）
     */
    @TableField("pass_ratio")
    private Integer passRatio;

    /**
     * 超时时间（小时）
     */
    @TableField("timeout_hours")
    private Integer timeoutHours;

    /**
     * 超时动作（REMIND提醒 AUTO_PASS自动通过 AUTO_REJECT自动驳回）
     */
    @TableField("timeout_action")
    private String timeoutAction;

    /**
     * 节点扩展属性JSON
     */
    @TableField("node_properties")
    private String nodeProperties;

    /**
     * 节点顺序
     */
    @TableField("sort_order")
    private Integer sortOrder;

    /**
     * 状态：0停用 1正常
     */
    @TableField("status")
    private Integer status;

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
