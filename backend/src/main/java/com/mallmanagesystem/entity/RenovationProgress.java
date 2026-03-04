package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 施工进度/整改记录实体
 *
 * @author system
 * @since 2026-02-27
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("renovation_progress")
public class RenovationProgress implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 关联开业筹备ID */
    @TableField("renovation_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long renovationId;

    /** 类型：PROGRESS/RECTIFICATION */
    @TableField("type")
    private String type;

    /** 施工进度阶段：PREPARATION/CONSTRUCTION/FINISHING/SELF_CHECK */
    @TableField("progress_stage")
    private String progressStage;

    /** 进度说明 / 整改问题 */
    @TableField("description")
    private String description;

    /** 整改期限（整改通知用） */
    @TableField("rectification_deadline")
    private LocalDate rectificationDeadline;

    /** 附件JSON */
    @TableField("attachments")
    private String attachments;

    /** 删除标志：0未删除 1已删除 */
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Integer deleted;

    /** 操作人 */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    /** 操作时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
