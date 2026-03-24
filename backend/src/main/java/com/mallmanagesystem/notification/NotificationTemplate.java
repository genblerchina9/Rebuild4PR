package com.mallmanagesystem.notification;

import java.util.List;

/**
 * 通知模板定义
 * <p>
 * titlePattern / contentPattern / linkPattern 中支持 {bizId} 和 {bizNo} 占位符。
 * </p>
 */
public class NotificationTemplate {

    private String key;
    private String type;
    private String titlePattern;
    private String contentPattern;
    private String linkPattern;
    private List<String> recipientRoles;
    private boolean notifyCreator;
    private String priority;
    private String bizType;
    /** 通知渠道列表，默认 IN_APP；支持多渠道如 ["IN_APP", "MINI_APP"] */
    private List<String> channels;

    // ---- Builder pattern (Java 8 compatible) ----

    private NotificationTemplate() {}

    public static Builder builder() {
        return new Builder();
    }

    public String getKey() { return key; }
    public String getType() { return type; }
    public String getTitlePattern() { return titlePattern; }
    public String getContentPattern() { return contentPattern; }
    public String getLinkPattern() { return linkPattern; }
    public List<String> getRecipientRoles() { return recipientRoles; }
    public boolean isNotifyCreator() { return notifyCreator; }
    public String getPriority() { return priority; }
    public String getBizType() { return bizType; }
    public List<String> getChannels() { return channels; }

    public static class Builder {
        private final NotificationTemplate t = new NotificationTemplate();

        public Builder key(String key) { t.key = key; return this; }
        public Builder type(String type) { t.type = type; return this; }
        public Builder titlePattern(String titlePattern) { t.titlePattern = titlePattern; return this; }
        public Builder contentPattern(String contentPattern) { t.contentPattern = contentPattern; return this; }
        public Builder linkPattern(String linkPattern) { t.linkPattern = linkPattern; return this; }
        public Builder recipientRoles(List<String> recipientRoles) { t.recipientRoles = recipientRoles; return this; }
        public Builder notifyCreator(boolean notifyCreator) { t.notifyCreator = notifyCreator; return this; }
        public Builder priority(String priority) { t.priority = priority; return this; }
        public Builder bizType(String bizType) { t.bizType = bizType; return this; }
        public Builder channels(List<String> channels) { t.channels = channels; return this; }

        public NotificationTemplate build() {
            return t;
        }
    }
}
