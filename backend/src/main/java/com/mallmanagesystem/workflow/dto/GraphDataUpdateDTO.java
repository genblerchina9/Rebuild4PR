package com.mallmanagesystem.workflow.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 流程图数据更新DTO
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class GraphDataUpdateDTO {

    /**
     * 流程定义ID
     */
    @NotNull(message = "流程定义ID不能为空")
    private Long id;

    /**
     * LogicFlow流程图JSON数据
     */
    private String graphData;
}
