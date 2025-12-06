package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.*;
import com.mallmanagesystem.mapper.*;
import com.mallmanagesystem.service.IPermissionMatrixService;
import com.mallmanagesystem.service.IPermissionRuleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 权限矩阵管理服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionMatrixServiceImpl implements IPermissionMatrixService {

    private final SysPermissionMatrixMapper permissionMatrixMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysResourceScopeRuleMapper resourceScopeRuleMapper;
    private final SysUserResourcePermissionMapper userResourcePermissionMapper;
    private final SysRoleResourcePermissionMapper roleResourcePermissionMapper;
    private final IPermissionRuleResolver permissionRuleResolver;

    @Override
    @Cacheable(value = "permission:matrix:user", key = "#userId")
    public List<SysPermissionMatrix> getUserPermissionMatrix(Long userId) {
        try {
            return permissionMatrixMapper.selectByUserId(userId);
        } catch (Exception e) {
            log.error("获取用户权限矩阵失败: userId={}", userId, e);
            return Collections.emptyList();
        }
    }

    @Override
    @Cacheable(value = "permission:matrix:role", key = "#roleId")
    public List<SysPermissionMatrix> getRolePermissionMatrix(Long roleId) {
        try {
            return permissionMatrixMapper.selectByRoleId(roleId);
        } catch (Exception e) {
            log.error("获取角色权限矩阵失败: roleId={}", roleId, e);
            return Collections.emptyList();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"permission:matrix:user", "permission:*"}, key = "#userId")
    public boolean configureUserPermission(Long userId, String resourceType, String operationType,
                                         Integer permissionScope, String customScopeConfig, String description) {
        try {
            // 验证权限配置
            IPermissionRuleResolver.RuleValidationResult validationResult = validatePermissionConfig(
                    resourceType, operationType, permissionScope, customScopeConfig);
            if (!validationResult.isValid()) {
                log.warn("用户权限配置验证失败: userId={}, resourceType={}, operationType={}, error={}",
                        userId, resourceType, operationType, validationResult.getErrorMessage());
                return false;
            }

            // 检查是否已存在配置
            int exists = permissionMatrixMapper.checkPermissionExists(
                    "USER", userId, resourceType, operationType);
            if (exists > 0) {
                // 更新现有配置
                SysPermissionMatrix existing = new SysPermissionMatrix();
                existing.setSubjectType("USER");
                existing.setSubjectId(userId);
                existing.setResourceType(resourceType);
                existing.setOperationType(operationType);
                existing.setPermissionScope(permissionScope);
                existing.setCustomScopeConfig(customScopeConfig);
                existing.setDescription(description);
                existing.setStatus(1);
                existing.setUpdateTime(LocalDateTime.now());

                return permissionMatrixMapper.updateById(existing) > 0;
            } else {
                // 创建新配置
                SysPermissionMatrix permission = new SysPermissionMatrix();
                permission.setSubjectType("USER");
                permission.setSubjectId(userId);
                permission.setResourceType(resourceType);
                permission.setOperationType(operationType);
                permission.setPermissionScope(permissionScope);
                permission.setCustomScopeConfig(customScopeConfig);
                permission.setDescription(description);
                permission.setStatus(1);
                permission.setCreateTime(LocalDateTime.now());
                permission.setUpdateTime(LocalDateTime.now());

                return permissionMatrixMapper.insert(permission) > 0;
            }
        } catch (Exception e) {
            log.error("配置用户权限失败: userId={}, resourceType={}, operationType={}",
                    userId, resourceType, operationType, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"permission:matrix:role", "permission:*"}, key = "#roleId")
    public boolean configureRolePermission(Long roleId, String resourceType, String operationType,
                                         Integer permissionScope, String customScopeConfig, String description) {
        try {
            // 验证权限配置
            IPermissionRuleResolver.RuleValidationResult validationResult = validatePermissionConfig(
                    resourceType, operationType, permissionScope, customScopeConfig);
            if (!validationResult.isValid()) {
                log.warn("角色权限配置验证失败: roleId={}, resourceType={}, operationType={}, error={}",
                        roleId, resourceType, operationType, validationResult.getErrorMessage());
                return false;
            }

            // 检查是否已存在配置
            int exists = permissionMatrixMapper.checkPermissionExists(
                    "ROLE", roleId, resourceType, operationType);
            if (exists > 0) {
                // 更新现有配置
                SysPermissionMatrix existing = new SysPermissionMatrix();
                existing.setSubjectType("ROLE");
                existing.setSubjectId(roleId);
                existing.setResourceType(resourceType);
                existing.setOperationType(operationType);
                existing.setPermissionScope(permissionScope);
                existing.setCustomScopeConfig(customScopeConfig);
                existing.setDescription(description);
                existing.setStatus(1);
                existing.setUpdateTime(LocalDateTime.now());

                return permissionMatrixMapper.updateById(existing) > 0;
            } else {
                // 创建新配置
                SysPermissionMatrix permission = new SysPermissionMatrix();
                permission.setSubjectType("ROLE");
                permission.setSubjectId(roleId);
                permission.setResourceType(resourceType);
                permission.setOperationType(operationType);
                permission.setPermissionScope(permissionScope);
                permission.setCustomScopeConfig(customScopeConfig);
                permission.setDescription(description);
                permission.setStatus(1);
                permission.setCreateTime(LocalDateTime.now());
                permission.setUpdateTime(LocalDateTime.now());

                return permissionMatrixMapper.insert(permission) > 0;
            }
        } catch (Exception e) {
            log.error("配置角色权限失败: roleId={}, resourceType={}, operationType={}",
                    roleId, resourceType, operationType, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"permission:matrix:user", "permission:*"}, key = "#userId")
    public boolean batchConfigureUserPermissions(Long userId, List<PermissionMatrixConfig> permissionConfigs) {
        if (CollectionUtils.isEmpty(permissionConfigs)) {
            return false;
        }

        try {
            for (PermissionMatrixConfig config : permissionConfigs) {
                boolean success = configureUserPermission(userId, config.getResourceType(),
                        config.getOperationType(), config.getPermissionScope(),
                        config.getCustomScopeConfig(), config.getDescription());
                if (!success) {
                    log.warn("批量配置用户权限失败: userId={}, resourceType={}, operationType={}",
                            userId, config.getResourceType(), config.getOperationType());
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.error("批量配置用户权限失败: userId={}", userId, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"permission:matrix:role", "permission:*"}, key = "#roleId")
    public boolean batchConfigureRolePermissions(Long roleId, List<PermissionMatrixConfig> permissionConfigs) {
        if (CollectionUtils.isEmpty(permissionConfigs)) {
            return false;
        }

        try {
            for (PermissionMatrixConfig config : permissionConfigs) {
                boolean success = configureRolePermission(roleId, config.getResourceType(),
                        config.getOperationType(), config.getPermissionScope(),
                        config.getCustomScopeConfig(), config.getDescription());
                if (!success) {
                    log.warn("批量配置角色权限失败: roleId={}, resourceType={}, operationType={}",
                            roleId, config.getResourceType(), config.getOperationType());
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.error("批量配置角色权限失败: roleId={}", roleId, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"permission:matrix:user", "permission:*"}, key = "#userId")
    public boolean removeUserPermission(Long userId, String resourceType, String operationType) {
        try {
            return permissionMatrixMapper.delete(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysPermissionMatrix>()
                            .eq(SysPermissionMatrix::getSubjectType, "USER")
                            .eq(SysPermissionMatrix::getSubjectId, userId)
                            .eq(SysPermissionMatrix::getResourceType, resourceType)
                            .eq(SysPermissionMatrix::getOperationType, operationType)
            ) > 0;
        } catch (Exception e) {
            log.error("删除用户权限失败: userId={}, resourceType={}, operationType={}",
                    userId, resourceType, operationType, e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(value = {"permission:matrix:role", "permission:*"}, key = "#roleId")
    public boolean removeRolePermission(Long roleId, String resourceType, String operationType) {
        try {
            return permissionMatrixMapper.delete(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysPermissionMatrix>()
                            .eq(SysPermissionMatrix::getSubjectType, "ROLE")
                            .eq(SysPermissionMatrix::getSubjectId, roleId)
                            .eq(SysPermissionMatrix::getResourceType, resourceType)
                            .eq(SysPermissionMatrix::getOperationType, operationType)
            ) > 0;
        } catch (Exception e) {
            log.error("删除角色权限失败: roleId={}, resourceType={}, operationType={}",
                    roleId, resourceType, operationType, e);
            return false;
        }
    }

    @Override
    // 临时禁用缓存以解决Redis连接问题
    // @Cacheable(value = "permission:resource-types", key = "'all'")
    public List<String> getSupportedResourceTypes() {
        try {
            Set<String> resourceTypes = permissionRuleResolver.getSupportedResourceTypes();
            return new ArrayList<>(resourceTypes);
        } catch (Exception e) {
            log.error("获取支持的资源类型失败", e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<String> getSupportedOperationTypes(String resourceType) {
        try {
            // 这里简化处理，实际应该根据资源类型返回对应的操作类型
            return Arrays.asList("READ", "CREATE", "UPDATE", "DELETE", "EXPORT", "IMPORT", "APPROVE", "REJECT");
        } catch (Exception e) {
            log.error("获取支持的操作类型失败: resourceType={}", resourceType, e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<Integer> getSupportedPermissionScopes(String resourceType) {
        try {
            return resourceScopeRuleMapper.selectSupportedScopeTypes(resourceType);
        } catch (Exception e) {
            log.error("获取支持的权限范围类型失败: resourceType={}", resourceType, e);
            return Collections.emptyList();
        }
    }

    @Override
    public IPermissionRuleResolver.RuleValidationResult validatePermissionConfig(String resourceType, String operationType,
                                                      Integer permissionScope, String customScopeConfig) {
        try {
            return permissionRuleResolver.validateRuleConfig(
                    resourceType, permissionScope, customScopeConfig);
        } catch (Exception e) {
            log.error("验证权限配置失败: resourceType={}, operationType={}, permissionScope={}",
                    resourceType, operationType, permissionScope, e);
            return IPermissionRuleResolver.RuleValidationResult.failure("权限配置验证失败");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean copyRolePermissionsToUser(Long roleId, Long userId) {
        try {
            List<SysPermissionMatrix> rolePermissions = getRolePermissionMatrix(roleId);
            if (CollectionUtils.isEmpty(rolePermissions)) {
                return true;
            }

            List<PermissionMatrixConfig> configs = rolePermissions.stream()
                    .map(p -> new PermissionMatrixConfig(
                            p.getResourceType(), p.getOperationType(), p.getPermissionScope(),
                            p.getCustomScopeConfig(), p.getDescription()
                    ))
                    .collect(Collectors.toList());

            return batchConfigureUserPermissions(userId, configs);
        } catch (Exception e) {
            log.error("复制角色权限到用户失败: roleId={}, userId={}", roleId, userId, e);
            return false;
        }
    }

    @Override
    public PermissionMatrixDetail getPermissionMatrixDetail(String subjectType, Long subjectId) {
        try {
            String subjectName = "";
            if ("USER".equals(subjectType)) {
                SysUser user = userMapper.selectById(subjectId);
                if (user != null) {
                    subjectName = user.getRealname() != null ? user.getRealname() : user.getUsername();
                }
            } else if ("ROLE".equals(subjectType)) {
                SysRole role = roleMapper.selectById(subjectId);
                if (role != null) {
                    subjectName = role.getRoleName();
                }
            }

            List<SysPermissionMatrix> permissions = "USER".equals(subjectType) ?
                    getUserPermissionMatrix(subjectId) : getRolePermissionMatrix(subjectId);

            PermissionMatrixDetail detail = new PermissionMatrixDetail(
                    subjectType, subjectId, subjectName, permissions);

            // 获取详细权限信息
            if ("USER".equals(subjectType)) {
                detail.setResourcePermissions(userResourcePermissionMapper.selectByUserId(subjectId));
            } else if ("ROLE".equals(subjectType)) {
                detail.setRoleResourcePermissions(roleResourcePermissionMapper.selectByRoleId(subjectId));
            }

            return detail;
        } catch (Exception e) {
            log.error("获取权限矩阵配置详情失败: subjectType={}, subjectId={}", subjectType, subjectId, e);
            return null;
        }
    }
}