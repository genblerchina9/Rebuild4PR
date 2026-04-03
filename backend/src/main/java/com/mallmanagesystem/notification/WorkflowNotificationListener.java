package com.mallmanagesystem.notification;

import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.workflow.entity.WfProcessNotificationConfig;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.event.ProcessCompletedEvent;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import com.mallmanagesystem.workflow.service.IProcessNotificationConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.*;

/**
 * 工作流通知监听器
 * <p>
 * 监听工作流流程完成事件，自动按 businessType 查找通知模板并发送通知。
 * 流程完成（通过/驳回）：自动拼接 "{BUSINESS_TYPE}_APPROVED" 或 "{BUSINESS_TYPE}_REJECTED" 模板Key。
 * 新业务接入工作流审批时，只需在 {@link NotificationTemplateRegistry} 中注册
 * "{BUSINESS_TYPE}_APPROVED" 和 "{BUSINESS_TYPE}_REJECTED" 模板，通知会自动触发。
 * </p>
 * <p>
 * 支持流程级通知配置：
 * - 通知申请人（notifyCreator）
 * - 通知上一步审批人（notifyPrevApprover）
 * - 驳回原因（comment）通过 extraReplacements 传递到模板
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowNotificationListener {

    private final NotificationHelper notificationHelper;
    private final NotificationTemplateRegistry registry;
    private final IProcessNotificationConfigService processNotificationConfigService;
    private final WfProcessInstanceMapper processInstanceMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;

    /**
     * 工作流审批完成 → 自动查找模板 → 发送通知
     * <p>
     * 使用 @TransactionalEventListener(phase = AFTER_COMMIT) 确保在事务提交后才处理事件，
     * 避免异步线程在事务提交前查询数据库导致数据不可见。
     * </p>
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onProcessCompleted(ProcessCompletedEvent event) {
        String suffix = event.isApproved() ? "_APPROVED" : "_REJECTED";
        String templateKey = event.getBusinessType() + suffix;
        log.info(">>> [DEBUG] WorkflowNotificationListener 收到流程完成事件: template={}, bizId={}, bizType={}, result={}, initiatorId={}, thread={}",
                templateKey, event.getBusinessId(), event.getBusinessType(), event.getResult(),
                event.getVariables() != null ? event.getVariables().get("initiatorId") : "null",
                Thread.currentThread().getName());

        // 检查模板是否存在，不存在时尝试父类型回退
        // 例如: JOINT_CONTRACT_NEW_REJECTED → JOINT_CONTRACT_REJECTED
        if (registry.getTemplate(templateKey) == null) {
            String parentType = resolveParentType(event.getBusinessType());
            if (parentType != null) {
                String parentTemplateKey = parentType + suffix;
                if (registry.getTemplate(parentTemplateKey) != null) {
                    log.info("工作流通知模板回退: {} → {}", templateKey, parentTemplateKey);
                    templateKey = parentTemplateKey;
                } else {
                    log.debug("工作流通知模板未注册: {} (含父类型回退 {}), 跳过通知", templateKey, parentTemplateKey);
                    return;
                }
            } else {
                log.debug("工作流通知模板未注册: {}, 跳过通知", templateKey);
                return;
            }
        }

        try {
            // 获取流程实例信息
            WfProcessInstance instance = processInstanceMapper.selectById(event.getProcessInstanceId());
            if (instance == null) {
                log.warn("流程实例不存在: processInstanceId={}", event.getProcessInstanceId());
                return;
            }

            // 获取流程级通知配置
            WfProcessNotificationConfig processConfig = processNotificationConfigService
                    .getByProcessDefinitionId(instance.getProcessDefinitionId());

            // 构建额外占位符替换（用于传递驳回原因等）
            Map<String, String> extraReplacements = new HashMap<String, String>();
            if (event.getComment() != null && !event.getComment().isEmpty()) {
                extraReplacements.put("comment", event.getComment());
            }

            // 解析收件人列表
            List<Long> recipientUserIds = resolveRecipients(instance, processConfig, event);

            if (recipientUserIds.isEmpty()) {
                log.info("工作流通知无收件人: template={}, bizId={}", templateKey, event.getBusinessId());
                return;
            }

            // 发送通知（带驳回原因）
            if (!extraReplacements.isEmpty()) {
                notificationHelper.notifyUsers(templateKey, recipientUserIds, event.getBusinessId(),
                        event.getBusinessTitle(), extraReplacements);
            } else {
                notificationHelper.notifyUsers(templateKey, recipientUserIds, event.getBusinessId(),
                        event.getBusinessTitle());
            }

            log.info("工作流通知已发送: template={}, bizId={}, result={}, recipientCount={}",
                    templateKey, event.getBusinessId(), event.getResult(), recipientUserIds.size());
        } catch (Exception e) {
            log.error("工作流通知发送失败: template={}, bizId={}", templateKey, event.getBusinessId(), e);
        }
    }

    /**
     * 解析通知收件人
     */
    private List<Long> resolveRecipients(WfProcessInstance instance, WfProcessNotificationConfig processConfig,
                                         ProcessCompletedEvent event) {
        Set<Long> userIdSet = new HashSet<Long>();

        // 1. 通知申请人
        boolean shouldNotifyCreator = true;
        if (processConfig != null && processConfig.getNotifyCreator() != null) {
            shouldNotifyCreator = processConfig.getNotifyCreator();
        }
        if (shouldNotifyCreator && instance.getInitiatorId() != null) {
            userIdSet.add(instance.getInitiatorId());
        }

        // 2. 通知上一步审批人（通过流程变量获取）
        boolean shouldNotifyPrevApprover = false;
        if (processConfig != null && processConfig.getNotifyPrevApprover() != null) {
            shouldNotifyPrevApprover = processConfig.getNotifyPrevApprover();
        }
        if (shouldNotifyPrevApprover && event.getVariables() != null) {
            Object prevAssigneeId = event.getVariables().get("prevAssigneeId");
            if (prevAssigneeId != null) {
                if (prevAssigneeId instanceof Long) {
                    userIdSet.add((Long) prevAssigneeId);
                } else if (prevAssigneeId instanceof Integer) {
                    userIdSet.add(((Integer) prevAssigneeId).longValue());
                } else if (prevAssigneeId instanceof String) {
                    try {
                        userIdSet.add(Long.parseLong((String) prevAssigneeId));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        // 3. 通知配置的角色（支持 merchant 特殊值）
        if (processConfig != null && processConfig.getNotifyRoles() != null
                && !processConfig.getNotifyRoles().isEmpty()) {
            String[] roleKeys = processConfig.getNotifyRoles().split(",");
            for (String roleKey : roleKeys) {
                roleKey = roleKey.trim();
                if (!roleKey.isEmpty()) {
                    try {
                        // 特殊处理：merchant 表示通知关联商户用户
                        if ("merchant".equalsIgnoreCase(roleKey)) {
                            if (instance.getMerchantId() != null) {
                                List<SysUser> merchantUsers = userMapper.selectUsersByMerchantId(instance.getMerchantId());
                                if (merchantUsers != null) {
                                    for (SysUser user : merchantUsers) {
                                        userIdSet.add(user.getId());
                                    }
                                    log.debug("通知关联商户用户: merchantId={}, userCount={}", instance.getMerchantId(), merchantUsers.size());
                                }
                            }
                        } else {
                            // 正常角色解析
                            SysRole role = roleMapper.selectRoleByKey(roleKey);
                            if (role != null) {
                                List<SysUser> users = userMapper.selectUsersByRoleId(role.getId());
                                if (users != null) {
                                    for (SysUser user : users) {
                                        userIdSet.add(user.getId());
                                    }
                                }
                            }
                        }
                    } catch (Exception e) {
                        log.warn("解析角色收件人失败, roleKey={}", roleKey, e);
                    }
                }
            }
        }

        return new ArrayList<Long>(userIdSet);
    }

    /**
     * 解析父类型（去掉子类型后缀）
     * 例如: JOINT_CONTRACT_NEW → JOINT_CONTRACT, CONTRACT_TERMINATION_NEW → CONTRACT_TERMINATION
     */
    private String resolveParentType(String businessType) {
        if (businessType == null) return null;
        // 子类型后缀列表
        String[] suffixes = {"_NEW", "_RENEW", "_CHANGE", "_TERMINATION"};
        for (String suffix : suffixes) {
            if (businessType.endsWith(suffix)) {
                return businessType.substring(0, businessType.length() - suffix.length());
            }
        }
        return null;
    }
}
