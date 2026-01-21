package com.mallmanagesystem.workflow.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 任务完成DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class TaskCompleteDTO {

    /**
     * 任务ID
     */
    @NotNull(message = "任务ID不能为空")
    private Long taskId;

    /**
     * 操作动作（APPROVE通过 REJECT驳回）
     */
    @NotBlank(message = "操作动作不能为空")
    private String action;

    /**
     * 审批意见
     */
    private String comment;

    /**
     * 表单数据
     */
    private Map<String, Object> formData;

    /**
     * 流程变量
     */
    private Map<String, Object> variables;
}
