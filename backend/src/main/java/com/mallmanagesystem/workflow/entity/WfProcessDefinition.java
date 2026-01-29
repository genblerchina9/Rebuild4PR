package com.mallmanagesystem.workflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 流程定义实体类（基于LogicFlow）
 *
 * @author system
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wf_process_definition")
public class WfProcessDefinition implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 流程定义ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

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
     * 流程版本
     */
    @TableField("process_version")
    private Integer processVersion;

    /**
     * 流程分类
     */
    @TableField("category")
    private String category;

    /**
     * 流程描述
     */
    @TableField("description")
    private String description;

    /**
     * LogicFlow流程图JSON数据
     */
    @TableField("graph_data")
    private String graphData;

    /**
     * 业务类型（CONTRACT合同 MERCHANT招商 OTHER其他）
     */
    @TableField("business_type")
    private String businessType;

    /**
     * 表单配置JSON
     */
    @TableField("form_config")
    private String formConfig;

    /**
     * 是否已发布：0否 1是
     */
    @TableField("deployed")
    private Integer deployed;

    /**
     * 发布时间
     */
    @TableField("deploy_time")
    private LocalDateTime deployTime;

    /**
     * 显示顺序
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
