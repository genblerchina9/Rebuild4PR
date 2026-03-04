package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统通知实体
 */
@Data
@TableName("sys_notification")
public class SysNotification implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    /** 通知类型: BUSINESS/APPROVAL/SYSTEM */
    @TableField("type")
    private String type;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    /** 跳转链接(前端路由) */
    @TableField("link")
    private String link;

    /** 关联业务类型: CONTRACT/BILLING/TASK/RENOVATION */
    @TableField("biz_type")
    private String bizType;

    @TableField("biz_id")
    private Long bizId;

    /** 0=未读 1=已读 */
    @TableField("read_status")
    private Integer readStatus;

    /** HIGH/NORMAL/LOW */
    @TableField("priority")
    private String priority;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("read_time")
    private LocalDateTime readTime;
}
