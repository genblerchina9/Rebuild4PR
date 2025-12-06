package com.mallmanagesystem.service;

import com.mallmanagesystem.entity.SysPermissionMatrix;
import com.mallmanagesystem.entity.SysResourceScopeRule;
import com.mallmanagesystem.entity.SysUserResourcePermission;
import com.mallmanagesystem.entity.SysRoleResourcePermission;

import java.util.List;

/**
 * 权限矩阵管理服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
public interface IPermissionMatrixService {

    /**
     * 获取用户的权限矩阵配置
     *
     * @param userId 用户ID
     * @return 权限矩阵配置列表
     */
    List<SysPermissionMatrix> getUserPermissionMatrix(Long userId);

    /**
     * 获取角色的权限矩阵配置
     *
     * @param roleId 角色ID
     * @return 权限矩阵配置列表
     */
    List<SysPermissionMatrix> getRolePermissionMatrix(Long roleId);

    /**
     * 为用户配置权限矩阵
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param permissionScope 权限范围
     * @param customScopeConfig 自定义权限范围配置
     * @param description 描述
     * @return 是否配置成功
     */
    boolean configureUserPermission(Long userId, String resourceType, String operationType,
                                  Integer permissionScope, String customScopeConfig, String description);

    /**
     * 为角色配置权限矩阵
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param permissionScope 权限范围
     * @param customScopeConfig 自定义权限范围配置
     * @param description 描述
     * @return 是否配置成功
     */
    boolean configureRolePermission(Long roleId, String resourceType, String operationType,
                                  Integer permissionScope, String customScopeConfig, String description);

    /**
     * 批量配置用户权限矩阵
     *
     * @param userId 用户ID
     * @param permissionConfigs 权限配置列表
     * @return 是否配置成功
     */
    boolean batchConfigureUserPermissions(Long userId, List<PermissionMatrixConfig> permissionConfigs);

    /**
     * 批量配置角色权限矩阵
     *
     * @param roleId 角色ID
     * @param permissionConfigs 权限配置列表
     * @return 是否配置成功
     */
    boolean batchConfigureRolePermissions(Long roleId, List<PermissionMatrixConfig> permissionConfigs);

    /**
     * 删除用户权限配置
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 是否删除成功
     */
    boolean removeUserPermission(Long userId, String resourceType, String operationType);

    /**
     * 删除角色权限配置
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 是否删除成功
     */
    boolean removeRolePermission(Long roleId, String resourceType, String operationType);

    /**
     * 获取支持的资源类型
     *
     * @return 资源类型列表
     */
    List<String> getSupportedResourceTypes();

    /**
     * 获取支持的操作类型
     *
     * @param resourceType 资源类型
     * @return 操作类型列表
     */
    List<String> getSupportedOperationTypes(String resourceType);

    /**
     * 获取支持的权限范围类型
     *
     * @param resourceType 资源类型
     * @return 权限范围类型列表
     */
    List<Integer> getSupportedPermissionScopes(String resourceType);

    /**
     * 验证权限配置是否有效
     *
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param permissionScope 权限范围
     * @param customScopeConfig 自定义权限范围配置
     * @return 验证结果
     */
    IPermissionRuleResolver.RuleValidationResult validatePermissionConfig(String resourceType, String operationType,
                                               Integer permissionScope, String customScopeConfig);

    /**
     * 复制角色权限到用户
     *
     * @param roleId 角色ID
     * @param userId 用户ID
     * @return 是否复制成功
     */
    boolean copyRolePermissionsToUser(Long roleId, Long userId);

    /**
     * 获取权限矩阵配置详情
     *
     * @param subjectType 主体类型
     * @param subjectId 主体ID
     * @return 权限矩阵配置详情
     */
    PermissionMatrixDetail getPermissionMatrixDetail(String subjectType, Long subjectId);

    /**
     * 权限矩阵配置内嵌类
     */
    class PermissionMatrixConfig {
        private String resourceType;
        private String operationType;
        private Integer permissionScope;
        private String customScopeConfig;
        private String description;

        // 构造函数、getter和setter方法
        public PermissionMatrixConfig() {}

        public PermissionMatrixConfig(String resourceType, String operationType, Integer permissionScope,
                                    String customScopeConfig, String description) {
            this.resourceType = resourceType;
            this.operationType = operationType;
            this.permissionScope = permissionScope;
            this.customScopeConfig = customScopeConfig;
            this.description = description;
        }

        // getter和setter方法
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
    }

    /**
     * 权限矩阵配置详情
     */
    class PermissionMatrixDetail {
        private String subjectType;
        private Long subjectId;
        private String subjectName;
        private List<SysPermissionMatrix> permissions;
        private List<SysUserResourcePermission> resourcePermissions;
        private List<SysRoleResourcePermission> roleResourcePermissions;

        // 构造函数、getter和setter方法
        public PermissionMatrixDetail() {}

        public PermissionMatrixDetail(String subjectType, Long subjectId, String subjectName,
                                    List<SysPermissionMatrix> permissions) {
            this.subjectType = subjectType;
            this.subjectId = subjectId;
            this.subjectName = subjectName;
            this.permissions = permissions;
        }

        // getter和setter方法
        public String getSubjectType() { return subjectType; }
        public void setSubjectType(String subjectType) { this.subjectType = subjectType; }

        public Long getSubjectId() { return subjectId; }
        public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

        public String getSubjectName() { return subjectName; }
        public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

        public List<SysPermissionMatrix> getPermissions() { return permissions; }
        public void setPermissions(List<SysPermissionMatrix> permissions) { this.permissions = permissions; }

        public List<SysUserResourcePermission> getResourcePermissions() { return resourcePermissions; }
        public void setResourcePermissions(List<SysUserResourcePermission> resourcePermissions) { this.resourcePermissions = resourcePermissions; }

        public List<SysRoleResourcePermission> getRoleResourcePermissions() { return roleResourcePermissions; }
        public void setRoleResourcePermissions(List<SysRoleResourcePermission> roleResourcePermissions) { this.roleResourcePermissions = roleResourcePermissions; }
    }
}