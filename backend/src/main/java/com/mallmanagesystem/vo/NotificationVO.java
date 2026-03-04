package com.mallmanagesystem.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知消息VO
 */
@Data
public class NotificationVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String type;
    private String title;
    private String content;
    private String link;
    private String bizType;
    private Long bizId;
    private Integer readStatus;
    private String priority;
    private LocalDateTime createTime;
    private LocalDateTime readTime;
}
