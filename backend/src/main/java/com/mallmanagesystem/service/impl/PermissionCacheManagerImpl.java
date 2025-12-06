package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysPermissionMatrix;
import com.mallmanagesystem.entity.SysResourceScopeRule;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysPermissionMatrixMapper;
import com.mallmanagesystem.mapper.SysResourceScopeRuleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.IPermissionCacheManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 权限缓存管理器实现类
 * 基于Spring Cache实现权限数据的缓存管理
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionCacheManagerImpl implements IPermissionCacheManager {

    private final CacheManager cacheManager;
    private final SysPermissionMatrixMapper permissionMatrixMapper;
    private final SysResourceScopeRuleMapper resourceScopeRuleMapper;
    private final SysUserMapper userMapper;

    // 缓存名称常量
    private static final String CACHE_USER_PERMISSION_MATRIX = "permission:user:matrix";
    private static final String CACHE_ROLE_PERMISSION_MATRIX = "permission:role:matrix";
    private static final String CACHE_PERMISSION_RULE = "permission:rule";
    private static final String CACHE_USER_CONTEXT = "permission:user:context";
    private static final String CACHE_RESOURCE_ACCESS = "permission:resource:access";
    private static final String CACHE_USER_ROLES = "permission:user:roles";

    // 统计信息
    private final AtomicLong hitCount = new AtomicLong(0);
    private final AtomicLong missCount = new AtomicLong(0);

    @Override
    public void cacheUserPermissionMatrix(Long userId, Object permissions) {
        try {
            Cache cache = getCache(CACHE_USER_PERMISSION_MATRIX);
            if (cache != null) {
                cache.put(userId, permissions);
                log.debug("缓存用户权限矩阵: userId={}", userId);
            }
        } catch (Exception e) {
            log.error("缓存用户权限矩阵失败: userId={}", userId, e);
        }
    }

    @Override
    public Object getCachedUserPermissionMatrix(Long userId) {
        try {
            Cache cache = getCache(CACHE_USER_PERMISSION_MATRIX);
            if (cache != null) {
                Cache.ValueWrapper wrapper = cache.get(userId);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    log.debug("命中用户权限矩阵缓存: userId={}", userId);
                    return wrapper.get();
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中用户权限矩阵缓存: userId={}", userId);
                }
            }
        } catch (Exception e) {
            log.error("获取用户权限矩阵缓存失败: userId={}", userId, e);
        }
        return null;
    }

    @Override
    public void cacheRolePermissionMatrix(Long roleId, Object permissions) {
        try {
            Cache cache = getCache(CACHE_ROLE_PERMISSION_MATRIX);
            if (cache != null) {
                cache.put(roleId, permissions);
                log.debug("缓存角色权限矩阵: roleId={}", roleId);
            }
        } catch (Exception e) {
            log.error("缓存角色权限矩阵失败: roleId={}", roleId, e);
        }
    }

    @Override
    public Object getCachedRolePermissionMatrix(Long roleId) {
        try {
            Cache cache = getCache(CACHE_ROLE_PERMISSION_MATRIX);
            if (cache != null) {
                Cache.ValueWrapper wrapper = cache.get(roleId);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    log.debug("命中角色权限矩阵缓存: roleId={}", roleId);
                    return wrapper.get();
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中角色权限矩阵缓存: roleId={}", roleId);
                }
            }
        } catch (Exception e) {
            log.error("获取角色权限矩阵缓存失败: roleId={}", roleId, e);
        }
        return null;
    }

    @Override
    public void cachePermissionRule(String resourceType, Integer scopeType, Object rule) {
        try {
            Cache cache = getCache(CACHE_PERMISSION_RULE);
            if (cache != null) {
                String key = buildPermissionRuleKey(resourceType, scopeType);
                cache.put(key, rule);
                log.debug("缓存权限规则: resourceType={}, scopeType={}", resourceType, scopeType);
            }
        } catch (Exception e) {
            log.error("缓存权限规则失败: resourceType={}, scopeType={}", resourceType, scopeType, e);
        }
    }

    @Override
    public Object getCachedPermissionRule(String resourceType, Integer scopeType) {
        try {
            Cache cache = getCache(CACHE_PERMISSION_RULE);
            if (cache != null) {
                String key = buildPermissionRuleKey(resourceType, scopeType);
                Cache.ValueWrapper wrapper = cache.get(key);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    log.debug("命中权限规则缓存: resourceType={}, scopeType={}", resourceType, scopeType);
                    return wrapper.get();
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中权限规则缓存: resourceType={}, scopeType={}", resourceType, scopeType);
                }
            }
        } catch (Exception e) {
            log.error("获取权限规则缓存失败: resourceType={}, scopeType={}", resourceType, scopeType, e);
        }
        return null;
    }

    @Override
    public void cacheUserContext(Long userId, Object context) {
        try {
            Cache cache = getCache(CACHE_USER_CONTEXT);
            if (cache != null) {
                cache.put(userId, context);
                log.debug("缓存用户上下文: userId={}", userId);
            }
        } catch (Exception e) {
            log.error("缓存用户上下文失败: userId={}", userId, e);
        }
    }

    @Override
    public Object getCachedUserContext(Long userId) {
        try {
            Cache cache = getCache(CACHE_USER_CONTEXT);
            if (cache != null) {
                Cache.ValueWrapper wrapper = cache.get(userId);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    log.debug("命中用户上下文缓存: userId={}", userId);
                    return wrapper.get();
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中用户上下文缓存: userId={}", userId);
                }
            }
        } catch (Exception e) {
            log.error("获取用户上下文缓存失败: userId={}", userId, e);
        }
        return null;
    }

    @Override
    public void cacheAccessibleResourceIds(Long userId, String resourceType, String operationType, List<Long> resourceIds) {
        try {
            Cache cache = getCache(CACHE_RESOURCE_ACCESS);
            if (cache != null) {
                String key = buildResourceAccessKey("user", userId, resourceType, operationType);
                cache.put(key, resourceIds);
                log.debug("缓存用户可访问资源ID: userId={}, resourceType={}, operationType={}, count={}",
                        userId, resourceType, operationType, resourceIds != null ? resourceIds.size() : 0);
            }
        } catch (Exception e) {
            log.error("缓存用户可访问资源ID失败: userId={}, resourceType={}, operationType={}",
                    userId, resourceType, operationType, e);
        }
    }

    @Override
    public List<Long> getCachedAccessibleResourceIds(Long userId, String resourceType, String operationType) {
        try {
            Cache cache = getCache(CACHE_RESOURCE_ACCESS);
            if (cache != null) {
                String key = buildResourceAccessKey("user", userId, resourceType, operationType);
                Cache.ValueWrapper wrapper = cache.get(key);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    @SuppressWarnings("unchecked")
                    List<Long> resourceIds = (List<Long>) wrapper.get();
                    log.debug("命中用户可访问资源ID缓存: userId={}, resourceType={}, operationType={}, count={}",
                            userId, resourceType, operationType, resourceIds != null ? resourceIds.size() : 0);
                    return resourceIds;
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中用户可访问资源ID缓存: userId={}, resourceType={}, operationType={}",
                            userId, resourceType, operationType);
                }
            }
        } catch (Exception e) {
            log.error("获取用户可访问资源ID缓存失败: userId={}, resourceType={}, operationType={}",
                    userId, resourceType, operationType, e);
        }
        return null;
    }

    @Override
    public void cacheRoleAccessibleResourceIds(Long roleId, String resourceType, String operationType, List<Long> resourceIds) {
        try {
            Cache cache = getCache(CACHE_RESOURCE_ACCESS);
            if (cache != null) {
                String key = buildResourceAccessKey("role", roleId, resourceType, operationType);
                cache.put(key, resourceIds);
                log.debug("缓存角色可访问资源ID: roleId={}, resourceType={}, operationType={}, count={}",
                        roleId, resourceType, operationType, resourceIds != null ? resourceIds.size() : 0);
            }
        } catch (Exception e) {
            log.error("缓存角色可访问资源ID失败: roleId={}, resourceType={}, operationType={}",
                    roleId, resourceType, operationType, e);
        }
    }

    @Override
    public List<Long> getCachedRoleAccessibleResourceIds(Long roleId, String resourceType, String operationType) {
        try {
            Cache cache = getCache(CACHE_RESOURCE_ACCESS);
            if (cache != null) {
                String key = buildResourceAccessKey("role", roleId, resourceType, operationType);
                Cache.ValueWrapper wrapper = cache.get(key);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    @SuppressWarnings("unchecked")
                    List<Long> resourceIds = (List<Long>) wrapper.get();
                    log.debug("命中角色可访问资源ID缓存: roleId={}, resourceType={}, operationType={}, count={}",
                            roleId, resourceType, operationType, resourceIds != null ? resourceIds.size() : 0);
                    return resourceIds;
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中角色可访问资源ID缓存: roleId={}, resourceType={}, operationType={}",
                            roleId, resourceType, operationType);
                }
            }
        } catch (Exception e) {
            log.error("获取角色可访问资源ID缓存失败: roleId={}, resourceType={}, operationType={}",
                    roleId, resourceType, operationType, e);
        }
        return null;
    }

    @Override
    public void cacheUserRoles(Long userId, List<Long> roleIds) {
        try {
            Cache cache = getCache(CACHE_USER_ROLES);
            if (cache != null) {
                cache.put(userId, roleIds);
                log.debug("缓存用户角色: userId={}, roleCount={}", userId, roleIds != null ? roleIds.size() : 0);
            }
        } catch (Exception e) {
            log.error("缓存用户角色失败: userId={}", userId, e);
        }
    }

    @Override
    public List<Long> getCachedUserRoles(Long userId) {
        try {
            Cache cache = getCache(CACHE_USER_ROLES);
            if (cache != null) {
                Cache.ValueWrapper wrapper = cache.get(userId);
                if (wrapper != null) {
                    hitCount.incrementAndGet();
                    @SuppressWarnings("unchecked")
                    List<Long> roleIds = (List<Long>) wrapper.get();
                    log.debug("命中用户角色缓存: userId={}, roleCount={}", userId, roleIds != null ? roleIds.size() : 0);
                    return roleIds;
                } else {
                    missCount.incrementAndGet();
                    log.debug("未命中用户角色缓存: userId={}", userId);
                }
            }
        } catch (Exception e) {
            log.error("获取用户角色缓存失败: userId={}", userId, e);
        }
        return null;
    }

    @Override
    public void evictUserCache(Long userId) {
        try {
            // 清除用户权限矩阵缓存
            Cache userPermissionCache = getCache(CACHE_USER_PERMISSION_MATRIX);
            if (userPermissionCache != null) {
                userPermissionCache.evict(userId);
            }

            // 清除用户上下文缓存
            Cache userContextCache = getCache(CACHE_USER_CONTEXT);
            if (userContextCache != null) {
                userContextCache.evict(userId);
            }

            // 清除用户角色缓存
            Cache userRoleCache = getCache(CACHE_USER_ROLES);
            if (userRoleCache != null) {
                userRoleCache.evict(userId);
            }

            // 清除用户资源访问缓存
            Cache resourceAccessCache = getCache(CACHE_RESOURCE_ACCESS);
            if (resourceAccessCache != null) {
                // 清除所有该用户的资源访问缓存
                evictUserResourceAccessCache(userId, resourceAccessCache);
            }

            log.info("清除用户相关缓存: userId={}", userId);
        } catch (Exception e) {
            log.error("清除用户缓存失败: userId={}", userId, e);
        }
    }

    @Override
    public void evictRoleCache(Long roleId) {
        try {
            // 清除角色权限矩阵缓存
            Cache rolePermissionCache = getCache(CACHE_ROLE_PERMISSION_MATRIX);
            if (rolePermissionCache != null) {
                rolePermissionCache.evict(roleId);
            }

            // 清除角色资源访问缓存
            Cache resourceAccessCache = getCache(CACHE_RESOURCE_ACCESS);
            if (resourceAccessCache != null) {
                evictRoleResourceAccessCache(roleId, resourceAccessCache);
            }

            log.info("清除角色相关缓存: roleId={}", roleId);
        } catch (Exception e) {
            log.error("清除角色缓存失败: roleId={}", roleId, e);
        }
    }

    @Override
    public void evictPermissionRuleCache(String resourceType, Integer scopeType) {
        try {
            Cache cache = getCache(CACHE_PERMISSION_RULE);
            if (cache != null) {
                if (resourceType == null) {
                    // 清除所有权限规则缓存
                    cache.clear();
                    log.info("清除所有权限规则缓存");
                } else if (scopeType == null) {
                    // 清除指定资源类型的所有权限规则缓存
                    evictResourceTypePermissionRuleCache(resourceType, cache);
                    log.info("清除资源类型权限规则缓存: resourceType={}", resourceType);
                } else {
                    // 清除指定权限规则缓存
                    String key = buildPermissionRuleKey(resourceType, scopeType);
                    cache.evict(key);
                    log.info("清除权限规则缓存: resourceType={}, scopeType={}", resourceType, scopeType);
                }
            }
        } catch (Exception e) {
            log.error("清除权限规则缓存失败: resourceType={}, scopeType={}", resourceType, scopeType, e);
        }
    }

    @Override
    public void evictResourceTypeCache(String resourceType) {
        try {
            // 清除权限规则缓存
            evictPermissionRuleCache(resourceType, null);

            // 清除资源访问缓存
            Cache resourceAccessCache = getCache(CACHE_RESOURCE_ACCESS);
            if (resourceAccessCache != null) {
                evictResourceTypeAccessCache(resourceType, resourceAccessCache);
            }

            log.info("清除资源类型相关缓存: resourceType={}", resourceType);
        } catch (Exception e) {
            log.error("清除资源类型缓存失败: resourceType={}", resourceType, e);
        }
    }

    @Override
    public void evictAllCache() {
        try {
            if (cacheManager != null) {
                Collection<String> cacheNames = cacheManager.getCacheNames();
                for (String cacheName : cacheNames) {
                    Cache cache = cacheManager.getCache(cacheName);
                    if (cache != null) {
                        cache.clear();
                    }
                }
                log.info("清除所有权限缓存");
            }
        } catch (Exception e) {
            log.error("清除所有缓存失败", e);
        }
    }

    @Override
    public CacheStats getCacheStats() {
        try {
            long userPermissionCacheSize = getCacheSize(CACHE_USER_PERMISSION_MATRIX);
            long rolePermissionCacheSize = getCacheSize(CACHE_ROLE_PERMISSION_MATRIX);
            long permissionRuleCacheSize = getCacheSize(CACHE_PERMISSION_RULE);
            long userContextCacheSize = getCacheSize(CACHE_USER_CONTEXT);
            long resourceAccessCacheSize = getCacheSize(CACHE_RESOURCE_ACCESS);
            long userRoleCacheSize = getCacheSize(CACHE_USER_ROLES);

            long hits = hitCount.get();
            long misses = missCount.get();

            return new CacheStats(userPermissionCacheSize, rolePermissionCacheSize,
                    permissionRuleCacheSize, userContextCacheSize,
                    resourceAccessCacheSize, userRoleCacheSize, hits, misses);
        } catch (Exception e) {
            log.error("获取缓存统计信息失败", e);
            return new CacheStats(0, 0, 0, 0, 0, 0, 0, 0);
        }
    }

    @Override
    public void warmupUserCache(Long userId) {
        try {
            log.info("开始预热用户权限缓存: userId={}", userId);

            // 预热用户权限矩阵
            List<SysPermissionMatrix> userPermissions = permissionMatrixMapper.selectByUserId(userId);
            if (!CollectionUtils.isEmpty(userPermissions)) {
                cacheUserPermissionMatrix(userId, userPermissions);
            }

            // 预热用户上下文
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                Map<String, Object> context = buildUserContextMap(user);
                cacheUserContext(userId, context);
            }

            // 预热用户角色
            // 这里需要查询用户角色关联表，暂时简化处理
            List<Long> userRoles = Arrays.asList(1L); // 模拟数据
            cacheUserRoles(userId, userRoles);

            log.info("用户权限缓存预热完成: userId={}", userId);
        } catch (Exception e) {
            log.error("预热用户权限缓存失败: userId={}", userId, e);
        }
    }

    @Override
    public void warmupRoleCache(Long roleId) {
        try {
            log.info("开始预热角色权限缓存: roleId={}", roleId);

            // 预热角色权限矩阵
            List<SysPermissionMatrix> rolePermissions = permissionMatrixMapper.selectByRoleId(roleId);
            if (!CollectionUtils.isEmpty(rolePermissions)) {
                cacheRolePermissionMatrix(roleId, rolePermissions);
            }

            log.info("角色权限缓存预热完成: roleId={}", roleId);
        } catch (Exception e) {
            log.error("预热角色权限缓存失败: roleId={}", roleId, e);
        }
    }

    @Override
    public boolean isCacheAvailable() {
        try {
            return cacheManager != null && !cacheManager.getCacheNames().isEmpty();
        } catch (Exception e) {
            log.error("检查缓存可用性失败", e);
            return false;
        }
    }

    // ========== 私有方法 ==========

    /**
     * 获取缓存
     */
    private Cache getCache(String cacheName) {
        return cacheManager != null ? cacheManager.getCache(cacheName) : null;
    }

    /**
     * 获取缓存大小
     */
    private long getCacheSize(String cacheName) {
        try {
            Cache cache = getCache(cacheName);
            if (cache != null && cache.getNativeCache() instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<?, ?> nativeCache = (Map<?, ?>) cache.getNativeCache();
                return nativeCache.size();
            }
        } catch (Exception e) {
            log.debug("获取缓存大小失败: cacheName={}", cacheName, e);
        }
        return 0;
    }

    /**
     * 构建权限规则缓存键
     */
    private String buildPermissionRuleKey(String resourceType, Integer scopeType) {
        return resourceType + ":" + scopeType;
    }

    /**
     * 构建资源访问缓存键
     */
    private String buildResourceAccessKey(String subjectType, Long subjectId, String resourceType, String operationType) {
        return String.format("%s:%d:%s:%s", subjectType, subjectId, resourceType, operationType);
    }

    /**
     * 清除用户资源访问缓存
     */
    private void evictUserResourceAccessCache(Long userId, Cache cache) {
        try {
            if (cache.getNativeCache() instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, ?> nativeCache = (Map<String, ?>) cache.getNativeCache();
                String userPrefix = "user:" + userId + ":";
                nativeCache.keySet().removeIf(key -> key.toString().startsWith(userPrefix));
            }
        } catch (Exception e) {
            log.error("清除用户资源访问缓存失败: userId={}", userId, e);
        }
    }

    /**
     * 清除角色资源访问缓存
     */
    private void evictRoleResourceAccessCache(Long roleId, Cache cache) {
        try {
            if (cache.getNativeCache() instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, ?> nativeCache = (Map<String, ?>) cache.getNativeCache();
                String rolePrefix = "role:" + roleId + ":";
                nativeCache.keySet().removeIf(key -> key.toString().startsWith(rolePrefix));
            }
        } catch (Exception e) {
            log.error("清除角色资源访问缓存失败: roleId={}", roleId, e);
        }
    }

    /**
     * 清除资源类型权限规则缓存
     */
    private void evictResourceTypePermissionRuleCache(String resourceType, Cache cache) {
        try {
            if (cache.getNativeCache() instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, ?> nativeCache = (Map<String, ?>) cache.getNativeCache();
                String resourcePrefix = resourceType + ":";
                nativeCache.keySet().removeIf(key -> key.toString().startsWith(resourcePrefix));
            }
        } catch (Exception e) {
            log.error("清除资源类型权限规则缓存失败: resourceType={}", resourceType, e);
        }
    }

    /**
     * 清除资源类型访问缓存
     */
    private void evictResourceTypeAccessCache(String resourceType, Cache cache) {
        try {
            if (cache.getNativeCache() instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, ?> nativeCache = (Map<String, ?>) cache.getNativeCache();
                nativeCache.keySet().removeIf(key -> key.toString().contains(":" + resourceType + ":"));
            }
        } catch (Exception e) {
            log.error("清除资源类型访问缓存失败: resourceType={}", resourceType, e);
        }
    }

    /**
     * 构建用户上下文Map
     */
    private Map<String, Object> buildUserContextMap(SysUser user) {
        Map<String, Object> context = new HashMap<>();
        context.put("currentUserId", user.getId());
        context.put("currentUserDeptId", user.getDeptId());
        context.put("currentUserOrgId", user.getOrgId());
        context.put("currentUserOrgPath", user.getOrgPath());
        context.put("currentUserOrgLevel", user.getOrgLevel());
        context.put("currentUserUsername", user.getUsername());
        context.put("currentUserRealname", user.getRealname());
        return context;
    }
}