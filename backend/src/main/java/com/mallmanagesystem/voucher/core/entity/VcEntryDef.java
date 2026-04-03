package com.mallmanagesystem.voucher.core.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 凭证分录定义表实体类
 *
 * @author system
 * @since 2026-04-01
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("vc_entry_def")
public class VcEntryDef implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键（雪花ID） */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 凭证ID（关联vc_voucher_def） */
    @TableField("voucher_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long voucherId;

    /** 分录序号 */
    @TableField("entry_inx")
    private Integer entryInx;

    /** 分录名称 */
    @TableField("entry_name")
    private String entryName;

    /** 方向(0:借,1:贷) */
    @TableField("debit_credit")
    private Integer debitCredit;

    /** 科目代码 */
    @TableField("subject")
    private String subject;

    /** 摘要 */
    @TableField("summary")
    private String summary;

    /** SQL语句 */
    @TableField("vc_sql")
    private String vcSql;

    /** SQL类型(S:查询,U:更新) */
    @TableField("sql_type")
    private String sqlType;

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
