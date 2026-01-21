package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.workflow.entity.WfNodeConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 流程节点配置Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfNodeConfigMapper extends BaseMapper<WfNodeConfig> {

    /**
     * 根据流程定义ID获取节点配置列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 节点配置列表
     */
    List<WfNodeConfig> selectByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 根据流程定义ID和节点ID获取节点配置
     *
     * @param processDefinitionId 流程定义ID
     * @param nodeId              节点ID
     * @return 节点配置
     */
    WfNodeConfig selectByDefinitionAndNodeId(@Param("processDefinitionId") Long processDefinitionId,
                                              @Param("nodeId") String nodeId);

    /**
     * 删除流程定义下的所有节点配置
     *
     * @param processDefinitionId 流程定义ID
     * @return 删除数量
     */
    int deleteByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);
}
