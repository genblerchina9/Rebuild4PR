package com.mallmanagesystem.workflow.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.workflow.entity.WfProcessDefinition;
import com.mallmanagesystem.workflow.entity.WfProcessNotificationConfig;
import com.mallmanagesystem.workflow.service.IProcessNotificationConfigService;
import com.mallmanagesystem.workflow.service.IWfProcessDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.HashMap;
import java.util.Map;

/**
 * 流程通知配置控制器
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/workflow/notification-config")
@RequiredArgsConstructor
@Validated
public class ProcessNotificationConfigController {

    private final IProcessNotificationConfigService processNotificationConfigService;
    private final IWfProcessDefinitionService processDefinitionService;

    /**
     * 获取流程通知配置
     */
    @GetMapping("/{processDefinitionId}")
    @PreAuthorize("hasAuthority('workflow:definition:query')")
    public Result<Map<String, Object>> getProcessNotificationConfig(
            @PathVariable @NotNull Long processDefinitionId) {
        try {
            WfProcessNotificationConfig config = processNotificationConfigService
                    .getByProcessDefinitionId(processDefinitionId);

            Map<String, Object> result = new HashMap<String, Object>();
            result.put("processDefinitionId", processDefinitionId);

            if (config != null) {
                result.put("notifyCreator", config.getNotifyCreator());
                result.put("notifyPrevApprover", config.getNotifyPrevApprover());
                result.put("notifyRoles", config.getNotifyRoles());
                result.put("commentRequired", config.getCommentRequired());
                result.put("enableNotification", config.getEnableNotification());
                result.put("remark", config.getRemark());
            } else {
                // 返回默认值
                result.put("notifyCreator", true);
                result.put("notifyPrevApprover", false);
                result.put("notifyRoles", "");
                result.put("commentRequired", true);
                result.put("enableNotification", true);
                result.put("remark", "");
            }

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取流程通知配置失败, processDefinitionId: {}", processDefinitionId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 保存流程通知配置
     */
    @PostMapping("/save")
    @PreAuthorize("hasAuthority('workflow:definition:update')")
    public Result<Void> saveProcessNotificationConfig(
            @Valid @RequestBody WfProcessNotificationConfig config) {
        try {
            // 获取流程定义信息
            if (config.getProcessDefinitionId() != null) {
                WfProcessDefinition definition = processDefinitionService.getProcessDefinitionById(config.getProcessDefinitionId());
                if (definition != null) {
                    config.setProcessKey(definition.getProcessKey());
                }
            }

            boolean result = processNotificationConfigService.saveOrUpdate(config);
            if (result) {
                return Result.success();
            } else {
                return Result.error("保存流程通知配置失败");
            }
        } catch (Exception e) {
            log.error("保存流程通知配置失败", e);
            return Result.error(e.getMessage());
        }
    }
}
