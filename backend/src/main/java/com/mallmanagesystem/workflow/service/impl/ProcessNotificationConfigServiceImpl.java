package com.mallmanagesystem.workflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.workflow.entity.WfProcessNotificationConfig;
import com.mallmanagesystem.workflow.mapper.WfProcessNotificationConfigMapper;
import com.mallmanagesystem.workflow.service.IProcessNotificationConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 流程通知配置服务实现类
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProcessNotificationConfigServiceImpl implements IProcessNotificationConfigService {

    private final WfProcessNotificationConfigMapper notificationConfigMapper;

    @Override
    public WfProcessNotificationConfig getByProcessDefinitionId(Long processDefinitionId) {
        return notificationConfigMapper.selectByProcessDefinitionId(processDefinitionId);
    }

    @Override
    public WfProcessNotificationConfig getByProcessKey(String processKey) {
        return notificationConfigMapper.selectByProcessKey(processKey);
    }

    @Override
    public boolean saveOrUpdate(WfProcessNotificationConfig config) {
        if (config == null || config.getProcessDefinitionId() == null) {
            return false;
        }

        // 查询是否已存在
        WfProcessNotificationConfig existing = notificationConfigMapper
                .selectByProcessDefinitionId(config.getProcessDefinitionId());

        if (existing != null) {
            // 更新
            config.setId(existing.getId());
            return notificationConfigMapper.updateById(config) >= 0;
        } else {
            // 新增
            return notificationConfigMapper.insert(config) >= 0;
        }
    }

    @Override
    public boolean deleteByProcessDefinitionId(Long processDefinitionId) {
        return notificationConfigMapper.deleteByProcessDefinitionId(processDefinitionId) >= 0;
    }
}
