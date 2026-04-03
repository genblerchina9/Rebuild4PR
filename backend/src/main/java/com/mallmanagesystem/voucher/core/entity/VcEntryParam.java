package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 分录参数表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_entry_param")
public class VcEntryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 凭证ID */
    @TableField("voucher_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long voucherId;

    /** 分录ID */
    @TableField("entry_inx")
    private Integer entryInx;

    /** 参数序号 */
    @TableField("inx")
    private Integer inx;

    /** 参数名称 */
    @TableField("param_name")
    private String paramName;

    /** 参数类别 */
    @TableField("param_type")
    private String paramType;

    /** 参数值/默认值 */
    @TableField("param_value")
    private String paramValue;

    /** 删除标记(0:未删除,1:已删除) */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 创建人 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新人 */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /** 更新时间 */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
