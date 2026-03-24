package com.mallmanagesystem.notification;

import com.mallmanagesystem.entity.SysNotificationTemplate;
import com.mallmanagesystem.mapper.SysNotificationTemplateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.*;

/**
 * 通知模板注册中心
 * <p>
 * 从数据库加载通知模板配置。模板在 sys_notification_template 表中管理。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationTemplateRegistry {

    private final SysNotificationTemplateMapper templateMapper;
    private final Map<String, NotificationTemplate> templates = new HashMap<String, NotificationTemplate>();

    @PostConstruct
    public void init() {
        loadTemplatesFromDatabase();
    }

    /**
     * 从数据库加载模板
     */
    public void loadTemplatesFromDatabase() {
        templates.clear();
        List<SysNotificationTemplate> dbTemplates = templateMapper.selectAllEnabled();
        for (SysNotificationTemplate t : dbTemplates) {
            NotificationTemplate template = convertToNotificationTemplate(t);
            register(template);
        }
        log.info("从数据库加载 {} 个通知模板", templates.size());
    }

    /**
     * 将数据库实体转换为NotificationTemplate对象
     */
    private NotificationTemplate convertToNotificationTemplate(SysNotificationTemplate entity) {
        List<String> recipientRoles = new ArrayList<String>();
        if (entity.getRecipientRoles() != null && !entity.getRecipientRoles().isEmpty()) {
            recipientRoles = Arrays.asList(entity.getRecipientRoles().split(","));
        }

        List<String> channels = new ArrayList<String>();
        channels.add("IN_APP"); // 默认渠道
        if (entity.getChannels() != null && !entity.getChannels().isEmpty()) {
            channels = Arrays.asList(entity.getChannels().split(","));
        }

        return NotificationTemplate.builder()
                .key(entity.getTemplateKey())
                .type(entity.getType())
                .titlePattern(entity.getTitlePattern())
                .contentPattern(entity.getContentPattern())
                .linkPattern(entity.getLinkPattern())
                .recipientRoles(recipientRoles)
                .notifyCreator(entity.getNotifyCreator() != null && entity.getNotifyCreator())
                .priority(entity.getPriority())
                .bizType(entity.getBizType())
                .channels(channels)
                .build();
    }

    /**
     * 注册模板
     */
    public void register(NotificationTemplate template) {
        templates.put(template.getKey(), template);
    }

    /**
     * 根据模板Key获取模板
     */
    public NotificationTemplate getTemplate(String key) {
        return templates.get(key);
    }

    /**
     * 获取所有已注册模板Key
     */
    public Set<String> getAllKeys() {
        return Collections.unmodifiableSet(templates.keySet());
    }

    /**
     * 重新加载模板（供外部调用刷新缓存）
     */
    public void reload() {
        loadTemplatesFromDatabase();
    }
}
