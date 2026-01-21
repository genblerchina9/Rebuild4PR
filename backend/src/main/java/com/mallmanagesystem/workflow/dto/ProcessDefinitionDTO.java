package com.mallmanagesystem.workflow.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.util.List;

/**
 * 流程定义DTO（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class ProcessDefinitionDTO {

    /**
     * 流程定义ID
     */
    private Long id;

    /**
     * 流程标识
     */
    @NotBlank(message = "流程标识不能为空")
    private String processKey;

    /**
     * 流程名称
     */
    @NotBlank(message = "流程名称不能为空")
    private String processName;

    /**
     * 流程分类
     */
    private String category;

    /**
     * 流程描述
     */
    private String description;

    /**
     * LogicFlow流程图JSON数据
     */
    private String graphData;

    /**
     * 业务类型
     */
    private String businessType;

    /**
     * 表单配置JSON
     */
    private String formConfig;

    /**
     * 节点配置列表
     */
    private List<NodeConfigDTO> nodeConfigs;

    /**
     * 状态
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;
}
