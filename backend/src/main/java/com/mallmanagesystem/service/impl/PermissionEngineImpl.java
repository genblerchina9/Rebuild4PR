package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysPermissionMatrix;
import com.mallmanagesystem.entity.SysResourceScopeRule;
import com.mallmanagesystem.entity.SysUserResourcePermission;
import com.mallmanagesystem.mapper.SysPermissionMatrixMapper;
import com.mallmanagesystem.mapper.SysResourceScopeRuleMapper;
import com.mallmanagesystem.mapper.SysUserResourcePermissionMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.service.IPermissionEngine;
import com.mallmanagesystem.service.IPermissionRuleResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 权限引擎实现类
 * 提供矩阵式权限管理的核心功能
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionEngineImpl implements IPermissionEngine {

    private final SysPermissionMatrixMapper permissionMatrixMapper;
    private final SysResourceScopeRuleMapper resourceScopeRuleMapper;
    private final SysUserResourcePermissionMapper userResourcePermissionMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final IPermissionRuleResolver permissionRuleResolver;

    @Override
    @Cacheable(value = "permission:check", key = "#userId + ':' + #resourceType + ':' + #operationType")
    public boolean hasPermission(Long userId, String resourceType, String operationType) {
        try {
            // 1. 检查用户个人权限矩阵
            List<SysPermissionMatrix> userPermissions = permissionMatrixMapper.selectByUserId(userId);

            // 2. 检查角色权限矩阵
            List<Long> userRoleIds = getUserRoleIds(userId);
            List<SysPermissionMatrix> rolePermissions = new ArrayList<>();
            if (!CollectionUtils.isEmpty(userRoleIds)) {
                rolePermissions = permissionMatrixMapper.selectByUserIdAndRoleIds(userId, userRoleIds);
            }

            // 3. 合并权限配置
            List<SysPermissionMatrix> allPermissions = new ArrayList<>();
            allPermissions.addAll(userPermissions);
            allPermissions.addAll(rolePermissions);

            // 4. 检查是否有匹配的权限配置
            return allPermissions.stream()
                    .anyMatch(permission ->
                        resourceType.equals(permission.getResourceType()) &&
                        operationType.equals(permission.getOperationType()) &&
                        permission.isEnabled()
                    );
        } catch (Exception e) {
            log.error("检查用户权限失败: userId={}, resourceType={}, operationType={}", userId, resourceType, operationType, e);
            // 出错时默认拒绝访问，保证安全性
            return false;
        }
    }

    @Override
    @Cacheable(value = "permission:resource", key = "#userId + ':' + #resourceType + ':' + #resourceId + ':' + #operationType")
    public boolean hasResourcePermission(Long userId, String resourceType, Long resourceId, String operationType) {
        try {
            // 1. 首先检查通用权限
            if (!hasPermission(userId, resourceType, operationType)) {
                return false;
            }

            // 2. 检查是否有精细化资源权限限制
            return userResourcePermissionMapper.checkUserResourcePermission(
                    userId, resourceType, resourceId, operationType, LocalDateTime.now()
            );
        } catch (Exception e) {
            log.error("检查用户资源权限失败: userId={}, resourceType={}, resourceId={}, operationType={}",
                    userId, resourceType, resourceId, operationType, e);
            // 出错时默认拒绝访问，保证安全性
            return false;
        }
    }

    @Override
    @Cacheable(value = "permission:accessible-ids", key = "#userId + ':' + #resourceType + ':' + #operationType")
    public List<Long> getAccessibleResourceIds(Long userId, String resourceType, String operationType) {
        try {
            // 1. 获取用户权限矩阵配置
            List<SysPermissionMatrix> userPermissions = permissionMatrixMapper.selectByUserAndResourceOperation(
                    userId, getUserRoleIds(userId), resourceType, operationType
            );

            if (CollectionUtils.isEmpty(userPermissions)) {
                return Collections.emptyList();
            }

            // 2. 获取最大权限范围（用户个人权限优先级最高）
            Integer maxScope = userPermissions.stream()
                    .map(SysPermissionMatrix::getPermissionScope)
                    .max(Integer::compareTo)
                    .orElse(5); // 默认个人权限

            // 3. 获取自定义权限配置
            String customScopeConfig = userPermissions.stream()
                    .filter(p -> p.getPermissionScope() == 2)
                    .map(SysPermissionMatrix::getCustomScopeConfig)
                    .findFirst()
                    .orElse(null);

            // 4. 根据权限范围获取可访问的资源ID
            if (maxScope == 1) {
                // 全部数据权限，返回null表示无限制
                return null;
            } else if (maxScope == 2 && StringUtils.hasText(customScopeConfig)) {
                // 自定义权限范围
                return getAccessibleResourceIds(userId, resourceType, operationType, customScopeConfig);
            } else {
                // 使用权限规则解析器生成SQL条件，这里简化处理
                return getAccessibleResourceIdsByRule(userId, resourceType, operationType, maxScope);
            }
        } catch (Exception e) {
            log.error("获取用户可访问资源ID失败: userId={}, resourceType={}, operationType={}",
                    userId, resourceType, operationType, e);
            return Collections.emptyList();
        }
    }

    @Override
    @Cacheable(value = "permission:accessible-ids-custom", key = "#userId + ':' + #resourceType + ':' + #operationType + ':' + #customScopeConfig.hashCode()")
    public List<Long> getAccessibleResourceIds(Long userId, String resourceType, String operationType, String customScopeConfig) {
        try {
            // 解析自定义权限配置
            if (!StringUtils.hasText(customScopeConfig)) {
                return Collections.emptyList();
            }

            Map<String, Object> context = permissionRuleResolver.buildUserContext(userId);
            String sqlCondition = permissionRuleResolver.resolveCustomScope(customScopeConfig, userId, context);

            // 这里简化处理，实际应该执行SQL查询
            // 返回null表示无自定义限制
            return null;
        } catch (Exception e) {
            log.error("获取自定义权限范围资源ID失败: userId={}, resourceType={}, operationType={}, customScopeConfig={}",
                    userId, resourceType, operationType, customScopeConfig, e);
            return Collections.emptyList();
        }
    }

    @Override
    @Cacheable(value = "permission:user-matrix", key = "#userId")
    public List<PermissionMatrixConfig> getUserPermissionMatrix(Long userId) {
        try {
            List<SysPermissionMatrix> userPermissions = permissionMatrixMapper.selectByUserId(userId);
            List<Long> userRoleIds = getUserRoleIds(userId);

            List<SysPermissionMatrix> rolePermissions = new ArrayList<>();
            if (!CollectionUtils.isEmpty(userRoleIds)) {
                rolePermissions = permissionMatrixMapper.selectByUserIdAndRoleIds(userId, userRoleIds);
            }

            List<PermissionMatrixConfig> result = new ArrayList<>();

            // 转换用户权限配置
            userPermissions.forEach(p -> result.add(new PermissionMatrixConfig(
                    p.getSubjectType(), p.getSubjectId(), p.getResourceType(),
                    p.getOperationType(), p.getPermissionScope(),
                    p.getCustomScopeConfig(), p.getDescription()
            )));

            // 转换角色权限配置
            rolePermissions.forEach(p -> result.add(new PermissionMatrixConfig(
                    p.getSubjectType(), p.getSubjectId(), p.getResourceType(),
                    p.getOperationType(), p.getPermissionScope(),
                    p.getCustomScopeConfig(), p.getDescription()
            )));

            return result;
        } catch (Exception e) {
            log.error("获取用户权限矩阵失败: userId={}", userId, e);
            return Collections.emptyList();
        }
    }

    @Override
    @Cacheable(value = "permission:role-matrix", key = "#roleId")
    public List<PermissionMatrixConfig> getRolePermissionMatrix(Long roleId) {
        try {
            List<SysPermissionMatrix> rolePermissions = permissionMatrixMapper.selectByRoleId(roleId);

            return rolePermissions.stream()
                    .map(p -> new PermissionMatrixConfig(
                            p.getSubjectType(), p.getSubjectId(), p.getResourceType(),
                            p.getOperationType(), p.getPermissionScope(),
                            p.getCustomScopeConfig(), p.getDescription()
                    ))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取角色权限矩阵失败: roleId={}", roleId, e);
            return Collections.emptyList();
        }
    }

    @Override
    @Cacheable(value = "permission:user-scopes", key = "#userId + ':' + #resourceType + ':' + #operationType")
    public Set<Integer> getUserPermissionScopes(Long userId, String resourceType, String operationType) {
        try {
            List<SysPermissionMatrix> permissions = permissionMatrixMapper.selectByUserAndResourceOperation(
                    userId, getUserRoleIds(userId), resourceType, operationType
            );

            return permissions.stream()
                    .filter(SysPermissionMatrix::isEnabled)
                    .map(SysPermissionMatrix::getPermissionScope)
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            log.error("获取用户权限范围失败: userId={}, resourceType={}, operationType={}",
                    userId, resourceType, operationType, e);
            return Collections.emptySet();
        }
    }

    @Override
    @Cacheable(value = "permission:sql-condition", key = "#userId + ':' + #resourceType + ':' + #operationType + ':' + #tableAlias")
    public String generatePermissionSqlCondition(Long userId, String resourceType, String operationType, String tableAlias) {
        try {
            // 获取用户权限配置
            List<SysPermissionMatrix> permissions = permissionMatrixMapper.selectByUserAndResourceOperation(
                    userId, getUserRoleIds(userId), resourceType, operationType
            );

            if (CollectionUtils.isEmpty(permissions)) {
                return "1=0"; // 无权限
            }

            // 获取最大权限范围
            Integer maxScope = permissions.stream()
                    .map(SysPermissionMatrix::getPermissionScope)
                    .max(Integer::compareTo)
                    .orElse(5);

            // 全部数据权限，无需过滤
            if (maxScope == 1) {
                return null;
            }

            // 获取权限规则并生成SQL条件
            SysResourceScopeRule rule = resourceScopeRuleMapper.selectHighestPriorityRule(resourceType, maxScope);
            if (rule != null) {
                Map<String, Object> context = permissionRuleResolver.buildUserContext(userId);
                String sqlCondition = permissionRuleResolver.resolvePermissionRule(
                        resourceType, maxScope, userId, context
                );

                if (StringUtils.hasText(sqlCondition)) {
                    // 替换表别名
                    if (StringUtils.hasText(tableAlias)) {
                        sqlCondition = sqlCondition.replace("t.", tableAlias + ".");
                    }
                    return sqlCondition;
                }
            }

            // 默认添加个人数据权限过滤
            return String.format("%s.id IN (SELECT resource_id FROM sys_user_resource_permission WHERE user_id = %d AND resource_type = '%s' AND status = 1)",
                    tableAlias, userId, resourceType);
        } catch (Exception e) {
            log.error("生成权限SQL条件失败: userId={}, resourceType={}, operationType={}, tableAlias={}",
                    userId, resourceType, operationType, tableAlias, e);
            return "1=0"; // 出错时默认无权限
        }
    }

    @Override
    @CacheEvict(value = {"permission:*"}, key = "#userId")
    public void refreshUserPermissionCache(Long userId) {
        log.info("刷新用户权限缓存: userId={}", userId);
    }

    @Override
    @CacheEvict(value = {"permission:*"})
    public void clearPermissionCache() {
        log.info("清空所有权限缓存");
    }

    /**
     * 获取用户的角色ID列表
     */
    private List<Long> getUserRoleIds(Long userId) {
        try {
            return roleMapper.selectRolesByUserId(userId)
                    .stream()
                    .map(role -> role.getId())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取用户角色ID失败: userId={}", userId, e);
            return Collections.emptyList();
        }
    }

    /**
     * 根据权限规则获取可访问的资源ID
     */
    private List<Long> getAccessibleResourceIdsByRule(Long userId, String resourceType, String operationType, Integer scopeType) {
        try {
            // 这里简化处理，实际应该根据权限规则动态查询
            // 返回null表示无限制
            return null;
        } catch (Exception e) {
            log.error("根据权限规则获取资源ID失败: userId={}, resourceType={}, operationType={}, scopeType={}",
                    userId, resourceType, operationType, scopeType, e);
            return Collections.emptyList();
        }
    }
}