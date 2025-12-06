package com.mallmanagesystem.service;

import java.util.Set;
import java.util.List;

/**
 * 权限缓存管理器接口
 * 负责权限相关数据的缓存管理，提升权限检查性能
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
public interface IPermissionCacheManager {

    /**
     * 缓存用户权限矩阵
     *
     * @param userId 用户ID
     * @param permissions 权限矩阵数据
     */
    void cacheUserPermissionMatrix(Long userId, Object permissions);

    /**
     * 获取缓存的用户权限矩阵
     *
     * @param userId 用户ID
     * @return 权限矩阵数据，如果不存在则返回null
     */
    Object getCachedUserPermissionMatrix(Long userId);

    /**
     * 缓存角色权限矩阵
     *
     * @param roleId 角色ID
     * @param permissions 权限矩阵数据
     */
    void cacheRolePermissionMatrix(Long roleId, Object permissions);

    /**
     * 获取缓存的角色权限矩阵
     *
     * @param roleId 角色ID
     * @return 权限矩阵数据，如果不存在则返回null
     */
    Object getCachedRolePermissionMatrix(Long roleId);

    /**
     * 缓存权限规则
     *
     * @param resourceType 资源类型
     * @param scopeType 权限范围类型
     * @param rule 权限规则数据
     */
    void cachePermissionRule(String resourceType, Integer scopeType, Object rule);

    /**
     * 获取缓存的权限规则
     *
     * @param resourceType 资源类型
     * @param scopeType 权限范围类型
     * @return 权限规则数据，如果不存在则返回null
     */
    Object getCachedPermissionRule(String resourceType, Integer scopeType);

    /**
     * 缓存用户上下文信息
     *
     * @param userId 用户ID
     * @param context 用户上下文数据
     */
    void cacheUserContext(Long userId, Object context);

    /**
     * 获取缓存的用户上下文信息
     *
     * @param userId 用户ID
     * @return 用户上下文数据，如果不存在则返回null
     */
    Object getCachedUserContext(Long userId);

    /**
     * 缓存用户可访问资源ID列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param resourceIds 资源ID列表
     */
    void cacheAccessibleResourceIds(Long userId, String resourceType, String operationType, List<Long> resourceIds);

    /**
     * 获取缓存的用户可访问资源ID列表
     *
     * @param userId 用户ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 资源ID列表，如果不存在则返回null
     */
    List<Long> getCachedAccessibleResourceIds(Long userId, String resourceType, String operationType);

    /**
     * 缓存角色可访问资源ID列表
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @param resourceIds 资源ID列表
     */
    void cacheRoleAccessibleResourceIds(Long roleId, String resourceType, String operationType, List<Long> resourceIds);

    /**
     * 获取缓存的角色可访问资源ID列表
     *
     * @param roleId 角色ID
     * @param resourceType 资源类型
     * @param operationType 操作类型
     * @return 资源ID列表，如果不存在则返回null
     */
    List<Long> getCachedRoleAccessibleResourceIds(Long roleId, String resourceType, String operationType);

    /**
     * 缓存用户所属的角色ID列表
     *
     * @param userId 用户ID
     * @param roleIds 角色ID列表
     */
    void cacheUserRoles(Long userId, List<Long> roleIds);

    /**
     * 获取缓存的用户所属角色ID列表
     *
     * @param userId 用户ID
     * @return 角色ID列表，如果不存在则返回null
     */
    List<Long> getCachedUserRoles(Long userId);

    /**
     * 清除用户相关的所有缓存
     *
     * @param userId 用户ID
     */
    void evictUserCache(Long userId);

    /**
     * 清除角色相关的所有缓存
     *
     * @param roleId 角色ID
     */
    void evictRoleCache(Long roleId);

    /**
     * 清除权限规则相关的缓存
     *
     * @param resourceType 资源类型，如果为null则清除所有权限规则缓存
     * @param scopeType 权限范围类型，如果为null则清除指定资源类型的所有权限规则缓存
     */
    void evictPermissionRuleCache(String resourceType, Integer scopeType);

    /**
     * 清除资源相关的缓存
     *
     * @param resourceType 资源类型，如果为null则清除所有资源类型相关的缓存
     */
    void evictResourceTypeCache(String resourceType);

    /**
     * 清除所有权限缓存
     */
    void evictAllCache();

    /**
     * 获取缓存统计信息
     *
     * @return 缓存统计信息
     */
    CacheStats getCacheStats();

    /**
     * 预热权限缓存
     * 为指定用户预加载常用权限数据到缓存中
     *
     * @param userId 用户ID
     */
    void warmupUserCache(Long userId);

    /**
     * 预热角色权限缓存
     * 为指定角色预加载常用权限数据到缓存中
     *
     * @param roleId 角色ID
     */
    void warmupRoleCache(Long roleId);

    /**
     * 检查缓存是否可用
     *
     * @return 缓存是否可用
     */
    boolean isCacheAvailable();

    /**
     * 缓存统计信息
     */
    class CacheStats {
        private final long userPermissionCacheSize;
        private final long rolePermissionCacheSize;
        private final long permissionRuleCacheSize;
        private final long userContextCacheSize;
        private final long resourceAccessCacheSize;
        private final long userRoleCacheSize;
        private final long totalCacheSize;
        private final long hitCount;
        private final long missCount;
        private final double hitRate;

        public CacheStats(long userPermissionCacheSize, long rolePermissionCacheSize,
                         long permissionRuleCacheSize, long userContextCacheSize,
                         long resourceAccessCacheSize, long userRoleCacheSize,
                         long hitCount, long missCount) {
            this.userPermissionCacheSize = userPermissionCacheSize;
            this.rolePermissionCacheSize = rolePermissionCacheSize;
            this.permissionRuleCacheSize = permissionRuleCacheSize;
            this.userContextCacheSize = userContextCacheSize;
            this.resourceAccessCacheSize = resourceAccessCacheSize;
            this.userRoleCacheSize = userRoleCacheSize;
            this.totalCacheSize = userPermissionCacheSize + rolePermissionCacheSize +
                                permissionRuleCacheSize + userContextCacheSize +
                                resourceAccessCacheSize + userRoleCacheSize;
            this.hitCount = hitCount;
            this.missCount = missCount;
            this.hitRate = (hitCount + missCount) > 0 ? (double) hitCount / (hitCount + missCount) : 0.0;
        }

        // Getters
        public long getUserPermissionCacheSize() { return userPermissionCacheSize; }
        public long getRolePermissionCacheSize() { return rolePermissionCacheSize; }
        public long getPermissionRuleCacheSize() { return permissionRuleCacheSize; }
        public long getUserContextCacheSize() { return userContextCacheSize; }
        public long getResourceAccessCacheSize() { return resourceAccessCacheSize; }
        public long getUserRoleCacheSize() { return userRoleCacheSize; }
        public long getTotalCacheSize() { return totalCacheSize; }
        public long getHitCount() { return hitCount; }
        public long getMissCount() { return missCount; }
        public double getHitRate() { return hitRate; }

        @Override
        public String toString() {
            return String.format("CacheStats{totalSize=%d, hitRate=%.2f%%, hits=%d, misses=%d}",
                    totalCacheSize, hitRate * 100, hitCount, missCount);
        }
    }
}