package com.mallmanagesystem.notification;

import java.util.List;
import java.util.Map;

/**
 * 消息通知中心接口
 * <p>
 * 所有业务通知（无论来自工作流还是普通业务）统一通过此接口发送。
 * </p>
 *
 * <p>使用示例：</p>
 * <pre>
 * // 按模板发送（自动解析角色收件人，默认 IN_APP 渠道）
 * notificationCenter.notify("BILL_APPROVED", billId, billNo, null, null, null);
 *
 * // 指定收件人类型和渠道
 * List&lt;String&gt; recipients = Arrays.asList("INITIATOR", "MERCHANT");
 * List&lt;String&gt; channels = Arrays.asList("IN_APP", "MINI_APP");
 * Map&lt;String, Object&gt; params = new HashMap&lt;&gt;();
 * params.put("merchantId", merchantId);
 * notificationCenter.notify("BILL_APPROVED", billId, billNo, recipients, params, channels, null);
 * </pre>
 */
public interface NotificationCenter {

    /**
     * 发送通知（使用模板默认渠道）
     *
     * @param templateKey 模板标识
     * @param bizId      业务ID
     * @param bizNo      业务编号
     * @param recipients 收件人类型列表（ASSIGNEE / INITIATOR / ROLES / USERS / MERCHANT 等）；null 表示使用模板默认角色
     * @param recipientParams 收件人扩展参数（roleKeys、userIds、merchantId 等）
     * @param channels   渠道列表（IN_APP / MINI_APP）；null 表示使用模板默认渠道
     * @param extraParams 额外占位符替换（如 comment）
     */
    void notify(String templateKey, Long bizId, String bizNo,
                List<String> recipients, Map<String, Object> recipientParams,
                List<String> channels, Map<String, String> extraParams);

    /**
     * 发送通知（使用工作流上下文，自动解析收件人）
     *
     * @param templateKey 模板标识
     * @param context     工作流通知上下文
     * @param recipients  收件人类型列表
     * @param channels    渠道列表
     * @param extraParams 额外占位符替换
     */
    void notifyWithContext(String templateKey, WorkflowNotificationContext context,
                           List<String> recipients, List<String> channels,
                           Map<String, String> extraParams);

    /**
     * 指定收件人发送通知（不走模板角色解析，直接指定 userId 列表）
     *
     * @param templateKey 模板标识
     * @param userIds     收件人ID列表
     * @param bizId       业务ID
     * @param bizNo       业务编号
     * @param channels    渠道列表
     * @param extraParams 额外占位符替换
     */
    void notifyUsers(String templateKey, List<Long> userIds, Long bizId, String bizNo,
                    List<String> channels, Map<String, String> extraParams);

    /**
     * 指定收件人发送通知（带工作流上下文，直接指定 userId 列表）
     *
     * @param templateKey 模板标识
     * @param userIds     收件人ID列表
     * @param context     工作流通知上下文
     * @param channels    渠道列表
     * @param extraParams 额外占位符替换
     */
    void notifyUsersWithContext(String templateKey, List<Long> userIds, WorkflowNotificationContext context,
                               List<String> channels, Map<String, String> extraParams);
}
