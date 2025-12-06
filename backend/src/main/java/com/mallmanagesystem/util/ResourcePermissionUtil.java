package com.mallmanagesystem.util;

import com.mallmanagesystem.service.IResourceDepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * 资源权限验证工具类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@Component
@RequiredArgsConstructor
public class ResourcePermissionUtil {

    private final IResourceDepartmentService resourceDepartmentService;

    /**
     * 检查用户是否有资源查看权限
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @return 是否有权限
     */
    public boolean hasViewPermission(Authentication authentication, String resourceType, Long resourceId) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, "VIEW");
    }

    /**
     * 检查用户是否有资源编辑权限
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @return 是否有权限
     */
    public boolean hasEditPermission(Authentication authentication, String resourceType, Long resourceId) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, "EDIT");
    }

    /**
     * 检查用户是否有资源删除权限
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @return 是否有权限
     */
    public boolean hasDeletePermission(Authentication authentication, String resourceType, Long resourceId) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, "DELETE");
    }

    /**
     * 检查用户是否有资源分配权限
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @return 是否有权限
     */
    public boolean hasAssignPermission(Authentication authentication, String resourceType, Long resourceId) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, "ASSIGN");
    }

    /**
     * 检查用户是否有资源审批权限
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @return 是否有权限
     */
    public boolean hasApprovePermission(Authentication authentication, String resourceType, Long resourceId) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, "APPROVE");
    }

    /**
     * 检查用户是否有资源租赁权限
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @return 是否有权限
     */
    public boolean hasRentPermission(Authentication authentication, String resourceType, Long resourceId) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, "RENT");
    }

    /**
     * 获取用户可访问的资源ID列表
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @return 可访问的资源ID列表
     */
    public java.util.List<Long> getAccessibleResources(Authentication authentication, String resourceType) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        return resourceDepartmentService.getUserAccessibleResources(userId, resourceType);
    }

    /**
     * 验证用户是否有权限访问指定资源，如果没有权限则抛出异常
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @param permissionType 权限类型
     * @throws com.mallmanagesystem.common.BusinessException 如果没有权限
     */
    public void validatePermission(Authentication authentication, String resourceType,
                                  Long resourceId, String permissionType) {
        Long userId = SecurityUtils.getCurrentUserId(authentication);
        boolean hasPermission = resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, permissionType);

        if (!hasPermission) {
            throw com.mallmanagesystem.common.BusinessException.unauthorized("您没有权限执行此操作");
        }
    }

    /**
     * 验证用户是否有权限访问指定资源，如果没有权限则抛出异常（默认查看权限）
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @throws com.mallmanagesystem.common.BusinessException 如果没有权限
     */
    public void validateViewPermission(Authentication authentication, String resourceType, Long resourceId) {
        validatePermission(authentication, resourceType, resourceId, "VIEW");
    }

    /**
     * 验证用户是否有权限编辑指定资源，如果没有权限则抛出异常
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @throws com.mallmanagesystem.common.BusinessException 如果没有权限
     */
    public void validateEditPermission(Authentication authentication, String resourceType, Long resourceId) {
        validatePermission(authentication, resourceType, resourceId, "EDIT");
    }

    /**
     * 验证用户是否有权限删除指定资源，如果没有权限则抛出异常
     *
     * @param authentication 当前用户认证信息
     * @param resourceType  资源类型
     * @param resourceId    资源ID
     * @throws com.mallmanagesystem.common.BusinessException 如果没有权限
     */
    public void validateDeletePermission(Authentication authentication, String resourceType, Long resourceId) {
        validatePermission(authentication, resourceType, resourceId, "DELETE");
    }
}