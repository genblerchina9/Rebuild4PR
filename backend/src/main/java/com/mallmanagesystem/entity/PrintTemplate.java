package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 打印模板实体
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("print_template")
public class PrintTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 业务类型: CONTRACT/BILL/MONTHLY_FEE/RENOVATION_NOTICE/COLLECTION_NOTICE
     */
    @TableField("template_key")
    private String templateKey;

    @TableField("template_name")
    private String templateName;

    /**
     * hiprint 模板 JSON
     */
    @TableField("template_json")
    private String templateJson;

    /**
     * 纸张类型: A4/A5/CUSTOM
     */
    @TableField("paper_type")
    private String paperType;

    /**
     * 打印方向: PORTRAIT/LANDSCAPE
     */
    @TableField("orientation")
    private String orientation;

    /**
     * 是否默认模板: 0否 1是
     */
    @TableField("is_default")
    private Integer isDefault;

    @TableField("version")
    private Integer version;

    /**
     * 状态: 0停用 1启用
     */
    @TableField("status")
    private Integer status;

    @TableField("remark")
    private String remark;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
