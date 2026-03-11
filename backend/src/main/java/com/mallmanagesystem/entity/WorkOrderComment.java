package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 工单评论实体
 *
 * @author system
 * @since 2026-03-09
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("wo_work_order_comment")
public class WorkOrderComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /** 工单ID */
    @TableField("order_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    /** 评论人ID */
    @TableField("user_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    /** 评论人姓名 */
    @TableField("user_name")
    private String userName;

    /** 用户类型: MERCHANT/STAFF/ADMIN */
    @TableField("user_type")
    private String userType;

    /** 评论人头像 */
    @TableField("avatar")
    private String avatar;

    /** 评论内容 */
    @TableField("content")
    private String content;

    /** 评论图片JSON数组 */
    @TableField("images")
    private String images;

    /** 创建时间 */
    @TableField("create_time")
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField("update_time")
    private LocalDateTime updateTime;

    /** 是否删除: 0否 1是 */
    @TableField("deleted")
    private Integer deleted;
}
