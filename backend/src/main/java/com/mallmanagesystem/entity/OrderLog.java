package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工单处理记录实体
 *
 * @author system
 * @since 2026-03-03
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wo_order_log")
public class OrderLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 工单ID */
    @TableField("order_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    /** 操作类型 */
    @TableField("action")
    private String action;

    /** 操作前状态 */
    @TableField("old_status")
    private String oldStatus;

    /** 操作后状态 */
    @TableField("new_status")
    private String newStatus;

    /** 操作人ID */
    @TableField("operator_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long operatorId;

    /** 操作人姓名 */
    @TableField("operator_name")
    private String operatorName;

    /** 备注/处理说明 */
    @TableField("remark")
    private String remark;

    /** 图片URL(JSON数组) */
    @TableField("images")
    private String images;

    /** 扩展数据(JSON) */
    @TableField("extra_data")
    private String extraData;

    /** 创建时间 */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
