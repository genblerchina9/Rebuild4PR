package com.mallmanagesystem.service;

import java.util.List;
import java.util.Map;

/**
 * 权限配置管理器接口
 * 负责权限规则的动态配置和管理
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
public interface IPermissionConfigManager {

    /**
     * 创建自定义权限规则
     *
     * @param ruleConfig 权限规则配置
     * @return 是否创建成功
     */
    boolean createCustomPermissionRule(PermissionRuleConfig ruleConfig);

    /**
     * 更新自定义权限规则
     *
     * @param ruleId 规则ID
     * @param ruleConfig 权限规则配置
     * @return 是否更新成功
     */
    boolean updateCustomPermissionRule(Long ruleId, PermissionRuleConfig ruleConfig);

    /**
     * 删除自定义权限规则
     *
     * @param ruleId 规则ID
     * @return 是否删除成功
     */
    boolean deleteCustomPermissionRule(Long ruleId);

    /**
     * 获取权限规则详情
     *
     * @param ruleId 规则ID
     * @return 权限规则详情
     */
    PermissionRuleDetail getPermissionRuleDetail(Long ruleId);

    /**
     * 查询权限规则列表
     *
     * @param queryParams 查询参数
     * @return 权限规则列表
     */
    List<PermissionRuleDetail> queryPermissionRules(PermissionRuleQueryParams queryParams);

    /**
     * 获取资源类型的所有权限规则
     *
     * @param resourceType 资源类型
     * @return 权限规则列表
     */
    List<PermissionRuleDetail> getResourceTypeRules(String resourceType);

    /**
     * 获取自定义权限规则模板
     *
     * @param resourceType 资源类型
     * @param scopeType 权限范围类型
     * @return 权限规则模板
     */
    PermissionRuleTemplate getPermissionRuleTemplate(String resourceType, Integer scopeType);

    /**
     * 验证权限规则配置
     *
     * @param ruleConfig 权限规则配置
     * @return 验证结果
     */
    PermissionRuleValidationResult validatePermissionRule(PermissionRuleConfig ruleConfig);

    /**
     * 生成权限规则的SQL条件模板
     *
     * @param ruleConfig 权限规则配置
     * @return SQL条件模板
     */
    String generateSqlTemplate(PermissionRuleConfig ruleConfig);

    /**
     * 测试权限规则
     *
     * @param ruleConfig 权限规则配置
     * @param testContext 测试上下文
     * @return 测试结果
     */
    PermissionRuleTestResult testPermissionRule(PermissionRuleConfig ruleConfig, Map<String, Object> testContext);

    /**
     * 复制权限规则
     *
     * @param sourceRuleId 源规则ID
     * @param targetResourceType 目标资源类型
     * @param targetScopeType 目标权限范围类型
     * @return 新创建的规则ID
     */
    Long copyPermissionRule(Long sourceRuleId, String targetResourceType, Integer targetScopeType);

    /**
     * 批量导入权限规则
     *
     * @param ruleConfigs 权限规则配置列表
     * @return 导入结果
     */
    PermissionRuleImportResult batchImportPermissionRules(List<PermissionRuleConfig> ruleConfigs);

    /**
     * 导出权限规则
     *
     * @param queryParams 查询参数
     * @return 导出数据
     */
    List<PermissionRuleConfig> exportPermissionRules(PermissionRuleQueryParams queryParams);

    /**
     * 获取权限规则使用统计
     *
     * @param ruleId 规则ID
     * @return 使用统计
     */
    PermissionRuleUsageStats getRuleUsageStats(Long ruleId);

    /**
     * 激活/停用权限规则
     *
     * @param ruleId 规则ID
     * @param status 状态（1-启用，0-停用）
     * @return 是否操作成功
     */
    boolean toggleRuleStatus(Long ruleId, Integer status);

    /**
     * 权限规则配置
     */
    class PermissionRuleConfig {
        private Long id;
        private String resourceType;
        private Integer scopeType;
        private String ruleName;
        private String scopeExpression;
        private String sqlConditionTemplate;
        private Map<String, Object> conditionParams;
        private Integer priority;
        private String description;
        private Integer status;

        // 构造函数、getter和setter方法
        public PermissionRuleConfig() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }

        public Integer getScopeType() { return scopeType; }
        public void setScopeType(Integer scopeType) { this.scopeType = scopeType; }

        public String getRuleName() { return ruleName; }
        public void setRuleName(String ruleName) { this.ruleName = ruleName; }

        public String getScopeExpression() { return scopeExpression; }
        public void setScopeExpression(String scopeExpression) { this.scopeExpression = scopeExpression; }

        public String getSqlConditionTemplate() { return sqlConditionTemplate; }
        public void setSqlConditionTemplate(String sqlConditionTemplate) { this.sqlConditionTemplate = sqlConditionTemplate; }

        public Map<String, Object> getConditionParams() { return conditionParams; }
        public void setConditionParams(Map<String, Object> conditionParams) { this.conditionParams = conditionParams; }

        public Integer getPriority() { return priority; }
        public void setPriority(Integer priority) { this.priority = priority; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public Integer getStatus() { return status; }
        public void setStatus(Integer status) { this.status = status; }
    }

    /**
     * 权限规则详情
     */
    class PermissionRuleDetail extends PermissionRuleConfig {
        private Boolean isSystemRule;
        private String createBy;
        private String createTime;
        private String updateBy;
        private String updateTime;
        private Integer usageCount;

        // getter和setter方法
        public Boolean getIsSystemRule() { return isSystemRule; }
        public void setIsSystemRule(Boolean isSystemRule) { this.isSystemRule = isSystemRule; }

        public String getCreateBy() { return createBy; }
        public void setCreateBy(String createBy) { this.createBy = createBy; }

        public String getCreateTime() { return createTime; }
        public void setCreateTime(String createTime) { this.createTime = createTime; }

        public String getUpdateBy() { return updateBy; }
        public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }

        public String getUpdateTime() { return updateTime; }
        public void setUpdateTime(String updateTime) { this.updateTime = updateTime; }

        public Integer getUsageCount() { return usageCount; }
        public void setUsageCount(Integer usageCount) { this.usageCount = usageCount; }
    }

    /**
     * 权限规则查询参数
     */
    class PermissionRuleQueryParams {
        private String resourceType;
        private Integer scopeType;
        private String ruleName;
        private Boolean isSystemRule;
        private Integer status;
        private Integer pageNum = 1;
        private Integer pageSize = 20;
        private String sortBy = "createTime";
        private String sortOrder = "DESC";

        // getter和setter方法
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }

        public Integer getScopeType() { return scopeType; }
        public void setScopeType(Integer scopeType) { this.scopeType = scopeType; }

        public String getRuleName() { return ruleName; }
        public void setRuleName(String ruleName) { this.ruleName = ruleName; }

        public Boolean getIsSystemRule() { return isSystemRule; }
        public void setIsSystemRule(Boolean isSystemRule) { this.isSystemRule = isSystemRule; }

        public Integer getStatus() { return status; }
        public void setStatus(Integer status) { this.status = status; }

        public Integer getPageNum() { return pageNum; }
        public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }

        public Integer getPageSize() { return pageSize; }
        public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

        public String getSortBy() { return sortBy; }
        public void setSortBy(String sortBy) { this.sortBy = sortBy; }

        public String getSortOrder() { return sortOrder; }
        public void setSortOrder(String sortOrder) { this.sortOrder = sortOrder; }
    }

    /**
     * 权限规则模板
     */
    class PermissionRuleTemplate {
        private String resourceType;
        private Integer scopeType;
        private String templateName;
        private String description;
        private List<TemplateField> fields;
        private String exampleSqlTemplate;

        // getter和setter方法
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }

        public Integer getScopeType() { return scopeType; }
        public void setScopeType(Integer scopeType) { this.scopeType = scopeType; }

        public String getTemplateName() { return templateName; }
        public void setTemplateName(String templateName) { this.templateName = templateName; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public List<TemplateField> getFields() { return fields; }
        public void setFields(List<TemplateField> fields) { this.fields = fields; }

        public String getExampleSqlTemplate() { return exampleSqlTemplate; }
        public void setExampleSqlTemplate(String exampleSqlTemplate) { this.exampleSqlTemplate = exampleSqlTemplate; }

        public static class TemplateField {
            private String fieldName;
            private String fieldType;
            private String fieldLabel;
            private boolean required;
            private String defaultValue;
            private String description;

            // getter和setter方法
            public String getFieldName() { return fieldName; }
            public void setFieldName(String fieldName) { this.fieldName = fieldName; }

            public String getFieldType() { return fieldType; }
            public void setFieldType(String fieldType) { this.fieldType = fieldType; }

            public String getFieldLabel() { return fieldLabel; }
            public void setFieldLabel(String fieldLabel) { this.fieldLabel = fieldLabel; }

            public boolean isRequired() { return required; }
            public void setRequired(boolean required) { this.required = required; }

            public String getDefaultValue() { return defaultValue; }
            public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

            public String getDescription() { return description; }
            public void setDescription(String description) { this.description = description; }
        }
    }

    /**
     * 权限规则验证结果
     */
    class PermissionRuleValidationResult {
        private boolean valid;
        private String errorMessage;
        private String suggestion;
        private List<String> warnings;

        public PermissionRuleValidationResult(boolean valid) {
            this.valid = valid;
            this.warnings = new java.util.ArrayList<>();
        }

        public static PermissionRuleValidationResult success() {
            return new PermissionRuleValidationResult(true);
        }

        public static PermissionRuleValidationResult failure(String errorMessage) {
            return new PermissionRuleValidationResult(false).setErrorMessage(errorMessage);
        }

        public static PermissionRuleValidationResult failure(String errorMessage, String suggestion) {
            return new PermissionRuleValidationResult(false).setErrorMessage(errorMessage).setSuggestion(suggestion);
        }

        // getter和setter方法
        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }

        public String getErrorMessage() { return errorMessage; }
        public PermissionRuleValidationResult setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; return this; }

        public String getSuggestion() { return suggestion; }
        public PermissionRuleValidationResult setSuggestion(String suggestion) { this.suggestion = suggestion; return this; }

        public List<String> getWarnings() { return warnings; }
        public void setWarnings(List<String> warnings) { this.warnings = warnings; }

        public PermissionRuleValidationResult addWarning(String warning) {
            this.warnings.add(warning);
            return this;
        }
    }

    /**
     * 权限规则测试结果
     */
    class PermissionRuleTestResult {
        private boolean success;
        private String generatedSql;
        private String errorMessage;
        private Map<String, Object> testContext;
        private long executionTimeMs;

        // getter和setter方法
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public String getGeneratedSql() { return generatedSql; }
        public void setGeneratedSql(String generatedSql) { this.generatedSql = generatedSql; }

        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

        public Map<String, Object> getTestContext() { return testContext; }
        public void setTestContext(Map<String, Object> testContext) { this.testContext = testContext; }

        public long getExecutionTimeMs() { return executionTimeMs; }
        public void setExecutionTimeMs(long executionTimeMs) { this.executionTimeMs = executionTimeMs; }
    }

    /**
     * 权限规则导入结果
     */
    class PermissionRuleImportResult {
        private int totalCount;
        private int successCount;
        private int failureCount;
        private List<ImportError> errors;

        public PermissionRuleImportResult() {
            this.errors = new java.util.ArrayList<>();
        }

        // getter和setter方法
        public int getTotalCount() { return totalCount; }
        public void setTotalCount(int totalCount) { this.totalCount = totalCount; }

        public int getSuccessCount() { return successCount; }
        public void setSuccessCount(int successCount) { this.successCount = successCount; }

        public int getFailureCount() { return failureCount; }
        public void setFailureCount(int failureCount) { this.failureCount = failureCount; }

        public List<ImportError> getErrors() { return errors; }
        public void setErrors(List<ImportError> errors) { this.errors = errors; }

        public void addError(int lineNumber, String errorMessage) {
            this.errors.add(new ImportError(lineNumber, errorMessage));
        }

        public static class ImportError {
            private int lineNumber;
            private String errorMessage;

            public ImportError(int lineNumber, String errorMessage) {
                this.lineNumber = lineNumber;
                this.errorMessage = errorMessage;
            }

            // getter和setter方法
            public int getLineNumber() { return lineNumber; }
            public void setLineNumber(int lineNumber) { this.lineNumber = lineNumber; }

            public String getErrorMessage() { return errorMessage; }
            public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        }
    }

    /**
     * 权限规则使用统计
     */
    class PermissionRuleUsageStats {
        private Long ruleId;
        private String ruleName;
        private Long userCount;
        private Long roleCount;
        private Long permissionMatrixCount;
        private Long lastUsedTime;
        private Map<String, Long> usageByResourceType;

        // getter和setter方法
        public Long getRuleId() { return ruleId; }
        public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

        public String getRuleName() { return ruleName; }
        public void setRuleName(String ruleName) { this.ruleName = ruleName; }

        public Long getUserCount() { return userCount; }
        public void setUserCount(Long userCount) { this.userCount = userCount; }

        public Long getRoleCount() { return roleCount; }
        public void setRoleCount(Long roleCount) { this.roleCount = roleCount; }

        public Long getPermissionMatrixCount() { return permissionMatrixCount; }
        public void setPermissionMatrixCount(Long permissionMatrixCount) { this.permissionMatrixCount = permissionMatrixCount; }

        public Long getLastUsedTime() { return lastUsedTime; }
        public void setLastUsedTime(Long lastUsedTime) { this.lastUsedTime = lastUsedTime; }

        public Map<String, Long> getUsageByResourceType() { return usageByResourceType; }
        public void setUsageByResourceType(Map<String, Long> usageByResourceType) { this.usageByResourceType = usageByResourceType; }
    }
}