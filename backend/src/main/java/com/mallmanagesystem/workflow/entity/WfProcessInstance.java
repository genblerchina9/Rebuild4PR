package com.mallmanagesystem.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 流程实例实体类
 *
 * @author system
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wf_process_instance")
public class WfProcessInstance implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 流程实例ID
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
     * 流程标识
     */
    @TableField("process_key")
    private String processKey;

    /**
     * 流程名称
     */
    @TableField("process_name")
    private String processName;

    /**
     * 业务类型（CONTRACT合同 MERCHANT招商 OTHER其他）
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
     * 业务详情URL
     */
    @TableField("business_url")
    private String businessUrl;

    /**
     * 发起人ID
     */
    @TableField("initiator_id")
    private Long initiatorId;

    /**
     * 发起人姓名
     */
    @TableField("initiator_name")
    private String initiatorName;

    /**
     * 发起人部门ID
     */
    @TableField("initiator_dept_id")
    private Long initiatorDeptId;

    /**
     * 发起人部门名称
     */
    @TableField("initiator_dept_name")
    private String initiatorDeptName;

    /**
     * 当前节点ID
     */
    @TableField("current_node_id")
    private String currentNodeId;

    /**
     * 当前节点名称
     */
    @TableField("current_node_name")
    private String currentNodeName;

    /**
     * 商户ID（用于工作流通知解析商户收件人）
     */
    @TableField("merchant_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long merchantId;

    /**
     * 流程状态（RUNNING进行中 COMPLETED已完成 REJECTED已驳回 CANCELLED已取消 SUSPENDED已挂起 SUPERSEDED已废弃）
     */
    @TableField("instance_status")
    private String instanceStatus;

    /**
     * 审批结果（APPROVED通过 REJECTED驳回）
     */
    @TableField("result")
    private String result;

    /**
     * 开始时间
     */
    @TableField("start_time")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @TableField("end_time")
    private LocalDateTime endTime;

    /**
     * 耗时（毫秒）
     */
    @TableField("duration")
    private Long duration;

    /**
     * 流程变量JSON
     */
    @TableField("variables")
    private String variables;

    /**
     * 流程图快照（启动时的流程定义）
     */
    @TableField("graph_snapshot")
    private String graphSnapshot;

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
