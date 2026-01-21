package com.mallmanagesystem.workflow.dto;

import lombok.Data;

/**
 * 任务查询DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class TaskQueryDTO {

    /**
     * 页码
     */
    private Integer page = 1;

    /**
     * 每页大小
     */
    private Integer size = 20;

    /**
     * 关键词（业务标题/任务名称）
     */
    private String keyword;

    /**
     * 业务类型
     */
    private String businessType;

    /**
     * 任务状态
     */
    private String taskStatus;

    /**
     * 开始时间
     */
    private String startTime;

    /**
     * 结束时间
     */
    private String endTime;
}
