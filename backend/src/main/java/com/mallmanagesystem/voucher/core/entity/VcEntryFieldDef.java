package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 分录字段定义表实体类
 * <p>
 * 原表为复合主键(voucher_id, entry_inx, field_id)，现改为雪花ID单一主键
 * </p>
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_entry_field_def")
public class VcEntryFieldDef implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 凭证ID */
    @TableField("voucher_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long voucherId;

    /** 分录序号(0代表ufinterface和凭证头的字段) */
    @TableField("entry_inx")
    private Integer entryInx;

    /** 字段ID（关联vc_field_def） */
    @TableField("field_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long fieldId;

    /** 取值字段/表达式 */
    @TableField("value_field")
    private String valueField;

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
