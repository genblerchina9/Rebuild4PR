package com.mallmanagesystem.notification;

import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.event.NotificationEvent;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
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

    /** 全局通知幂等性缓存：防止同一业务+模板重复发送 */
    private static final Map<String, Long> GLOBAL_DEDUP = new ConcurrentHashMap<>();

    private final NotificationTemplateRegistry registry;
    private final ApplicationEventPublisher eventPublisher;
    private final SysRoleMapper roleMapper;
    private final SysUserMapper userMapper;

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

        // 按角色解析收件人
        List<String> roles = template.getRecipientRoles();
        if (roles != null && !roles.isEmpty()) {
            for (String roleKey : roles) {
                try {
                    SysRole role = roleMapper.selectRoleByKey(roleKey);
                    if (role != null) {
                        List<SysUser> users = userMapper.selectUsersByRoleId(role.getId());
                        if (users != null) {
                            for (SysUser user : users) {
                                userIdSet.add(user.getId());
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("解析角色收件人失败, roleKey={}", roleKey, e);
                }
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

        // 模板占位符替换
        String bizIdStr = bizId != null ? bizId.toString() : "";
        String bizNoStr = bizNo != null ? bizNo : "";
        String title = replacePlaceholders(template.getTitlePattern(), bizIdStr, bizNoStr);
        String content = replacePlaceholders(template.getContentPattern(), bizIdStr, bizNoStr);
        String link = replacePlaceholders(template.getLinkPattern(), bizIdStr, bizNoStr);

        // 发布通知事件
        List<Long> userIds = new ArrayList<Long>(userIdSet);
        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority()
        ));

        log.info("通知已发布: template={}, bizId={}, bizNo={}, recipients={}", templateKey, bizId, bizNo, userIds.size());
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

        // 按角色解析收件人
        List<String> roles = template.getRecipientRoles();
        if (roles != null && !roles.isEmpty()) {
            for (String roleKey : roles) {
                try {
                    SysRole role = roleMapper.selectRoleByKey(roleKey);
                    if (role != null) {
                        List<SysUser> users = userMapper.selectUsersByRoleId(role.getId());
                        if (users != null) {
                            for (SysUser user : users) {
                                userIdSet.add(user.getId());
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("解析角色收件人失败, roleKey={}", roleKey, e);
                }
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

        List<Long> userIds = new ArrayList<Long>(userIdSet);
        eventPublisher.publishEvent(new NotificationEvent(
                this, userIds, template.getType(), title, content, link,
                template.getBizType(), bizId, template.getPriority()
        ));

        log.info("通知已发布: template={}, bizId={}, bizNo={}, recipients={}", templateKey, bizId, bizNo, userIds.size());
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

        // 全局幂等检查
        String dedupKey = templateKey + ":" + bizId;
        Long now = System.currentTimeMillis();
        Long lastSent = GLOBAL_DEDUP.get(dedupKey);
        if (lastSent != null && (now - lastSent) < 60_000) {
            log.warn("通知幂等跳过(4-param): template={}, bizId={}, 距上次 {}ms", templateKey, bizId, (now - lastSent));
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
                template.getBizType(), bizId, template.getPriority()
        ));

        // 全局幂等记录
        GLOBAL_DEDUP.put(dedupKey, now);
        if (GLOBAL_DEDUP.size() > 1000) {
            GLOBAL_DEDUP.entrySet().removeIf(e -> (System.currentTimeMillis() - e.getValue()) > 60_000);
        }

        log.info("通知已发布(指定用户): template={}, bizId={}, userCount={}", templateKey, bizId, userIds.size());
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
                template.getBizType(), bizId, template.getPriority()
        ));

        log.info("通知已发布(指定用户+自定义链接): template={}, bizId={}, link={}, userCount={}",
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
                template.getBizType(), bizId, template.getPriority()
        ));

        log.info("通知已发布(指定用户+额外占位符): template={}, bizId={}, userCount={}",
                templateKey, bizId, userIds.size());
    }

    private String replacePlaceholders(String pattern, String bizId, String bizNo) {
        if (pattern == null) {
            return "";
        }
        return pattern.replace("{bizId}", bizId).replace("{bizNo}", bizNo);
    }
}
