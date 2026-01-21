package com.mallmanagesystem.workflow.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 任务转办/委托DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class TaskTransferDTO {

    /**
     * 任务ID
     */
    @NotNull(message = "任务ID不能为空")
    private Long taskId;

    /**
     * 目标用户ID
     */
    @NotNull(message = "目标用户ID不能为空")
    private Long targetUserId;

    /**
     * 目标用户姓名
     */
    private String targetUserName;

    /**
     * 转办/委托原因
     */
    private String reason;
}
