package com.mallmanagesystem.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 待办汇总VO
 */
@Data
public class TodoSummaryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer total;
    private Integer overdue;
    private Integer expiring;
    private Integer approval;
    private Integer rejected;
    private Integer task;

    private List<TodoItemVO> list;
    private Integer page;
    private Integer size;
}
