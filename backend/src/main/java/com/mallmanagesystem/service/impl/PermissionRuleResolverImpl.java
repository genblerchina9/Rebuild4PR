package com.mallmanagesystem.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.entity.SysResourceScopeRule;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.mapper.SysResourceScopeRuleMapper;
import com.mallmanagesystem.service.IPermissionRuleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 权限规则解析器实现类
 * 负责解析权限规则并生成具体的SQL过滤条件
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionRuleResolverImpl implements IPermissionRuleResolver {

    private final SysUserMapper userMapper;
    private final SysResourceScopeRuleMapper resourceScopeRuleMapper;
    private final ObjectMapper objectMapper;

    @Override
    public String resolvePermissionRule(String resourceType, Integer permissionScope, Long userId, Map<String, Object> context) {
        try {
            // 1. 获取权限规则
            SysResourceScopeRule rule = resourceScopeRuleMapper.selectHighestPriorityRule(resourceType, permissionScope);
            if (rule == null) {
                log.warn("未找到权限规则: resourceType={}, permissionScope={}", resourceType, permissionScope);
                return "1=0"; // 默认拒绝访问
            }

            // 2. 获取SQL模板
            String sqlTemplate = rule.getSqlConditionTemplate();
            if (!StringUtils.hasText(sqlTemplate)) {
                log.warn("权限规则SQL模板为空: ruleId={}", rule.getId());
                return "1=0";
            }

            // 3. 构建参数上下文
            Map<String, Object> fullContext = buildFullContext(userId, context, rule);

            // 4. 替换模板参数
            String sqlCondition = replaceTemplateParameters(sqlTemplate, fullContext);

            log.debug("解析权限规则: userId={}, resourceType={}, scope={}, sqlCondition={}",
                    userId, resourceType, permissionScope, sqlCondition);

            return sqlCondition;
        } catch (Exception e) {
            log.error("解析权限规则失败: resourceType={}, permissionScope={}, userId={}", resourceType, permissionScope, userId, e);
            return "1=0"; // 出错时默认拒绝访问
        }
    }

    @Override
    public String resolveCustomScope(String customScopeConfig, Long userId, Map<String, Object> context) {
        try {
            if (!StringUtils.hasText(customScopeConfig)) {
                return null;
            }

            // 解析JSON配置
            JsonNode configNode = objectMapper.readTree(customScopeConfig);

            // 提取配置参数
            Map<String, Object> params = new HashMap<>();
            if (configNode.has("deptIds")) {
                JsonNode deptIdsNode = configNode.get("deptIds");
                if (deptIdsNode.isArray()) {
                    List<String> deptIds = new ArrayList<>();
                    for (JsonNode node : deptIdsNode) {
                        deptIds.add(node.asText());
                    }
                    params.put("deptIds", String.join(",", deptIds));
                }
            }

            if (configNode.has("resourceIds")) {
                JsonNode resourceIdsNode = configNode.get("resourceIds");
                if (resourceIdsNode.isArray()) {
                    List<String> resourceIds = new ArrayList<>();
                    for (JsonNode node : resourceIdsNode) {
                        resourceIds.add(node.asText());
                    }
                    params.put("resourceIds", String.join(",", resourceIds));
                }
            }

            if (configNode.has("userIds")) {
                JsonNode userIdsNode = configNode.get("userIds");
                if (userIdsNode.isArray()) {
                    List<String> userIds = new ArrayList<>();
                    for (JsonNode node : userIdsNode) {
                        userIds.add(node.asText());
                    }
                    params.put("userIds", String.join(",", userIds));
                }
            }

            // 构建完整上下文
            Map<String, Object> fullContext = buildFullContext(userId, context, null);
            fullContext.putAll(params);

            // 生成SQL条件
            List<String> conditions = new ArrayList<>();

            if (params.containsKey("deptIds")) {
                conditions.add("dept_id IN (" + params.get("deptIds") + ")");
            }

            if (params.containsKey("resourceIds")) {
                conditions.add("id IN (" + params.get("resourceIds") + ")");
            }

            if (params.containsKey("userIds")) {
                conditions.add("manager_id IN (" + params.get("userIds") + ")");
            }

            return conditions.isEmpty() ? null : String.join(" AND ", conditions);
        } catch (JsonProcessingException e) {
            log.error("解析自定义权限配置失败: customScopeConfig={}, userId={}", customScopeConfig, userId, e);
            return null;
        }
    }

    @Override
    public Map<String, Object> buildUserContext(Long userId) {
        Map<String, Object> context = new HashMap<>();

        try {
            // 获取用户信息
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                context.put("currentUserId", userId);
                context.put("currentUserDeptId", user.getDeptId());
                context.put("currentUserOrgId", user.getOrgId());
                context.put("currentUserOrgPath", user.getOrgPath());
                context.put("currentUserOrgLevel", user.getOrgLevel());
                context.put("currentUserUsername", user.getUsername());
                context.put("currentUserRealname", user.getRealname());
            }

            // 获取用户部门路径
            String deptPath = getUserDepartmentPath(userId);
            if (StringUtils.hasText(deptPath)) {
                context.put("currentUserDeptPath", deptPath);
            }

            // 获取用户可访问的部门ID列表
            String accessibleDeptIds = getAccessibleDepartmentIds(userId, 3); // 默认本部门权限
            if (StringUtils.hasText(accessibleDeptIds)) {
                context.put("accessibleDeptIds", accessibleDeptIds);
            }

        } catch (Exception e) {
            log.error("构建用户上下文失败: userId={}", userId, e);
        }

        return context;
    }

    @Override
    public String getAccessibleDepartmentIds(Long userId, Integer scopeType) {
        try {
            // 这里简化处理，实际应该根据用户权限动态计算
            // 返回用户部门ID
            SysUser user = userMapper.selectById(userId);
            if (user != null && user.getDeptId() != null) {
                return String.valueOf(user.getDeptId());
            }
            return null;
        } catch (Exception e) {
            log.error("获取用户可访问部门ID失败: userId={}, scopeType={}", userId, scopeType, e);
            return null;
        }
    }

    @Override
    public RuleValidationResult validateRuleConfig(String resourceType, Integer permissionScope, String customScopeConfig) {
        try {
            // 验证资源类型
            if (!StringUtils.hasText(resourceType)) {
                return RuleValidationResult.failure("资源类型不能为空");
            }

            // 验证权限范围
            if (permissionScope == null || permissionScope < 1 || permissionScope > 5) {
                return RuleValidationResult.failure("权限范围无效，必须为1-5之间的整数");
            }

            // 验证自定义配置
            if (permissionScope == 2 && !StringUtils.hasText(customScopeConfig)) {
                return RuleValidationResult.failure("自定义权限范围配置不能为空");
            }

            // 验证自定义配置格式
            if (StringUtils.hasText(customScopeConfig)) {
                try {
                    objectMapper.readTree(customScopeConfig);
                } catch (JsonProcessingException e) {
                    return RuleValidationResult.failure("自定义权限范围配置格式无效，必须为有效的JSON格式");
                }
            }

            // 验证权限规则是否存在
            SysResourceScopeRule rule = resourceScopeRuleMapper.selectHighestPriorityRule(resourceType, permissionScope);
            if (rule == null) {
                return RuleValidationResult.failure(
                        String.format("资源类型 %s 的权限范围 %d 没有对应的权限规则", resourceType, permissionScope),
                        "请先配置相应的权限规则"
                );
            }

            return RuleValidationResult.success();
        } catch (Exception e) {
            log.error("验证权限规则配置失败: resourceType={}, permissionScope={}, customScopeConfig={}",
                    resourceType, permissionScope, customScopeConfig, e);
            return RuleValidationResult.failure("权限规则配置验证失败");
        }
    }

    @Override
    public Set<String> getSupportedResourceTypes() {
        try {
            List<SysResourceScopeRule> rules = resourceScopeRuleMapper.selectAllEnabled();
            return rules.stream()
                    .map(SysResourceScopeRule::getResourceType)
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            log.error("获取支持的资源类型失败", e);
            return Collections.emptySet();
        }
    }

    /**
     * 构建完整的上下文参数
     */
    private Map<String, Object> buildFullContext(Long userId, Map<String, Object> baseContext, SysResourceScopeRule rule) {
        Map<String, Object> context = new HashMap<>();

        // 添加用户上下文
        Map<String, Object> userContext = buildUserContext(userId);
        context.putAll(userContext);

        // 添加基础上下文
        if (baseContext != null) {
            context.putAll(baseContext);
        }

        // 添加规则相关参数
        if (rule != null) {
            context.put("ruleName", rule.getRuleName());
            context.put("ruleExpression", rule.getScopeExpression());
            context.put("rulePriority", rule.getPriority());
        }

        return context;
    }

    /**
     * 替换模板参数
     */
    private String replaceTemplateParameters(String template, Map<String, Object> params) {
        String result = template;
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String placeholder = "#{" + entry.getKey() + "}";
            if (result.contains(placeholder)) {
                result = result.replace(placeholder, String.valueOf(entry.getValue()));
            }
        }
        return result;
    }

    /**
     * 获取用户部门路径
     */
    private String getUserDepartmentPath(Long userId) {
        try {
            // 这里简化处理，实际应该从组织架构表获取完整路径
            SysUser user = userMapper.selectById(userId);
            if (user != null && user.getOrgPath() != null) {
                return user.getOrgPath();
            }
            return null;
        } catch (Exception e) {
            log.error("获取用户部门路径失败: userId={}", userId, e);
            return null;
        }
    }
}