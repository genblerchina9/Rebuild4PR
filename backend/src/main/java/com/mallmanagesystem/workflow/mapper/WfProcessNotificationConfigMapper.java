package com.mallmanagesystem.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.workflow.entity.WfProcessNotificationConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 流程通知配置Mapper接口
 *
 * @author system
 * @version 1.0.0
 */
@Mapper
public interface WfProcessNotificationConfigMapper extends BaseMapper<WfProcessNotificationConfig> {

    /**
     * 根据流程定义ID获取通知配置
     *
     * @param processDefinitionId 流程定义ID
     * @return 通知配置
     */
    WfProcessNotificationConfig selectByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);

    /**
     * 根据流程标识获取最新的通知配置
     *
     * @param processKey 流程标识
     * @return 通知配置
     */
    WfProcessNotificationConfig selectByProcessKey(@Param("processKey") String processKey);

    /**
     * 根据流程定义ID删除通知配置
     *
     * @param processDefinitionId 流程定义ID
     * @return 删除数量
     */
    int deleteByProcessDefinitionId(@Param("processDefinitionId") Long processDefinitionId);
}
