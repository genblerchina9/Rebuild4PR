package com.mallmanagesystem.notification;

import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.entity.WfTask;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 收件人类型解析器
 * <p>
 * 支持7种收件人类型的解析：
 * <ul>
 *   <li>ASSIGNEE      - 当前任务审批人</li>
 *   <li>INITIATOR     - 流程发起人</li>
 *   <li>ROLES         - 指定角色列表</li>
 *   <li>USERS         - 指定用户列表</li>
 *   <li>MERCHANT      - 商户下所有用户</li>
 *   <li>PREV_ASSIGNEES - 上一节点审批人</li>
 *   <li>NEXT_ASSIGNEES - 下一节点审批人</li>
 * </ul>
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecipientResolver {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final WfProcessInstanceMapper processInstanceMapper;
    private final IMerchantAccountService merchantAccountService;

    /**
     * 解析收件人类型列表，得到最终 userId 集合
     *
     * @param toTypes         收件人类型列表（ASSIGNEE / INITIATOR / ROLES / USERS / MERCHANT 等）
     * @param recipientParams 扩展参数（roleKeys、userIds、merchantIdField、creatorUsername 等）
     * @param context        工作流通知上下文（可为 null）
     * @return 去重后的 userId 列表
     */
    public List<Long> resolve(List<String> toTypes, Map<String, Object> recipientParams,
                              WorkflowNotificationContext context) {
        if (toTypes == null || toTypes.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> userIdSet = new HashSet<Long>();

        for (String toType : toTypes) {
            try {
                List<Long> resolved = resolveSingle(toType.trim().toUpperCase(), recipientParams, context);
                if (resolved != null) {
                    userIdSet.addAll(resolved);
                }
            } catch (Exception e) {
                log.warn("解析收件人类型失败, toType={}, error={}", toType, e.getMessage());
            }
        }

        // 特殊处理：creatorUsername（通知创建人）
        if (recipientParams != null && recipientParams.containsKey("creatorUsername")) {
            Object usernameObj = recipientParams.get("creatorUsername");
            if (usernameObj instanceof String) {
                List<Long> creator = resolveByUsername((String) usernameObj);
                userIdSet.addAll(creator);
            }
        }

        return new ArrayList<Long>(userIdSet);
    }

    private List<Long> resolveSingle(String toType, Map<String, Object> recipientParams,
                                      WorkflowNotificationContext context) {
        switch (toType) {
            case "ASSIGNEE":
                return resolveAssignee(context);
            case "INITIATOR":
                return resolveInitiator(context);
            case "ROLES":
                return resolveRoles(recipientParams);
            case "USERS":
                return resolveUsers(recipientParams);
            case "MERCHANT":
                return resolveMerchant(recipientParams, context);
            case "PREV_ASSIGNEES":
                return resolvePrevAssignees(context);
            case "NEXT_ASSIGNEES":
                return resolveNextAssignees(context);
            default:
                log.warn("未知收件人类型: {}", toType);
                return Collections.emptyList();
        }
    }

    // ==================== 各类型解析实现 ====================

    /**
     * ASSIGNEE - 当前任务审批人
     */
    private List<Long> resolveAssignee(WorkflowNotificationContext context) {
        if (context == null || context.getAssigneeId() == null) {
            return Collections.emptyList();
        }
        return Collections.singletonList(context.getAssigneeId());
    }

    /**
     * INITIATOR - 流程发起人
     */
    private List<Long> resolveInitiator(WorkflowNotificationContext context) {
        if (context == null || context.getProcessInstanceId() == null) {
            return Collections.emptyList();
        }
        try {
            WfProcessInstance instance = processInstanceMapper.selectById(context.getProcessInstanceId());
            if (instance != null && instance.getInitiatorId() != null) {
                return Collections.singletonList(instance.getInitiatorId());
            }
        } catch (Exception e) {
            log.warn("查询流程发起人失败, instanceId={}", context.getProcessInstanceId(), e);
        }
        return Collections.emptyList();
    }

    /**
     * 按用户名解析单个用户
     */
    public List<Long> resolveByUsername(String username) {
        if (username == null || username.isEmpty()) {
            return Collections.emptyList();
        }
        try {
            SysUser user = userMapper.selectUserByUsername(username);
            if (user != null) {
                return Collections.singletonList(user.getId());
            }
        } catch (Exception e) {
            log.warn("按用户名解析用户失败, username={}", username, e);
        }
        return Collections.emptyList();
    }

    /**
     * ROLES - 指定角色列表
     * 角色key列表从 recipientParams.roleKeys 获取，格式：["finance_manager", "operation_manager"]
     */
    private List<Long> resolveRoles(Map<String, Object> recipientParams) {
        if (recipientParams == null) {
            return Collections.emptyList();
        }

        Object roleKeysObj = recipientParams.get("roleKeys");
        if (roleKeysObj == null) {
            return Collections.emptyList();
        }

        List<String> roleKeys;
        if (roleKeysObj instanceof List) {
            roleKeys = (List<String>) roleKeysObj;
        } else if (roleKeysObj instanceof String) {
            roleKeys = Arrays.asList(((String) roleKeysObj).split(","));
        } else {
            return Collections.emptyList();
        }

        Set<Long> userIdSet = new HashSet<Long>();
        for (String roleKey : roleKeys) {
            String key = roleKey.trim();
            if (key.isEmpty()) {
                continue;
            }
            try {
                SysRole role = roleMapper.selectRoleByKey(key);
                if (role != null) {
                    List<SysUser> users = userMapper.selectUsersByRoleId(role.getId());
                    if (users != null) {
                        for (SysUser user : users) {
                            userIdSet.add(user.getId());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("解析角色收件人失败, roleKey={}", key, e);
            }
        }
        return new ArrayList<Long>(userIdSet);
    }

    /**
     * USERS - 指定用户ID列表
     * 用户ID列表从 recipientParams.userIds 获取，格式：[123, 456] 或 "123,456"
     */
    @SuppressWarnings("unchecked")
    private List<Long> resolveUsers(Map<String, Object> recipientParams) {
        if (recipientParams == null) {
            return Collections.emptyList();
        }

        Object userIdsObj = recipientParams.get("userIds");
        if (userIdsObj == null) {
            return Collections.emptyList();
        }

        List<Long> userIds = new ArrayList<Long>();
        if (userIdsObj instanceof List) {
            for (Object id : (List<Object>) userIdsObj) {
                if (id instanceof Number) {
                    userIds.add(((Number) id).longValue());
                }
            }
        } else if (userIdsObj instanceof String) {
            String[] parts = ((String) userIdsObj).split(",");
            for (String p : parts) {
                try {
                    userIds.add(Long.parseLong(p.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return userIds;
    }

    /**
     * MERCHANT - 商户下所有用户
     * 商户ID从 recipientParams.merchantId 获取，或从 context.businessId 关联查询
     */
    private List<Long> resolveMerchant(Map<String, Object> recipientParams, WorkflowNotificationContext context) {
        Long merchantId = null;

        // 优先从 recipientParams 获取
        if (recipientParams != null && recipientParams.containsKey("merchantId")) {
            Object merchantIdObj = recipientParams.get("merchantId");
            if (merchantIdObj instanceof Number) {
                merchantId = ((Number) merchantIdObj).longValue();
            }
        }

        // 降级：从 context.businessId 关联查询（由调用方在 context 中传入）
        if (merchantId == null && context != null && context.getMerchantId() != null) {
            merchantId = context.getMerchantId();
        }

        if (merchantId == null) {
            log.debug("无法解析商户ID，MERCHANT 类型收件人返回空");
            return Collections.emptyList();
        }

        try {
            return merchantAccountService.getUserIdsByMerchantId(merchantId);
        } catch (Exception e) {
            log.warn("查询商户用户失败, merchantId={}", merchantId, e);
            return Collections.emptyList();
        }
    }

    /**
     * PREV_ASSIGNEES - 上一节点审批人
     * 目前通过 context.prevAssigneeIds 获取
     */
    private List<Long> resolvePrevAssignees(WorkflowNotificationContext context) {
        if (context == null || context.getPrevAssigneeIds() == null || context.getPrevAssigneeIds().isEmpty()) {
            return Collections.emptyList();
        }
        return context.getPrevAssigneeIds();
    }

    /**
     * NEXT_ASSIGNEES - 下一节点审批人
     * 目前通过 context.nextAssigneeIds 获取
     */
    private List<Long> resolveNextAssignees(WorkflowNotificationContext context) {
        if (context == null || context.getNextAssigneeIds() == null || context.getNextAssigneeIds().isEmpty()) {
            return Collections.emptyList();
        }
        return context.getNextAssigneeIds();
    }
}
