package com.mallmanagesystem.service;

import java.util.List;

/**
 * 权限缓存服务接口
 * 提供用户权限的缓存查询和刷新功能
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public interface IPermissionCacheService {

    /**
     * 获取用户权限列表（优先从缓存查询）
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    List<String> getUserPermissions(Long userId);

    /**
     * 刷新用户权限缓存
     *
     * @param userId 用户ID
     * @return 刷新后的权限列表
     */
    List<String> refreshUserPermissions(Long userId);

    /**
     * 刷新角色权限缓存（该角色下所有用户）
     *
     * @param roleId 角色ID
     * @return 受影响的用户数
     */
    int refreshRolePermissions(Long roleId);

    /**
     * 清除所有权限缓存
     *
     * @return 是否清除成功
     */
    boolean clearAllPermissionsCache();

    /**
     * 清除用户权限缓存
     *
     * @param userId 用户ID
     * @return 是否清除成功
     */
    boolean clearUserPermissions(Long userId);
}
