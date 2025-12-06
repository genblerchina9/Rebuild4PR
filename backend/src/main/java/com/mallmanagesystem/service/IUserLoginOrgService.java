package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.UserAvailableOrgsResponse;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUserLoginOrg;

import java.util.List;

/**
 * 用户登录组织权限服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
public interface IUserLoginOrgService {

    /**
     * 获取用户可登录的组织列表
     */
    UserAvailableOrgsResponse getUserAvailableOrgs(Long userId);

    /**
     * 为用户分配组织登录权限
     */
    boolean assignUserOrgPermission(Long userId, Long orgId, Boolean isDefault);

    /**
     * 批量为用户分配组织权限
     */
    boolean assignUserOrgPermissions(Long userId, List<Long> orgIds, Long defaultOrgId);

    /**
     * 移除用户组织登录权限
     */
    boolean removeUserOrgPermission(Long userId, Long orgId);

    /**
     * 批量移除用户组织权限
     */
    boolean removeUserOrgPermissions(Long userId, List<Long> orgIds);

    /**
     * 清除用户所有组织权限
     */
    boolean clearAllUserOrgPermissions(Long userId);

    /**
     * 设置用户默认登录组织
     */
    boolean setUserDefaultOrg(Long userId, Long orgId);

    /**
     * 获取用户默认登录组织
     */
    SysOrganization getUserDefaultOrg(Long userId);

    /**
     * 检查用户是否有组织登录权限
     */
    boolean hasUserOrgPermission(Long userId, Long orgId);

    /**
     * 根据组织ID获取有权限的用户列表
     */
    List<Long> getUserIdsByOrgId(Long orgId);

    /**
     * 获取用户在指定组织的权限范围
     */
    List<String> getUserOrgPermissionScopes(Long userId, Long orgId);

    /**
     * 验证用户组织权限
     */
    boolean validateUserOrgPermission(Long userId, Long orgId);

    /**
     * 更新用户组织权限信息
     */
    boolean updateUserOrgPermission(SysUserLoginOrg userLoginOrg);

    /**
     * 根据组织层级获取用户权限
     */
    List<SysOrganization> getUserOrgsByLevel(Long userId, Integer orgLevel);

    /**
     * 获取用户跨组织权限
     */
    List<SysOrganization> getUserCrossLevelOrgs(Long userId);

    /**
     * 检查组织权限继承关系
     */
    boolean checkOrgPermissionInheritance(Long userId, Long parentOrgId, Long childOrgId);

    /**
     * 同步用户组织权限变更
     */
    boolean syncUserOrgPermissionChange(Long userId, Long oldOrgId, Long newOrgId);

    /**
     * 获取用户组织权限变更历史
     */
    List<SysUserLoginOrg> getUserOrgPermissionHistory(Long userId, int limit);

    /**
     * 批量设置用户组织权限状态
     */
    boolean batchUpdateUserOrgPermissionStatus(List<Long> userIds, Long orgId, Integer status);
}