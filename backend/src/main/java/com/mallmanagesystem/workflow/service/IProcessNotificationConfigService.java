package com.mallmanagesystem.workflow.service;

import com.mallmanagesystem.workflow.entity.WfProcessNotificationConfig;

/**
 * 流程通知配置服务接口
 *
 * @author system
 * @version 1.0.0
 */
public interface IProcessNotificationConfigService {

    /**
     * 根据流程定义ID获取通知配置
     *
     * @param processDefinitionId 流程定义ID
     * @return 通知配置
     */
    WfProcessNotificationConfig getByProcessDefinitionId(Long processDefinitionId);

    /**
     * 根据流程标识获取通知配置
     *
     * @param processKey 流程标识
     * @return 通知配置
     */
    WfProcessNotificationConfig getByProcessKey(String processKey);

    /**
     * 保存或更新流程通知配置
     *
     * @param config 通知配置
     * @return 是否成功
     */
    boolean saveOrUpdate(WfProcessNotificationConfig config);

    /**
     * 删除流程通知配置
     *
     * @param processDefinitionId 流程定义ID
     * @return 是否成功
     */
    boolean deleteByProcessDefinitionId(Long processDefinitionId);
}
