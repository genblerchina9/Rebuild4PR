package com.mallmanagesystem.service;

import java.util.List;
import java.util.Set;

/**
 * 权限引擎核心接口
 * 提供统一的权限检查服务，支持矩阵式权限管理
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
public interface IPermissionEngine {

    /**
     * 检查用户对特定资源类型和操作的权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 是否有权限
     */
    boolean hasPermission(Long userId, String resourceType, String operationType);

    /**
     * 检查用户对特定资源实例的权限
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param resourceId 资源ID
     * @param operationType 操作类型
     * @return 是否有权限
     */
    boolean hasResourcePermission(Long userId, String resourceType, Long resourceId, String operationType);

    /**
     * 获取用户可访问的资源ID列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 可访问的资源ID列表
     */
    List<Long> getAccessibleResourceIds(Long userId, String resourceType, String operationType);

    /**
     * 获取用户可访问的资源ID列表（支持自定义权限范围）
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param customScopeConfig 自定义权限范围配置
     * @return 可访问的资源ID列表
     */
    List<Long> getAccessibleResourceIds(Long userId, String resourceType, String operationType, String customScopeConfig);

    /**
     * 获取用户的权限矩阵配置
     *
     * @param userId 用户ID
     * @return 用户权限矩阵配置列表
     */
    List<PermissionMatrixConfig> getUserPermissionMatrix(Long userId);

    /**
     * 获取角色的权限矩阵配置
     *
     * @param roleId 角色ID
     * @return 角色权限矩阵配置列表
     */
    List<PermissionMatrixConfig> getRolePermissionMatrix(Long roleId);

    /**
     * 获取用户的所有权限范围（包括用户个人权限和角色权限）
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 权限范围列表
     */
    Set<Integer> getUserPermissionScopes(Long userId, String resourceType, String operationType);

    /**
     * 生成权限过滤的SQL条件
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param tableAlias 表别名
     * @return SQL条件语句
     */
    String generatePermissionSqlCondition(Long userId, String resourceType, String operationType, String tableAlias);

    /**
     * 刷新用户权限缓存
     *
     * @param userId 用户ID
     */
    void refreshUserPermissionCache(Long userId);

    /**
     * 清空权限缓存
     */
    void clearPermissionCache();

    /**
     * 权限矩阵配置信息类
     */
    class PermissionMatrixConfig {
        private String subjectType;
        private Long subjectId;
        private String resourceType;
        private String operationType;
        private Integer permissionScope;
        private String customScopeConfig;
        private String description;

        // 构造函数、getter和setter方法
        public PermissionMatrixConfig() {}

        public PermissionMatrixConfig(String subjectType, Long subjectId, String resourceType,
                                     String operationType, Integer permissionScope, String customScopeConfig, String description) {
            this.subjectType = subjectType;
            this.subjectId = subjectId;
            this.resourceType = resourceType;
            this.operationType = operationType;
            this.permissionScope = permissionScope;
            this.customScopeConfig = customScopeConfig;
            this.description = description;
        }

        // Getter和Setter方法
        public String getSubjectType() { return subjectType; }
        public void setSubjectType(String subjectType) { this.subjectType = subjectType; }
        public Long getSubjectId() { return subjectId; }
        public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }
        public String getOperationType() { return operationType; }
        public void setOperationType(String operationType) { this.operationType = operationType; }
        public Integer getPermissionScope() { return permissionScope; }
        public void setPermissionScope(Integer permissionScope) { this.permissionScope = permissionScope; }
        public String getCustomScopeConfig() { return customScopeConfig; }
        public void setCustomScopeConfig(String customScopeConfig) { this.customScopeConfig = customScopeConfig; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        @Override
        public String toString() {
            return String.format("PermissionMatrixConfig{subjectType='%s', subjectId=%d, resourceType='%s', operationType='%s', permissionScope=%d}",
                    subjectType, subjectId, resourceType, operationType, permissionScope);
        }
    }
}