package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 待办事项VO
 */
@Data
public class TodoItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;

    /** overdue / expiring / approval / task */
    private String category;

    private String title;
    private String description;
    private Boolean isOverdue;
    private Integer overdueDays;
    private String dueDate;

    /** 前端跳转路由 */
    private String link;

    /** CONTRACT / BILLING / TASK / RENOVATION / INTENTION */
    private String bizType;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long bizId;

    private LocalDateTime createTime;
}
