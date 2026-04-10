package com.mallmanagesystem.notification;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.workflow.entity.WfNodeConfig;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.event.TaskCreatedEvent;
import com.mallmanagesystem.workflow.handler.BusinessCallbackHandler;
import com.mallmanagesystem.workflow.mapper.WfNodeConfigMapper;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.*;

/**
 * 工作流节点级通知处理器
 * <p>
 * 监听工作流事件，读取节点配置中的通知配置，通过 NotificationHelper 发送通知。
 * </p>
 * <p>
 * 新版节点配置 node_properties JSON 格式：
 * <pre>
 * {
 *   "notificationEnabled": true,
 *   "notifyAssignee": true,
 *   "notifyOthers": [
 *     { "type": "INITIATOR", "templateKey": "BILL_APPROVED" },
 *     { "type": "ROLES", "templateKey": "BILL_APPROVED", "params": { "roleKeys": ["finance_manager"] } }
 *   ],
 *   "notificationChannels": ["IN_APP"]
 * }
 * </pre>
 * <p>
 * 旧版格式（兼容）：
 * <pre>
 * {
 *   "notificationTemplateKey": "BILL_APPROVED",
 *   "notificationRecipients": ["ASSIGNEE", "INITIATOR"],
 *   "notificationChannels": ["IN_APP"]
 * }
 * </pre>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowNodeNotificationHandler {

    private final WfNodeConfigMapper nodeConfigMapper;
    private final WfProcessInstanceMapper processInstanceMapper;
    private final NotificationHelper notificationHelper;
    private final BusinessCallbackHandler businessCallbackHandler;
    private final ObjectMapper objectMapper;
    private final SysUserMapper userMapper;
    private final RoleUserCache roleUserCache;

    // ==================== 事件监听 ====================

    /**
     * 任务创建 → 按节点配置发送通知
     * <p>
     * 使用 @TransactionalEventListener(phase = AFTER_COMMIT) 确保在事务提交后才处理事件，
     * 避免异步线程在事务提交前查询数据库导致数据不可见。
     * </p>
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskCreated(TaskCreatedEvent event) {
        log.debug("收到任务创建事件: taskId={}, nodeId={}, assigneeId={}, bizType={}, bizId={}",
                event.getTaskId(), event.getNodeId(), event.getAssigneeId(),
                event.getBusinessType(), event.getBusinessId());
        try {
            handleTaskNotification(event);
        } catch (Exception e) {
            log.error("处理任务创建通知失败: taskId={}, nodeId={}", event.getTaskId(), event.getNodeId(), e);
        }
    }

    // ==================== 通知处理 ====================

    private void handleTaskNotification(TaskCreatedEvent event) {
        NodeNotificationConfig config = loadNodeNotificationConfig(
                event.getProcessInstanceId(), event.getNodeId());
        if (config == null) {
            log.debug("节点无通知配置，跳过: processInstanceId={}, nodeId={}",
                    event.getProcessInstanceId(), event.getNodeId());
            return;
        }
        log.debug("节点通知配置已加载: nodeId={}, newFormat={}, notificationEnabled={}, notifyAssignee={}, templateKey={}",
                event.getNodeId(), config.isNewFormat(), config.isNotificationEnabled(),
                config.isNotifyAssignee(), config.getTemplateKey());

        // 构建工作流上下文
        WorkflowNotificationContext context = buildContext(event, null);

        // 解析 businessUrl
        String businessUrl = null;
        try {
            businessUrl = businessCallbackHandler.getBusinessUrl(event.getBusinessType(), event.getBusinessId());
        } catch (Exception ex) {
            log.debug("解析业务URL失败: {}", ex.getMessage());
        }

        Map<String, String> extraParams = buildExtraParams(event, businessUrl);

        // 如果是新格式配置
        if (config.isNewFormat()) {
            handleNewFormatNotification(event, config, context, extraParams);
        } else {
            // 旧格式：按 recipients 类型就地解析后直接调用 Helper
            if (config.getTemplateKey() == null || config.getTemplateKey().isEmpty()) {
                log.debug("节点无通知模板, processInstanceId={}, nodeId={}",
                        event.getProcessInstanceId(), event.getNodeId());
                return;
            }

            List<Long> userIds = resolveOldFormatRecipients(
                    config.getRecipients(), config.getRecipientParams(), event, context);
            if (userIds.isEmpty()) {
                log.debug("旧格式节点通知无收件人，跳过: template={}, taskId={}, nodeId={}",
                        config.getTemplateKey(), event.getTaskId(), event.getNodeId());
                return;
            }

            notificationHelper.notifyByContext(
                    config.getTemplateKey(),
                    userIds,
                    context,
                    config.getChannels(),
                    extraParams
            );

            log.debug("工作流节点任务通知已发送: template={}, taskId={}, nodeId={}, recipients={}",
                    config.getTemplateKey(), event.getTaskId(), event.getNodeId(), config.getRecipients());
        }
    }

    /**
     * 解析旧格式配置的收件人类型列表
     * <p>
     * 支持 ASSIGNEE / INITIATOR / ROLES / USERS / MERCHANT 等类型，
     * 逻辑与原 RecipientResolver 对齐，但就地解析避免额外间接层。
     * </p>
     */
    private List<Long> resolveOldFormatRecipients(List<String> recipientTypes,
                                                   Map<String, Object> recipientParams,
                                                   com.mallmanagesystem.workflow.event.TaskCreatedEvent event,
                                                   WorkflowNotificationContext context) {
        if (recipientTypes == null || recipientTypes.isEmpty()) {
            return new ArrayList<Long>();
        }
        Set<Long> userIdSet = new HashSet<Long>();
        for (String typeRaw : recipientTypes) {
            if (typeRaw == null) continue;
            String type = typeRaw.trim().toUpperCase();
            try {
                if ("ASSIGNEE".equals(type)) {
                    if (event.getAssigneeId() != null) {
                        userIdSet.add(event.getAssigneeId());
                    }
                } else if ("INITIATOR".equals(type)) {
                    if (context != null && context.getInitiatorId() != null) {
                        userIdSet.add(context.getInitiatorId());
                    }
                } else if ("ROLES".equals(type)) {
                    if (recipientParams != null) {
                        Object roleKeysObj = recipientParams.get("roleKeys");
                        if (roleKeysObj instanceof List) {
                            @SuppressWarnings("unchecked")
                            List<String> roleKeys = (List<String>) roleKeysObj;
                            for (String roleKey : roleKeys) {
                                if (roleKey != null && !roleKey.trim().isEmpty()) {
                                    userIdSet.addAll(roleUserCache.getUserIdsByRoleKey(roleKey.trim()));
                                }
                            }
                        } else if (roleKeysObj instanceof String) {
                            for (String roleKey : ((String) roleKeysObj).split(",")) {
                                if (roleKey != null && !roleKey.trim().isEmpty()) {
                                    userIdSet.addAll(roleUserCache.getUserIdsByRoleKey(roleKey.trim()));
                                }
                            }
                        }
                    }
                } else if ("USERS".equals(type)) {
                    if (recipientParams != null) {
                        Object userIdsObj = recipientParams.get("userIds");
                        if (userIdsObj instanceof List) {
                            @SuppressWarnings("unchecked")
                            List<Object> rawIds = (List<Object>) userIdsObj;
                            for (Object id : rawIds) {
                                if (id instanceof Number) {
                                    userIdSet.add(((Number) id).longValue());
                                }
                            }
                        } else if (userIdsObj instanceof String) {
                            for (String s : ((String) userIdsObj).split(",")) {
                                try {
                                    userIdSet.add(Long.parseLong(s.trim()));
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        }
                    }
                } else if ("MERCHANT".equals(type)) {
                    Long merchantId = null;
                    if (recipientParams != null) {
                        Object mObj = recipientParams.get("merchantId");
                        if (mObj instanceof Number) {
                            merchantId = ((Number) mObj).longValue();
                        }
                    }
                    if (merchantId == null && context != null) {
                        merchantId = context.getMerchantId();
                    }
                    if (merchantId != null) {
                        try {
                            List<SysUser> merchantUsers = userMapper.selectUsersByMerchantId(merchantId);
                            if (merchantUsers != null) {
                                for (SysUser u : merchantUsers) {
                                    if (u != null && u.getId() != null) {
                                        userIdSet.add(u.getId());
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("查询商户用户失败, merchantId={}", merchantId, e);
                        }
                    }
                } else if ("PREV_ASSIGNEES".equals(type)) {
                    if (context != null && context.getPrevAssigneeIds() != null) {
                        userIdSet.addAll(context.getPrevAssigneeIds());
                    }
                } else if ("NEXT_ASSIGNEES".equals(type)) {
                    if (context != null && context.getNextAssigneeIds() != null) {
                        userIdSet.addAll(context.getNextAssigneeIds());
                    }
                } else {
                    log.warn("未知收件人类型: {}", type);
                }
            } catch (Exception e) {
                log.warn("解析收件人类型失败, type={}", type, e);
            }
        }
        // creatorUsername 特殊处理（与原 RecipientResolver 行为对齐）
        if (recipientParams != null) {
            Object usernameObj = recipientParams.get("creatorUsername");
            if (usernameObj instanceof String) {
                String username = (String) usernameObj;
                if (!username.isEmpty()) {
                    try {
                        SysUser user = userMapper.selectUserByUsername(username);
                        if (user != null && user.getId() != null) {
                            userIdSet.add(user.getId());
                        }
                    } catch (Exception e) {
                        log.warn("按用户名解析用户失败, username={}", username, e);
                    }
                }
            }
        }
        return new ArrayList<Long>(userIdSet);
    }

    /**
     * 处理新格式通知配置
     */
    private void handleNewFormatNotification(TaskCreatedEvent event, NodeNotificationConfig config,
                                           WorkflowNotificationContext context, Map<String, String> extraParams) {
        // 1. 默认通知审批人（notifyAssignee=true）
        if (config.isNotifyAssignee() && event.getAssigneeId() != null) {
            List<Long> assigneeList = new ArrayList<Long>();
            assigneeList.add(event.getAssigneeId());
            log.debug("准备发送节点审批人通知: template={}, taskId={}, assigneeId={}, channels={}",
                    config.getTemplateKey(), event.getTaskId(), event.getAssigneeId(), config.getChannels());
            notificationHelper.notifyByContext(
                    config.getTemplateKey(),
                    assigneeList,
                    context,
                    config.getChannels(),
                    extraParams
            );
            log.debug("节点审批人通知已提交: template={}, taskId={}, assigneeId={}",
                    config.getTemplateKey(), event.getTaskId(), event.getAssigneeId());
        }

        // 2. 通知其他人（INITIATOR, ROLES 等）
        if (config.getNotifyOthers() != null && !config.getNotifyOthers().isEmpty()) {
            for (NotifyOther other : config.getNotifyOthers()) {
                List<Long> userIds = resolveNotifyOther(other, event);
                if (userIds != null && !userIds.isEmpty()) {
                    notificationHelper.notifyByContext(
                            other.getTemplateKey(),
                            userIds,
                            context,
                            config.getChannels(),
                            extraParams
                    );
                    log.debug("工作流节点其他人通知已发送: template={}, taskId={}, type={}, userCount={}",
                            other.getTemplateKey(), event.getTaskId(), other.getType(), userIds.size());
                }
            }
        }
    }

    /**
     * 解析 notifyOthers 配置中的收件人
     */
    private List<Long> resolveNotifyOther(NotifyOther other, TaskCreatedEvent event) {
        Set<Long> userIdSet = new HashSet<Long>();
        String type = other.getType();

        if ("INITIATOR".equals(type)) {
            // 通知发起人
            if (event.getProcessInstanceId() != null) {
                WfProcessInstance instance = processInstanceMapper.selectById(event.getProcessInstanceId());
                if (instance != null && instance.getInitiatorId() != null) {
                    userIdSet.add(instance.getInitiatorId());
                }
            }
        } else if ("MERCHANT".equals(type)) {
            // 通知关联商户用户
            if (event.getProcessInstanceId() != null) {
                WfProcessInstance instance = processInstanceMapper.selectById(event.getProcessInstanceId());
                if (instance != null && instance.getMerchantId() != null) {
                    try {
                        List<SysUser> merchantUsers = userMapper.selectUsersByMerchantId(instance.getMerchantId());
                        if (merchantUsers != null) {
                            for (SysUser user : merchantUsers) {
                                userIdSet.add(user.getId());
                            }
                            log.debug("通知关联商户用户: merchantId={}, userCount={}", instance.getMerchantId(), merchantUsers.size());
                        }
                    } catch (Exception e) {
                        log.warn("查询商户用户失败, merchantId={}", instance.getMerchantId(), e);
                    }
                }
            }
        } else if ("ROLES".equals(type)) {
            // 通知角色（走缓存）
            Map<String, Object> params = other.getParams();
            if (params != null) {
                Object roleKeysObj = params.get("roleKeys");
                if (roleKeysObj instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<String> roleKeys = (List<String>) roleKeysObj;
                    for (String roleKey : roleKeys) {
                        userIdSet.addAll(roleUserCache.getUserIdsByRoleKey(roleKey.trim()));
                    }
                }
            }
        } else if ("USERS".equals(type)) {
            // 通知指定用户
            Map<String, Object> params = other.getParams();
            if (params != null) {
                Object userIdsObj = params.get("userIds");
                if (userIdsObj instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<Number> userIds = (List<Number>) userIdsObj;
                    for (Number userId : userIds) {
                        userIdSet.add(userId.longValue());
                    }
                }
            }
        }

        return new ArrayList<Long>(userIdSet);
    }

    // ==================== 节点配置解析 ====================

    private NodeNotificationConfig loadNodeNotificationConfig(Long processInstanceId, String nodeId) {
        if (processInstanceId == null) {
            return null;
        }

        // 查询流程实例获取 processDefinitionId
        WfProcessInstance instance = processInstanceMapper.selectById(processInstanceId);
        if (instance == null) {
            return null;
        }

        // 查询节点配置
        WfNodeConfig nodeConfig;
        if (nodeId != null) {
            nodeConfig = nodeConfigMapper.selectByDefinitionAndNodeId(instance.getProcessDefinitionId(), nodeId);
        } else {
            // 流程完成时查询最后一个节点（通过 processDefinitionId + nodeId 查询不到，用 null）
            nodeConfig = null;
        }

        if (nodeConfig == null || nodeConfig.getNodeProperties() == null) {
            return null;
        }

        return parseNodeNotificationConfig(nodeConfig.getNodeProperties());
    }

    private NodeNotificationConfig parseNodeNotificationConfig(String nodeProperties) {
        try {
            Map<String, Object> props = objectMapper.readValue(nodeProperties,
                    new TypeReference<Map<String, Object>>() {});

            // 检查是否是新格式（notificationEnabled 或 notifyAssignee 字段）
            Boolean notificationEnabled = (Boolean) props.get("notificationEnabled");
            Boolean notifyAssignee = (Boolean) props.get("notifyAssignee");
            Object notifyOthersObj = props.get("notifyOthers");

            if (notificationEnabled != null || notifyAssignee != null || notifyOthersObj instanceof List) {
                // 新格式
                return parseNewFormatConfig(props);
            }

            // 旧格式兼容
            return parseOldFormatConfig(props);
        } catch (Exception e) {
            log.warn("解析节点通知配置失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 解析新格式配置
     */
    private NodeNotificationConfig parseNewFormatConfig(Map<String, Object> props) {
        NodeNotificationConfig config = new NodeNotificationConfig();
        config.setNewFormat(true);

        // notificationEnabled
        Boolean notificationEnabled = (Boolean) props.get("notificationEnabled");
        config.setNotificationEnabled(notificationEnabled != null && notificationEnabled);

        if (!config.isNotificationEnabled()) {
            return config;
        }

        // notifyAssignee（默认 true）
        Boolean notifyAssignee = (Boolean) props.get("notifyAssignee");
        config.setNotifyAssignee(notifyAssignee == null || notifyAssignee);

        // 通用模板Key（用于审批人通知）
        String templateKey = (String) props.get("templateKey");
        config.setTemplateKey(templateKey);

        // notifyOthers
        Object notifyOthersObj = props.get("notifyOthers");
        if (notifyOthersObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> notifyOthersList = (List<Map<String, Object>>) notifyOthersObj;
            List<NotifyOther> others = new ArrayList<NotifyOther>();
            for (Map<String, Object> otherMap : notifyOthersList) {
                NotifyOther other = new NotifyOther();
                other.setType((String) otherMap.get("type"));
                other.setTemplateKey((String) otherMap.get("templateKey"));
                @SuppressWarnings("unchecked")
                Map<String, Object> params = (Map<String, Object>) otherMap.get("params");
                other.setParams(params);
                others.add(other);
            }
            config.setNotifyOthers(others);
        }

        // channels
        @SuppressWarnings("unchecked")
        List<String> channels = (List<String>) props.get("notificationChannels");
        config.setChannels(channels != null ? channels : new ArrayList<String>());

        return config;
    }

    /**
     * 解析旧格式配置（兼容）
     */
    private NodeNotificationConfig parseOldFormatConfig(Map<String, Object> props) {
        NodeNotificationConfig config = new NodeNotificationConfig();
        config.setNewFormat(false);

        // 优先从扁平结构读取（前端新版保存格式）
        String templateKey = (String) props.get("notificationTemplateKey");
        if (templateKey == null) {
            // 兼容嵌套结构（旧版格式）
            Object notificationObj = props.get("notification");
            if (notificationObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> notifMap = (Map<String, Object>) notificationObj;
                templateKey = (String) notifMap.get("templateKey");
            }
        }

        if (templateKey == null || templateKey.isEmpty()) {
            return config;
        }

        config.setTemplateKey(templateKey);

        // recipients - 优先扁平结构
        @SuppressWarnings("unchecked")
        List<String> flatRecipients = (List<String>) props.get("notificationRecipients");
        if (flatRecipients != null && !flatRecipients.isEmpty()) {
            config.setRecipients(flatRecipients);
        } else {
            // 兼容嵌套结构
            Object notificationObj = props.get("notification");
            if (notificationObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> notifMap = (Map<String, Object>) notificationObj;
                Object recipientsObj = notifMap.get("recipients");
                if (recipientsObj instanceof List) {
                    config.setRecipients((List<String>) recipientsObj);
                }
            }
        }

        // recipientParams - 扁平结构
        @SuppressWarnings("unchecked")
        Map<String, Object> flatRecipientParams = (Map<String, Object>) props.get("notificationRecipientParams");
        if (flatRecipientParams != null && !flatRecipientParams.isEmpty()) {
            config.setRecipientParams(flatRecipientParams);
        } else {
            // 尝试从扁平字段构建 recipientParams
            Map<String, Object> builtParams = new HashMap<String, Object>();

            // roleKeys
            @SuppressWarnings("unchecked")
            List<String> roleKeys = (List<String>) props.get("notificationRoleKeys");
            if (roleKeys != null && !roleKeys.isEmpty()) {
                builtParams.put("roleKeys", roleKeys);
            }

            // userIds
            String userIds = (String) props.get("notificationUserIds");
            if (userIds != null && !userIds.trim().isEmpty()) {
                builtParams.put("userIds", userIds);
            }

            if (!builtParams.isEmpty()) {
                config.setRecipientParams(builtParams);
            } else {
                // 兼容嵌套结构
                Object notificationObj = props.get("notification");
                if (notificationObj instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> notifMap = (Map<String, Object>) notificationObj;
                    Object recipientParamsObj = notifMap.get("recipientParams");
                    if (recipientParamsObj instanceof Map) {
                        config.setRecipientParams((Map<String, Object>) recipientParamsObj);
                    }
                }
            }
        }

        // channels - 优先扁平结构
        @SuppressWarnings("unchecked")
        List<String> flatChannels = (List<String>) props.get("notificationChannels");
        if (flatChannels != null && !flatChannels.isEmpty()) {
            config.setChannels(flatChannels);
        } else {
            // 兼容嵌套结构
            Object notificationObj = props.get("notification");
            if (notificationObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> notifMap = (Map<String, Object>) notificationObj;
                Object channelsObj = notifMap.get("channels");
                if (channelsObj instanceof List) {
                    config.setChannels((List<String>) channelsObj);
                }
            }
        }

        return config;
    }

    // ==================== 上下文构建 ====================

    private WorkflowNotificationContext buildContext(TaskCreatedEvent event, Map<String, Object> recipientParams) {
        WorkflowNotificationContext.WorkflowNotificationContextBuilder builder = WorkflowNotificationContext.builder()
                .processInstanceId(event.getProcessInstanceId())
                .businessType(event.getBusinessType())
                .businessId(event.getBusinessId())
                .businessNo(event.getBusinessTitle())
                .taskId(event.getTaskId())
                .taskName(event.getTaskName())
                .nodeId(event.getNodeId())
                .assigneeId(event.getAssigneeId())
                .assigneeName(event.getAssigneeName())
                .variables(event.getVariables())
                .recipientParams(recipientParams);

        // 补充流程实例信息
        if (event.getProcessInstanceId() != null) {
            WfProcessInstance instance = processInstanceMapper.selectById(event.getProcessInstanceId());
            if (instance != null) {
                builder.initiatorId(instance.getInitiatorId())
                        .initiatorName(instance.getInitiatorName())
                        .merchantId(instance.getMerchantId());
            }
        }

        return builder.build();
    }

    private Map<String, String> buildExtraParams(TaskCreatedEvent event, String businessUrl) {
        Map<String, String> params = new HashMap<String, String>();
        if (businessUrl != null) {
            params.put("link", businessUrl);
        }
        // 审批任务通知：添加 taskId 到额外参数（小程序可通过此字段判断跳转审批页面）
        if (event.getTaskId() != null) {
            params.put("taskId", String.valueOf(event.getTaskId()));
        }
        if (event.getAssigneeName() != null) {
            params.put("assigneeName", event.getAssigneeName());
        }
        if (event.getTaskName() != null) {
            params.put("taskName", event.getTaskName());
        }
        return params;
    }

    // ==================== 内部类 ====================

    /**
     * 节点通知配置（旧格式）
     */
    private static class NodeNotificationConfig {
        private boolean newFormat;
        private boolean notificationEnabled = true;
        private boolean notifyAssignee = true;
        private String templateKey;
        private List<String> recipients;
        private Map<String, Object> recipientParams;
        private List<String> channels;
        private List<NotifyOther> notifyOthers;

        public boolean isNewFormat() { return newFormat; }
        public void setNewFormat(boolean newFormat) { this.newFormat = newFormat; }
        public boolean isNotificationEnabled() { return notificationEnabled; }
        public void setNotificationEnabled(boolean notificationEnabled) { this.notificationEnabled = notificationEnabled; }
        public boolean isNotifyAssignee() { return notifyAssignee; }
        public void setNotifyAssignee(boolean notifyAssignee) { this.notifyAssignee = notifyAssignee; }
        public String getTemplateKey() { return templateKey; }
        public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
        public List<String> getRecipients() { return recipients; }
        public void setRecipients(List<String> recipients) { this.recipients = recipients; }
        public Map<String, Object> getRecipientParams() { return recipientParams; }
        public void setRecipientParams(Map<String, Object> recipientParams) { this.recipientParams = recipientParams; }
        public List<String> getChannels() { return channels; }
        public void setChannels(List<String> channels) { this.channels = channels; }
        public List<NotifyOther> getNotifyOthers() { return notifyOthers; }
        public void setNotifyOthers(List<NotifyOther> notifyOthers) { this.notifyOthers = notifyOthers; }
    }

    /**
     * 通知其他人配置（新格式）
     */
    private static class NotifyOther {
        private String type;
        private String templateKey;
        private Map<String, Object> params;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getTemplateKey() { return templateKey; }
        public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
        public Map<String, Object> getParams() { return params; }
        public void setParams(Map<String, Object> params) { this.params = params; }
    }
}
