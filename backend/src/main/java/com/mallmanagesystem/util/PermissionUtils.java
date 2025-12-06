package com.mallmanagesystem.util;

import com.mallmanagesystem.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 权限验证工具类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-03
 */
@Slf4j
@Component
public class PermissionUtils {

    /**
     * 获取当前登录用户
     *
     * @return 当前用户信息
     */
    public static SysUser getCurrentUser() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getPrincipal() instanceof SysUser) {
                return (SysUser) authentication.getPrincipal();
            }
            return null;
        } catch (Exception e) {
            log.error("获取当前用户失败", e);
            return null;
        }
    }

    /**
     * 获取当前用户ID
     *
     * @return 用户ID
     */
    public static Long getCurrentUserId() {
        SysUser user = getCurrentUser();
        return user != null ? user.getId() : null;
    }

    /**
     * 获取当前用户名
     *
     * @return 用户名
     */
    public static String getCurrentUsername() {
        SysUser user = getCurrentUser();
        return user != null ? user.getUsername() : null;
    }

    /**
     * 获取当前用户所属部门ID
     *
     * @return 部门ID
     */
    public static Long getCurrentUserDeptId() {
        SysUser user = getCurrentUser();
        return user != null ? user.getDeptId() : null;
    }

    /**
     * 检查当前用户是否有指定权限
     *
     * @param permission 权限标识
     * @return 是否有权限
     */
    public static boolean hasPermission(String permission) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                return false;
            }

            return authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals(permission));
        } catch (Exception e) {
            log.error("检查权限失败，权限：{}", permission, e);
            return false;
        }
    }

    /**
     * 检查当前用户是否有任意一个指定权限
     *
     * @param permissions 权限标识列表
     * @return 是否有任意权限
     */
    public static boolean hasAnyPermission(String... permissions) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                return false;
            }

            Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
            for (String permission : permissions) {
                if (authorities.stream().anyMatch(authority -> authority.getAuthority().equals(permission))) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            log.error("检查任意权限失败，权限：{}", String.join(",", permissions), e);
            return false;
        }
    }

    /**
     * 检查当前用户是否有所有指定权限
     *
     * @param permissions 权限标识列表
     * @return 是否拥有所有权限
     */
    public static boolean hasAllPermissions(String... permissions) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                return false;
            }

            Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
            for (String permission : permissions) {
                if (!authorities.stream().anyMatch(authority -> authority.getAuthority().equals(permission))) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.error("检查所有权限失败，权限：{}", String.join(",", permissions), e);
            return false;
        }
    }

    /**
     * 检查当前用户是否为管理员
     *
     * @return 是否为管理员
     */
    public static boolean isAdmin() {
        return hasPermission("admin") || hasAnyPermission("admin", "system:admin");
    }

    /**
     * 检查当前用户是否有系统管理权限
     *
     * @return 是否有系统管理权限
     */
    public static boolean hasSystemManagePermission() {
        return hasAnyPermission("system:user:list", "system:role:list", "system:menu:list", "system:dept:list");
    }

    /**
     * 检查当前用户是否可以管理指定用户
     * 管理员可以管理所有用户，普通用户只能管理自己
     *
     * @param targetUserId 目标用户ID
     * @return 是否可以管理
     */
    public static boolean canManageUser(Long targetUserId) {
        // 管理员可以管理所有用户
        if (isAdmin()) {
            return true;
        }

        // 只能管理自己
        Long currentUserId = getCurrentUserId();
        return currentUserId != null && currentUserId.equals(targetUserId);
    }

    /**
     * 检查当前用户是否可以查看指定部门的数据
     *
     * @param deptId 部门ID
     * @return 是否可以查看
     */
    public static boolean canViewDeptData(Long deptId) {
        // 管理员可以查看所有部门数据
        if (isAdmin()) {
            return true;
        }

        // 只能查看自己部门的数据
        Long currentUserDeptId = getCurrentUserDeptId();
        return currentUserDeptId != null && currentUserDeptId.equals(deptId);
    }

    /**
     * 检查当前用户是否可以管理指定部门
     * 管理员可以管理所有部门，普通用户只能管理自己所在的部门
     *
     * @param deptId 部门ID
     * @return 是否可以管理
     */
    public static boolean canManageDept(Long deptId) {
        // 管理员可以管理所有部门
        if (isAdmin()) {
            return true;
        }

        // 检查是否有部门管理权限
        if (!hasPermission("system:dept:edit")) {
            return false;
        }

        // 只能管理自己所在的部门
        Long currentUserDeptId = getCurrentUserDeptId();
        return currentUserDeptId != null && currentUserDeptId.equals(deptId);
    }

    /**
     * 获取当前用户的所有权限
     *
     * @return 权限列表
     */
    public static List<String> getCurrentUserPermissions() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null) {
                return Collections.emptyList();
            }

            return authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取当前用户权限失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 检查资源访问权限
     * 用于验证按钮级权限
     *
     * @param resourceType 资源类型（user, role, dept, menu等）
     * @param operation 操作类型（add, edit, delete, view等）
     * @return 是否有权限
     */
    public static boolean checkResourcePermission(String resourceType, String operation) {
        String permission = resourceType + ":" + operation;
        return hasPermission(permission);
    }

    /**
     * 检查数据访问权限
     * 用于验证数据级权限
     *
     * @param dataOwner 数据所有者ID（对于用户数据）
     * @param dataDeptId 数据所属部门ID（对于部门数据）
     * @return 是否有权限访问
     */
    public static boolean checkDataPermission(Long dataOwner, Long dataDeptId) {
        // 管理员可以访问所有数据
        if (isAdmin()) {
            return true;
        }

        Long currentUserId = getCurrentUserId();
        Long currentUserDeptId = getCurrentUserDeptId();

        // 检查是否是数据所有者
        if (currentUserId != null && currentUserId.equals(dataOwner)) {
            return true;
        }

        // 检查是否是同部门数据
        if (currentUserDeptId != null && dataDeptId != null && currentUserDeptId.equals(dataDeptId)) {
            return hasPermission("system:" + getCurrentResourceType() + ":dept:view");
        }

        return false;
    }

    /**
     * 获取当前操作的资源类型
     * 这里可以通过请求上下文或其他方式获取
     *
     * @return 资源类型
     */
    private static String getCurrentResourceType() {
        // TODO: 可以通过AOP或请求上下文获取当前操作的资源类型
        return "data";
    }

    /**
     * 权限验证结果
     */
    public static class PermissionResult {
        private final boolean success;
        private final String message;

        private PermissionResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public static PermissionResult success() {
            return new PermissionResult(true, "权限验证通过");
        }

        public static PermissionResult fail(String message) {
            return new PermissionResult(false, message);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }
    }
}