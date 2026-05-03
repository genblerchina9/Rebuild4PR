package com.mallmanagesystem.notification;

import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.event.NotificationEvent;
import com.mallmanagesystem.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通知助手 —— 业务层唯一入口
 * <p>
 * 业务 Service 只需一行代码即可发送通知：
 * <pre>
 *   notificationHelper.notify("CONTRACT_APPROVED", contractId, contractNo);
 *   notificationHelper.notify("CONTRACT_APPROVED", contractId, contractNo, creatorUsername);
 * </pre>
 * 所有的"发给谁、发什么内容、走什么渠道"均由通知中心统一管理。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationHelper {

    /** 去重窗口：同 templateKey + bizId 在窗口内只发一次 */
    private static final long DEDUP_WINDOW_MS = 60_000L;

    /** 去重条目保留时长：略大于窗口，给边界请求留余量 */
    private static final long DEDUP_RETENTION_MS = 5 * 60_000L;

    /** 内存安全兜底：超过此阈值立即强制清理，防止异常峰值撑爆 */
    private static final int DEDUP_SAFETY_MAX = 10_000;

    /** 全局通知幂等性缓存：防止同一业务+模板重复发送 */
    private static final Map<String, Long> GLOBAL_DEDUP = new ConcurrentHashMap<>();

    private final NotificationTemplateRegistry registry;
    private final ApplicationEventPublisher eventPublisher;
    private final SysUserMapper userMapper;
    private final RoleUserCache roleUserCache;

    /**
     * 按模板发送通知（自动解析角色收件人）
     *
     * @param templateKey 模板标识（如 "CONTRACT_APPROVED"）
     * @param bizId       业务ID
     * @param bizNo       业务编号（用于占位符替换）
     */
    public void notify(String templateKey, Long bizId, String bizNo) {
        notify(templateKey, bizId, bizNo, null);
    }

    /**
     * 按模板发送通知（带创建人通知）
     *
     * @param templateKey     模板标识
     * @param bizId           业务ID
     * @param bizNo           业务编号
     * @param creatorUsername  创建人用户名（当模板 notifyCreator=true 时会发送给此用户）
     */
    public void notify(String templateKey, Long bizId, String bizNo, String creatorUsername) {
        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        Set<Long> userIdSet = new HashSet<Long>();

        // 按角色解析收件人（走缓存）
        List<String> roles = template.getRecipientRoles();
        if (roles != null && !roles.isEmpty()) {
            for (String roleKey : roles) {
                userIdSet.addAll(roleUserCache.getUserIdsByRoleKey(roleKey));
            }
        }

        // 通知创建人
        if (template.isNotifyCreator() && creatorUsername != null && !creatorUsername.isEmpty()) {
            try {
                SysUser creator = userMapper.selectUserByUsername(creatorUsername);
                if (creator != null) {
                    userIdSet.add(creator.getId());
                }
            } catch (Exception e) {
                log.warn("解析创建人失败, username={}", creatorUsername, e);
            }
        }

        if (userIdSet.isEmpty()) {
            log.warn("通知 {} 无收件人，跳过发送, bizId={}", templateKey, bizId);
            return;
        }

        // 去重检查（放在收件人解析之后，用收件人列表参与去重key）
        List<Long> userIds = new ArrayList<Long>(userIdSet);
        if (shouldSkipByDedup(templateKey, bizId, userIds)) {
            return;
        }

        // 模板占位符替换
        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        // 发布通知事件
        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority(),
                template.getChannels()
        ));
        markDedup(templateKey, bizId, userIds);

        log.debug("通知已发布: template={}, bizId={}, bizNo={}, recipients={}", templateKey, bizId, bizNo, userIds.size());
    }

    /**
     * 按模板发送通知（带额外占位符，如驳回原因）
     *
     * @param templateKey     模板标识
     * @param bizId           业务ID
     * @param bizNo           业务编号
     * @param creatorUsername  创建人用户名
     * @param extraReplacements 额外占位符替换（如 comment）
     */
    public void notify(String templateKey, Long bizId, String bizNo, String creatorUsername, Map<String, String> extraReplacements) {
        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        Set<Long> userIdSet = new HashSet<Long>();

        // 按角色解析收件人（走缓存）
        List<String> roles = template.getRecipientRoles();
        if (roles != null && !roles.isEmpty()) {
            for (String roleKey : roles) {
                userIdSet.addAll(roleUserCache.getUserIdsByRoleKey(roleKey));
            }
        }

        // 通知创建人
        if (template.isNotifyCreator() && creatorUsername != null && !creatorUsername.isEmpty()) {
            try {
                SysUser creator = userMapper.selectUserByUsername(creatorUsername);
                if (creator != null) {
                    userIdSet.add(creator.getId());
                }
            } catch (Exception e) {
                log.warn("解析创建人失败, username={}", creatorUsername, e);
            }
        }

        if (userIdSet.isEmpty()) {
            log.warn("通知 {} 无收件人，跳过发送, bizId={}", templateKey, bizId);
            return;
        }

        // 去重检查（放在收件人解析之后，用收件人列表参与去重key）
        List<Long> userIds = new ArrayList<Long>(userIdSet);
        if (shouldSkipByDedup(templateKey, bizId, userIds)) {
            return;
        }

        // 模板占位符替换
        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        // 替换额外占位符
        if (extraReplacements != null) {
            for (Map.Entry<String, String> entry : extraReplacements.entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                String value = entry.getValue() != null ? entry.getValue() : "";
                title = title.replace(placeholder, value);
                content = content.replace(placeholder, value);
            }
        }

        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority(),
                template.getChannels()
        ));
        markDedup(templateKey, bizId, userIds);

        log.debug("通知已发布: template={}, bizId={}, bizNo={}, recipients={}", templateKey, bizId, bizNo, userIds.size());
    }

    /**
     * 指定收件人发送通知（不走模板角色解析）
     *
     * @param templateKey 模板标识
     * @param userIds     指定的收件人ID列表
     * @param bizId       业务ID
     * @param bizNo       业务编号
     */
    public void notifyUsers(String templateKey, List<Long> userIds, Long bizId, String bizNo) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        // 去重检查（用收件人数量参与去重key）
        if (shouldSkipByDedup(templateKey, bizId, userIds)) {
            return;
        }

        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority(),
                template.getChannels()
        ));
        markDedup(templateKey, bizId, userIds);

        log.debug("通知已发布(指定用户): template={}, bizId={}, userCount={}", templateKey, bizId, userIds.size());
    }

    /**
     * 指定收件人发送通知（自定义链接，不使用模板链接）
     *
     * @param templateKey 模板标识
     * @param userIds     指定的收件人ID列表
     * @param bizId       业务ID
     * @param bizNo       业务编号
     * @param customLink  自定义链接（覆盖模板的linkPattern）
     */
    public void notifyUsers(String templateKey, List<Long> userIds, Long bizId, String bizNo, String customLink) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        // 去重检查（用收件人数量参与去重key）
        if (shouldSkipByDedup(templateKey, bizId, userIds)) {
            return;
        }

        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = (customLink != null && !customLink.isEmpty()) ? customLink
                : replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority(),
                template.getChannels()
        ));
        markDedup(templateKey, bizId, userIds);

        log.debug("通知已发布(指定用户+自定义链接): template={}, bizId={}, link={}, userCount={}",
                templateKey, bizId, link, userIds.size());
    }

    /**
     * 指定收件人发送通知（带额外占位符替换，如驳回原因）
     *
     * @param templateKey 模板标识
     * @param userIds     指定的收件人ID列表
     * @param bizId       业务ID
     * @param bizNo       业务编号
     * @param extraReplacements 额外占位符替换（如 comment）
     */
    public void notifyUsers(String templateKey, List<Long> userIds, Long bizId, String bizNo,
                           Map<String, String> extraReplacements) {
        notifyUsers(templateKey, userIds, bizId, bizNo, null, extraReplacements);
    }

    /**
     * 指定收件人发送通知（带额外占位符替换和自定义链接）
     *
     * @param templateKey 模板标识
     * @param userIds     指定的收件人ID列表
     * @param bizId       业务ID
     * @param bizNo       业务编号
     * @param customLink  自定义链接（覆盖模板的linkPattern）
     * @param extraReplacements 额外占位符替换（如 comment）
     */
    public void notifyUsers(String templateKey, List<Long> userIds, Long bizId, String bizNo,
                           String customLink, Map<String, String> extraReplacements) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        // 去重检查（用收件人数量参与去重key）
        if (shouldSkipByDedup(templateKey, bizId, userIds)) {
            return;
        }

        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = (customLink != null && !customLink.isEmpty()) ? customLink
                : replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        // 替换额外占位符
        if (extraReplacements != null) {
            for (Map.Entry<String, String> entry : extraReplacements.entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                String value = entry.getValue() != null ? entry.getValue() : "";
                title = title.replace(placeholder, value);
                content = content.replace(placeholder, value);
            }
        }

        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority(),
                template.getChannels()
        ));
        markDedup(templateKey, bizId, userIds);

        log.debug("通知已发布(指定用户+额外占位符): template={}, bizId={}, userCount={}",
                templateKey, bizId, userIds.size());
    }

    // ==================== 工作流上下文入口（取代 NotificationCenter） ====================

    /**
     * 按工作流上下文发送通知（指定收件人）
     * <p>
     * 这是从原 NotificationCenter 合并而来的入口，专供工作流节点通知调用。
     * 与 {@link #notifyUsers(String, List, Long, String, String, Map)} 相比，
     * 额外支持：
     * <ul>
     *   <li>从 WorkflowNotificationContext 读取 bizId/bizNo/流程变量</li>
     *   <li>流程变量参与 title/content/link 的占位符替换（如 {planAmount}、{merchantName}）</li>
     *   <li>extraParams 同时替换 link（原 Helper 只替换 title/content）</li>
     *   <li>支持 customChannels 覆盖模板默认渠道</li>
     * </ul>
     * </p>
     *
     * @param templateKey     模板标识
     * @param userIds         收件人ID列表（已由调用方解析）
     * @param context         工作流通知上下文（bizId/bizNo/variables 从中读取，可为 null）
     * @param customChannels  自定义渠道列表；null/空表示使用模板默认渠道
     * @param extraParams     额外占位符替换（comment、link、taskId 等，可为 null）
     */
    public void notifyByContext(String templateKey, List<Long> userIds,
                                 WorkflowNotificationContext context,
                                 List<String> customChannels,
                                 Map<String, String> extraParams) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }

        NotificationTemplate template = registry.getTemplate(templateKey);
        if (template == null) {
            log.warn("通知模板未找到: {}", templateKey);
            return;
        }

        Long bizId = context != null ? context.getBusinessId() : null;
        String bizNo = context != null ? context.getBusinessNo() : null;

        // 去重 userIds，保持原有顺序
        List<Long> uniqueUserIds = new ArrayList<Long>(new java.util.LinkedHashSet<Long>(userIds));

        // 去重检查（放在收件人去重之后，用收件人数量参与去重key）
        if (shouldSkipByDedup(templateKey, bizId, uniqueUserIds)) {
            return;
        }

        // 基础占位符替换：bizId / bizNo
        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        // extraParams 替换（同时作用于 title/content/link）
        if (extraParams != null && !extraParams.isEmpty()) {
            for (Map.Entry<String, String> entry : extraParams.entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                String value = entry.getValue() != null ? entry.getValue() : "";
                title = title.replace(placeholder, value);
                content = content.replace(placeholder, value);
                link = link == null ? null : link.replace(placeholder, value);
            }
        }

        // 工作流变量替换（如 {planAmount}、{merchantName}）
        if (context != null && context.getVariables() != null) {
            for (Map.Entry<String, Object> entry : context.getVariables().entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                String value = entry.getValue() != null ? entry.getValue().toString() : "";
                title = title.replace(placeholder, value);
                content = content.replace(placeholder, value);
                link = link == null ? null : link.replace(placeholder, value);
            }
        }

        // 渠道解析：customChannels > 模板 channels > 默认 [IN_APP]
        List<String> channels;
        if (customChannels != null && !customChannels.isEmpty()) {
            channels = customChannels;
        } else if (template.getChannels() != null && !template.getChannels().isEmpty()) {
            channels = template.getChannels();
        } else {
            channels = java.util.Collections.singletonList("IN_APP");
        }

        eventPublisher.publishEvent(new NotificationEvent(
                this, uniqueUserIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority(), channels
        ));
        markDedup(templateKey, bizId, uniqueUserIds);

        log.debug("通知已发布(工作流上下文): template={}, bizId={}, channels={}, recipients={}",
                templateKey, bizId, channels, uniqueUserIds.size());
    }

    // ---- 统一去重辅助方法 ----

    /**
     * 60 秒内同 templateKey + bizId + recipientCount 的去重检查
     * <p>
     * 去重 key 包含收件人数量，避免审批流中不同节点的通知互相去重。
     * 场景：同一合同（bizId）的审批流 it01→zs1→yy1→cw1，
     * 各节点都发 WORKFLOW_TASK_ASSIGNED，但收件人不同（不同审批人），
     * 如果只按 templateKey+bizId 去重，审批快时后续节点通知会被吞掉。
     * </p>
     * <p>
     * 去重 key 包含收件人 ID 排序后的拼接，确保发给不同人的通知不被互相去重，
     * 同时完全相同的通知（同模板+同业务+同收件人）在窗口内不会重复发送。
     * </p>
     * @return true 表示应跳过本次发送
     */
    private boolean shouldSkipByDedup(String templateKey, Long bizId, List<Long> userIds) {
        if (bizId == null) {
            return false;
        }
        String dedupKey = templateKey + ":" + bizId + ":" + buildRecipientFingerprint(userIds);
        long now = System.currentTimeMillis();
        Long lastSent = GLOBAL_DEDUP.get(dedupKey);
        if (lastSent != null && (now - lastSent) < DEDUP_WINDOW_MS) {
            log.warn("通知幂等跳过: template={}, bizId={}, fingerprint={}, 距上次 {}ms",
                    templateKey, bizId, buildRecipientFingerprint(userIds), (now - lastSent));
            return true;
        }
        return false;
    }

    /** 记录本次发送时间戳；异常峰值时兜底强制清理 */
    private void markDedup(String templateKey, Long bizId, List<Long> userIds) {
        if (bizId == null) {
            return;
        }
        String dedupKey = templateKey + ":" + bizId + ":" + buildRecipientFingerprint(userIds);
        GLOBAL_DEDUP.put(dedupKey, System.currentTimeMillis());
        // 只在异常峰值时做兜底清理；常规淘汰交给 @Scheduled evictStaleDedupEntries
        if (GLOBAL_DEDUP.size() > DEDUP_SAFETY_MAX) {
            long cutoff = System.currentTimeMillis() - DEDUP_WINDOW_MS;
            int before = GLOBAL_DEDUP.size();
            GLOBAL_DEDUP.entrySet().removeIf(e -> e.getValue() < cutoff);
            log.warn("通知去重表超安全阈值({}), 紧急清理: {} -> {}",
                    DEDUP_SAFETY_MAX, before, GLOBAL_DEDUP.size());
        }
    }

    /**
     * 定时淘汰去重表中已超出保留窗口的条目
     * <p>
     * 每分钟扫描一次，淘汰早于 {@link #DEDUP_RETENTION_MS} 的条目。
     * 去重窗口为 60 秒，保留 5 分钟足以覆盖所有有效命中；超出即无用。
     * </p>
     * <p>
     * 必须有这个定时任务的原因：原来的清理只在 `size > 1000` 时触发，
     * 在通知量不大的实例上永远达不到阈值，导致 map 只增不减（内存缓慢泄漏）。
     * </p>
     */
    @Scheduled(fixedDelay = 60_000L, initialDelay = 60_000L)
    public void evictStaleDedupEntries() {
        if (GLOBAL_DEDUP.isEmpty()) {
            return;
        }
        long cutoff = System.currentTimeMillis() - DEDUP_RETENTION_MS;
        int before = GLOBAL_DEDUP.size();
        GLOBAL_DEDUP.entrySet().removeIf(e -> e.getValue() < cutoff);
        int after = GLOBAL_DEDUP.size();
        if (before != after) {
            log.debug("通知去重表定时淘汰: {} -> {}", before, after);
        }
    }

    /**
     * 构建收件人指纹：排序后用逗号拼接，确保 [3,1] 和 [1,3] 产生相同指纹
     */
    private String buildRecipientFingerprint(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return "";
        }
        List<Long> sorted = new ArrayList<Long>(userIds);
        java.util.Collections.sort(sorted);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(sorted.get(i));
        }
        return sb.toString();
    }

    private String replacePlaceholders(String pattern, String bizId, String bizNo) {
        if (pattern == null) {
            return "";
        }
        return pattern.replace("{bizId}", bizId).replace("{bizNo}", bizNo);
    }
}
