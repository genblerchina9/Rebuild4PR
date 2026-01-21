package com.mallmanagesystem.workflow.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 流程启动DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class ProcessStartDTO {

    /**
     * 流程标识
     */
    @NotBlank(message = "流程标识不能为空")
    private String processKey;

    /**
     * 业务类型
     */
    @NotBlank(message = "业务类型不能为空")
    private String businessType;

    /**
     * 业务ID
     */
    @NotNull(message = "业务ID不能为空")
    private Long businessId;

    /**
     * 业务标题
     */
    @NotBlank(message = "业务标题不能为空")
    private String businessTitle;

    /**
     * 业务详情URL
     */
    private String businessUrl;

    /**
     * 流程变量
     */
    private Map<String, Object> variables;
}
