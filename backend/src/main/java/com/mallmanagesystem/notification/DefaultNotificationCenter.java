package com.mallmanagesystem.notification;

import com.mallmanagesystem.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 消息通知中心默认实现
 * <p>
 * 职责：
 * <ol>
 *   <li>模板解析：占位符替换（{bizId} / {bizNo} / {comment} 等）</li>
 *   <li>收件人解析：通过 RecipientResolver 将 to[] 类型列表转为 userId 列表</li>
 *   <li>渠道路由：根据 channels 参数选择对应 Channel 实现分发</li>
 * </ol>
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultNotificationCenter implements NotificationCenter {

    /** 默认渠道：仅 IN_APP（兼容旧行为） */
    private static final List<String> DEFAULT_CHANNELS = Collections.singletonList("IN_APP");

    private final NotificationTemplateRegistry registry;
    private final RecipientResolver recipientResolver;
    private final ApplicationEventPublisher eventPublisher;

    // ==================== NotificationCenter 接口实现 ====================

    @Override
    public void notify(String templateKey, Long bizId, String bizNo,
                       List<String> recipients, Map<String, Object> recipientParams,
                       List<String> channels, Map<String, String> extraParams) {
        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        // 1. 解析收件人
        List<Long> userIds = resolveRecipients(template, recipients, recipientParams, null);
        if (userIds.isEmpty()) {
            log.warn("通知 {} 无收件人，跳过发送, bizId={}", templateKey, bizId);
            return;
        }

        // 2. 解析渠道
        List<String> targetChannels = resolveChannels(template, channels);

        // 3. 解析模板内容
        TemplateContent content = resolveTemplate(template, bizId, bizNo, extraParams);

        // 4. 发布事件
        publishNotification(userIds, template, content, targetChannels, bizId);
    }

    @Override
    public void notifyWithContext(String templateKey, WorkflowNotificationContext context,
                                  List<String> recipients, List<String> channels,
                                  Map<String, String> extraParams) {
        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        // 1. 解析收件人（传入 context 用于解析 ASSIGNEE / INITIATOR 等）
        List<Long> userIds = resolveRecipients(template, recipients, buildParamsFromContext(context), context);
        if (userIds.isEmpty()) {
            log.warn("通知 {} 无收件人，跳过发送, bizId={}", templateKey, context != null ? context.getBusinessId() : null);
            return;
        }

        // 2. 解析渠道
        List<String> targetChannels = resolveChannels(template, channels);

        // 3. 解析模板内容（将 context 变量也用于替换）
        String bizNo = context != null ? context.getBusinessNo() : null;
        TemplateContent content = resolveTemplate(template,
                context != null ? context.getBusinessId() : null,
                bizNo, extraParams, context != null ? context.getVariables() : null);

        // 4. 发布事件
        Long bizId = context != null ? context.getBusinessId() : null;
        publishNotification(userIds, template, content, targetChannels, bizId);
    }

    @Override
    public void notifyUsers(String templateKey, List<Long> userIds, Long bizId, String bizNo,
                            List<String> channels, Map<String, String> extraParams) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        List<String> targetChannels = resolveChannels(template, channels);
        TemplateContent content = resolveTemplate(template, bizId, bizNo, extraParams);

        publishNotification(userIds, template, content, targetChannels, bizId);
    }

    @Override
    public void notifyUsersWithContext(String templateKey, List<Long> userIds, WorkflowNotificationContext context,
                                      List<String> channels, Map<String, String> extraParams) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        List<String> targetChannels = resolveChannels(template, channels);

        Long bizId = context != null ? context.getBusinessId() : null;
        String bizNo = context != null ? context.getBusinessNo() : null;
        TemplateContent content = resolveTemplate(template, bizId, bizNo, extraParams,
                context != null ? context.getVariables() : null);

        publishNotification(userIds, template, content, targetChannels, bizId);
    }

    // ==================== 内部方法 ====================

    /**
     * 解析收件人
     */
    private List<Long> resolveRecipients(NotificationTemplate template, List<String> recipients,
                                         Map<String, Object> recipientParams,
                                         WorkflowNotificationContext context) {
        // 如果明确指定了 recipients 类型，使用指定类型
        if (recipients != null && !recipients.isEmpty()) {
            return recipientResolver.resolve(recipients, recipientParams, context);
        }

        // 否则使用模板默认的 recipientRoles
        Set<Long> userIdSet = new HashSet<Long>();

        List<String> roles = template.getRecipientRoles();
        if (roles != null && !roles.isEmpty()) {
            Map<String, Object> paramsFromRoles = new HashMap<String, Object>();
            paramsFromRoles.put("roleKeys", roles);
            // 合并 recipientParams（可能包含 creatorUsername）
            if (recipientParams != null) {
                paramsFromRoles.putAll(recipientParams);
            }
            List<Long> roleUsers = recipientResolver.resolve(
                    Collections.singletonList("ROLES"), paramsFromRoles, context);
            userIdSet.addAll(roleUsers);
        }

        return new ArrayList<Long>(userIdSet);
    }

    /**
     * 解析渠道
     * <p>
     * 优先级：
     * 1. 如果明确指定了非空 channels，则使用指定的 channels
     * 2. 如果没有指定 channels 或指定了空数组，则使用模板配置
     * 3. 如果模板也没有配置 channels，则使用默认值
     * </p>
     */
    private List<String> resolveChannels(NotificationTemplate template, List<String> channels) {
        // 如果明确指定了非空 channels，则使用指定的 channels
        if (channels != null && !channels.isEmpty()) {
            return channels;
        }
        // 如果没有指定 channels 或指定了空数组，则使用模板配置
        if (template.getChannels() != null && !template.getChannels().isEmpty()) {
            return template.getChannels();
        }
        // 如果模板也没有配置 channels，则使用默认值
        return DEFAULT_CHANNELS;
    }

    /**
     * 解析模板内容（title / content / link），并进行占位符替换
     */
    private TemplateContent resolveTemplate(NotificationTemplate template, Long bizId,
                                           String bizNo, Map<String, String> extraParams) {
        return resolveTemplate(template, bizId, bizNo, extraParams, null);
    }

    private TemplateContent resolveTemplate(NotificationTemplate template, Long bizId,
                                           String bizNo, Map<String, String> extraParams,
                                           Map<String, Object> workflowVariables) {
        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";

        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        // 替换额外占位符（如 comment）
        if (extraParams != null) {
            for (Map.Entry<String, String> entry : extraParams.entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                String value = entry.getValue() != null ? entry.getValue() : "";
                title = title.replace(placeholder, value);
                content = content.replace(placeholder, value);
                link = link.replace(placeholder, value);
            }
        }

        // 替换流程变量占位符（如 {planAmount}、{merchantName}）
        if (workflowVariables != null) {
            for (Map.Entry<String, Object> entry : workflowVariables.entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                String value = entry.getValue() != null ? entry.getValue().toString() : "";
                title = title.replace(placeholder, value);
                content = content.replace(placeholder, value);
                link = link.replace(placeholder, value);
            }
        }

        return new TemplateContent(title, content, link);
    }

    /**
     * 发布通知事件
     */
    private void publishNotification(List<Long> userIds, NotificationTemplate template,
                                    TemplateContent content, List<String> channels, Long bizId) {
        // 去重
        List<Long> uniqueUserIds = new ArrayList<Long>(new LinkedHashSet<Long>(userIds));

        eventPublisher.publishEvent(new NotificationEvent(
                this, uniqueUserIds,
                template.getType(),
                content.title,
                content.content,
                content.link,
                template.getBizType(),
                bizId,
                template.getPriority(),
                channels
        ));

        log.info("通知已发布: template={}, bizId={}, channels={}, recipients={}",
                template.getKey(), bizId, channels, uniqueUserIds.size());
    }

    private String replacePlaceholders(String pattern, String bizId, String bizNo) {
        if (pattern == null) {
            return "";
        }
        return pattern.replace("{bizId}", bizId).replace("{bizNo}", bizNo);
    }

    /**
     * 从 context 构建 recipientParams
     */
    private Map<String, Object> buildParamsFromContext(WorkflowNotificationContext context) {
        if (context == null) {
            return new HashMap<String, Object>();
        }
        Map<String, Object> params = new HashMap<String, Object>();
        if (context.getMerchantId() != null) {
            params.put("merchantId", context.getMerchantId());
        }
        if (context.getInitiatorName() != null) {
            params.put("creatorUsername", context.getInitiatorName());
        }
        // 合并上下文中的收件人参数（如 roleKeys、userIds）
        if (context.getRecipientParams() != null) {
            params.putAll(context.getRecipientParams());
        }
        return params;
    }

    // ==================== 内部类 ====================

    private static class TemplateContent {
        final String title;
        final String content;
        final String link;

        TemplateContent(String title, String content, String link) {
            this.title = title;
            this.content = content;
            this.link = link;
        }
    }
}
