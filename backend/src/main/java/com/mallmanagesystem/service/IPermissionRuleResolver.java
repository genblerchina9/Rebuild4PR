package com.mallmanagesystem.service;

import java.util.Map;

/**
 * 权限规则解析器接口
 * 负责解析权限规则并生成具体的SQL过滤条件
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
public interface IPermissionRuleResolver {

    /**
     * 解析权限规则并生成SQL条件
     *
     * @param resourceType 资源类型
     * @param permissionScope 权限范围
     * @param userId 用户ID
     * @param context 上下文参数
     * @return SQL条件语句
     */
    String resolvePermissionRule(String resourceType, Integer permissionScope, Long userId, Map<String, Object> context);

    /**
     * 解析自定义权限范围配置
     *
     * @param customScopeConfig 自定义权限范围配置（JSON格式）
     * @param userId 用户ID
     * @param context 上下文参数
     * @return SQL条件语句
     */
    String resolveCustomScope(String customScopeConfig, Long userId, Map<String, Object> context);

    /**
     * 构建用户上下文参数
     *
     * @param userId 用户ID
     * @return 上下文参数Map
     */
    Map<String, Object> buildUserContext(Long userId);

    /**
     * 获取用户可访问的部门ID列表
     *
     * @param userId 用户ID
     * @param scopeType 权限范围类型
     * @return 部门ID列表
     */
    String getAccessibleDepartmentIds(Long userId, Integer scopeType);

    /**
     * 验证权限规则配置
     *
     * @param resourceType 资源类型
     * @param permissionScope 权限范围
     * @param customScopeConfig 自定义配置
     * @return 验证结果
     */
    RuleValidationResult validateRuleConfig(String resourceType, Integer permissionScope, String customScopeConfig);

    /**
     * 获取支持的资源类型列表
     *
     * @return 资源类型列表
     */
    java.util.Set<String> getSupportedResourceTypes();

    /**
     * 权限规则验证结果类
     */
    class RuleValidationResult {
        private boolean valid;
        private String errorMessage;
        private String suggestion;

        public RuleValidationResult() {}

        public RuleValidationResult(boolean valid, String errorMessage, String suggestion) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.suggestion = suggestion;
        }

        public static RuleValidationResult success() {
            return new RuleValidationResult(true, null, null);
        }

        public static RuleValidationResult failure(String errorMessage) {
            return new RuleValidationResult(false, errorMessage, null);
        }

        public static RuleValidationResult failure(String errorMessage, String suggestion) {
            return new RuleValidationResult(false, errorMessage, suggestion);
        }

        // Getter和Setter方法
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public String getSuggestion() { return suggestion; }
        public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
    }
}