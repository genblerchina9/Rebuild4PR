package com.mallmanagesystem.workflow.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.workflow.dto.ProcessDefinitionDTO;
import com.mallmanagesystem.workflow.entity.WfProcessDefinition;

import java.util.List;

/**
 * 流程定义Service接口（轻量级引擎）
 *
 * @author system
 * @version 1.0.0
 */
public interface IWfProcessDefinitionService extends IService<WfProcessDefinition> {

    /**
     * 分页查询流程定义列表
     *
     * @param page         页码
     * @param size         每页大小
     * @param keyword      关键词
     * @param businessType 业务类型
     * @return 分页结果
     */
    PageResult<WfProcessDefinition> getProcessDefinitionPage(Integer page, Integer size,
                                                              String keyword, String businessType);

    /**
     * 获取所有启用的流程定义列表
     *
     * @return 流程定义列表
     */
    List<WfProcessDefinition> getAllActiveDefinitions();

    /**
     * 根据ID获取流程定义详情
     *
     * @param id 流程定义ID
     * @return 流程定义详情
     */
    WfProcessDefinition getProcessDefinitionById(Long id);

    /**
     * 根据流程标识获取最新版本的流程定义
     *
     * @param processKey 流程标识
     * @return 流程定义
     */
    WfProcessDefinition getLatestByProcessKey(String processKey);

    /**
     * 根据业务类型获取流程定义列表
     *
     * @param businessType 业务类型
     * @return 流程定义列表
     */
    List<WfProcessDefinition> getByBusinessType(String businessType);

    /**
     * 创建流程定义
     *
     * @param dto 流程定义DTO
     * @return 创建的流程定义ID
     */
    Long createProcessDefinition(ProcessDefinitionDTO dto);

    /**
     * 更新流程定义
     *
     * @param dto 流程定义DTO
     * @return 更新结果
     */
    boolean updateProcessDefinition(ProcessDefinitionDTO dto);

    /**
     * 删除流程定义
     *
     * @param id 流程定义ID
     * @return 删除结果
     */
    boolean deleteProcessDefinition(Long id);

    /**
     * 发布流程定义（验证并启用）
     *
     * @param id 流程定义ID
     * @return 发布结果
     */
    boolean deployProcessDefinition(Long id);

    /**
     * 取消发布流程定义（设为草稿）
     *
     * @param id 流程定义ID
     * @return 取消发布结果
     */
    boolean undeployProcessDefinition(Long id);

    /**
     * 更新流程定义状态
     *
     * @param id     流程定义ID
     * @param status 状态
     * @return 更新结果
     */
    boolean updateProcessDefinitionStatus(Long id, Integer status);

    /**
     * 检查流程标识是否存在
     *
     * @param processKey 流程标识
     * @param excludeId  排除的ID
     * @return 是否存在
     */
    boolean checkProcessKeyExists(String processKey, Long excludeId);

    /**
     * 更新流程图数据
     *
     * @param id        流程定义ID
     * @param graphData 流程图JSON数据
     * @return 更新结果
     */
    boolean updateGraphData(Long id, String graphData);
}
