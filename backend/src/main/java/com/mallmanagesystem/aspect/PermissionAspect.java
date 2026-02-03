package com.mallmanagesystem.aspect;

import com.mallmanagesystem.annotation.RequirePermission;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;

/**
 * 权限验证切面
 * 用于处理@RequirePermission注解的权限验证
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-03
 */
@Slf4j
@Aspect
@Component
public class PermissionAspect {

    @Autowired
    private JwtUtil jwtUtil;

    @Around("@annotation(com.mallmanagesystem.annotation.RequirePermission)")
    public Object checkPermission(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            // 获取注解信息
            RequirePermission annotation = getAnnotation(joinPoint);
            if (annotation == null) {
                return joinPoint.proceed();
            }

            // 执行权限检查
            if (!hasPermission(annotation, joinPoint)) {
                log.warn("权限验证失败: 用户={}, 方法={}",
                    getCurrentUsername(),
                    joinPoint.getSignature().getName());
                return Result.error("权限不足，拒绝访问");
            }

            // 执行原方法
            return joinPoint.proceed();
        } catch (Exception e) {
            log.error("权限验证异常", e);
            throw e;
        }
    }

    /**
     * 获取权限注解
     */
    private RequirePermission getAnnotation(ProceedingJoinPoint joinPoint) {
        try {
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            Method method = signature.getMethod();
            return method.getAnnotation(RequirePermission.class);
        } catch (Exception e) {
            log.error("获取权限注解失败", e);
            return null;
        }
    }

    /**
     * 检查权限
     */
    private boolean hasPermission(RequirePermission annotation, ProceedingJoinPoint joinPoint) {
        // 检查管理员权限
        if (annotation.admin() && !isAdmin()) {
            return false;
        }

        // 检查系统管理权限
        if (annotation.system() && !hasSystemManagePermission()) {
            return false;
        }

        // 检查指定权限
        if (!checkSpecificPermissions(annotation)) {
            return false;
        }

        // 检查资源权限
        if (!checkResourcePermission(annotation)) {
            return false;
        }

        // 检查数据权限
        if (!checkDataPermission(annotation, joinPoint)) {
            return false;
        }

        return true;
    }

    /**
     * 检查指定权限
     */
    private boolean checkSpecificPermissions(RequirePermission annotation) {
        String permission = annotation.value();
        String[] permissions = annotation.permissions();

        if (!permission.isEmpty()) {
            return hasPermission(permission);
        }

        if (permissions.length > 0) {
            if (annotation.mode() == RequirePermission.Mode.ALL) {
                return hasAllPermissions(permissions);
            } else {
                return hasAnyPermission(permissions);
            }
        }

        return true; // 如果没有指定权限，则通过
    }

    /**
     * 检查资源权限
     */
    private boolean checkResourcePermission(RequirePermission annotation) {
        String resource = annotation.resource();
        String operation = annotation.operation();

        if (!resource.isEmpty() && !operation.isEmpty()) {
            return checkResourcePermission(resource, operation);
        }

        return true;
    }

    /**
     * 检查数据权限
     */
    private boolean checkDataPermission(RequirePermission annotation, ProceedingJoinPoint joinPoint) {
        // 检查所有者权限
        if (annotation.owner()) {
            return checkOwnerPermission(joinPoint);
        }

        // 检查部门权限
        if (annotation.dept()) {
            return checkDeptPermission(joinPoint);
        }

        return true;
    }

    /**
     * 检查所有者权限
     */
    private boolean checkOwnerPermission(ProceedingJoinPoint joinPoint) {
        Long currentUserId = getCurrentUserId();
        if (currentUserId == null) {
            return false;
        }

        // 获取方法参数中的用户ID或数据所有者ID
        Long dataOwnerId = extractOwnerIdFromParameters(joinPoint);
        if (dataOwnerId != null) {
            return currentUserId.equals(dataOwnerId);
        }

        // 如果参数中没有所有者ID，则通过（可能是新增操作）
        return true;
    }

    /**
     * 检查部门权限
     */
    private boolean checkDeptPermission(ProceedingJoinPoint joinPoint) {
        Long currentUserDeptId = getCurrentUserDeptId();
        if (currentUserDeptId == null) {
            return false;
        }

        // 获取方法参数中的部门ID
        Long dataDeptId = extractDeptIdFromParameters(joinPoint);
        if (dataDeptId != null) {
            return canManageDept(dataDeptId);
        }

        // 如果参数中没有部门ID，则通过（可能是新增操作）
        return true;
    }

    /**
     * 从方法参数中提取所有者ID
     */
    private Long extractOwnerIdFromParameters(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Parameter[] parameters = signature.getMethod().getParameters();

        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            Object arg = args[i];

            if (arg == null) {
                continue;
            }

            // 检查参数名是否包含owner、userId等关键字
            String paramName = parameter.getName().toLowerCase();
            if (paramName.contains("userid") || paramName.contains("owner") ||
                paramName.contains("createby") || paramName.contains("updateby")) {

                if (arg instanceof Long) {
                    return (Long) arg;
                } else if (arg instanceof SysUser) {
                    return ((SysUser) arg).getId();
                }
            }

            // 检查参数类型
            String paramTypeName = parameter.getType().getSimpleName().toLowerCase();
            if (paramTypeName.contains("user") && arg instanceof SysUser) {
                return ((SysUser) arg).getId();
            }
        }

        return null;
    }

    /**
     * 从方法参数中提取部门ID
     */
    private Long extractDeptIdFromParameters(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Parameter[] parameters = signature.getMethod().getParameters();

        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            Object arg = args[i];

            if (arg == null) {
                continue;
            }

            // 检查参数名是否包含dept、department等关键字
            String paramName = parameter.getName().toLowerCase();
            if (paramName.contains("dept") || paramName.contains("department")) {
                if (arg instanceof Long) {
                    return (Long) arg;
                }
            }

            // 如果参数是SysUser，获取其部门ID
            if (arg instanceof SysUser) {
                return ((SysUser) arg).getDeptId();
            }
        }

        return null;
    }

    // ========== 基于JWT的权限验证方法 ==========

    /**
     * 获取当前请求的JWT Token
     */
    private String getCurrentToken() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return null;
            }

            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader(jwtUtil.getHeader());
            return jwtUtil.getTokenFromHeader(authHeader);
        } catch (Exception e) {
            log.error("获取JWT Token失败", e);
            return null;
        }
    }

    /**
     * 获取当前用户Token中的Claims
     */
    private io.jsonwebtoken.Claims getCurrentClaims() {
        try {
            String token = getCurrentToken();
            if (token == null) {
                return null;
            }
            return jwtUtil.getClaimsFromToken(token);
        } catch (Exception e) {
            log.error("获取JWT Claims失败", e);
            return null;
        }
    }

    /**
     * 获取当前用户名
     */
    private String getCurrentUsername() {
        try {
            io.jsonwebtoken.Claims claims = getCurrentClaims();
            return claims != null ? claims.get("username", String.class) : null;
        } catch (Exception e) {
            log.error("获取当前用户名失败", e);
            return null;
        }
    }

    /**
     * 获取当前用户ID
     */
    private Long getCurrentUserId() {
        try {
            io.jsonwebtoken.Claims claims = getCurrentClaims();
            return claims != null ? claims.get("userId", Long.class) : null;
        } catch (Exception e) {
            log.error("获取当前用户ID失败", e);
            return null;
        }
    }

    /**
     * 获取当前用户部门ID
     */
    private Long getCurrentUserDeptId() {
        try {
            io.jsonwebtoken.Claims claims = getCurrentClaims();
            // 从JWT中获取部门信息，如果有的话
            return claims != null ? claims.get("deptId", Long.class) : null;
        } catch (Exception e) {
            log.error("获取当前用户部门ID失败", e);
            return null;
        }
    }

    /**
     * 获取当前用户权限列表（从SecurityContext读取）
     */
    private List<String> getCurrentPermissions() {
        try {
            org.springframework.security.core.Authentication authentication =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getAuthorities() != null) {
                return authentication.getAuthorities().stream()
                        .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                        .filter(a -> !a.startsWith("ROLE_"))
                        .collect(java.util.stream.Collectors.toList());
            }
            return java.util.Collections.emptyList();
        } catch (Exception e) {
            log.error("获取当前用户权限失败", e);
            return java.util.Collections.emptyList();
        }
    }

    /**
     * 获取当前用户角色列表（从SecurityContext读取）
     */
    private List<String> getCurrentRoles() {
        try {
            org.springframework.security.core.Authentication authentication =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.getAuthorities() != null) {
                return authentication.getAuthorities().stream()
                        .map(org.springframework.security.core.GrantedAuthority::getAuthority)
                        .filter(a -> a.startsWith("ROLE_"))
                        .map(a -> a.substring(5))
                        .collect(java.util.stream.Collectors.toList());
            }
            return java.util.Collections.emptyList();
        } catch (Exception e) {
            log.error("获取当前用户角色失败", e);
            return java.util.Collections.emptyList();
        }
    }

    /**
     * 检查是否为管理员
     */
    private boolean isAdmin() {
        List<String> roles = getCurrentRoles();
        return roles.contains("admin") || roles.contains("ADMIN") || roles.contains("ROLE_ADMIN");
    }

    /**
     * 检查是否有系统管理权限
     */
    private boolean hasSystemManagePermission() {
        List<String> permissions = getCurrentPermissions();
        return permissions.contains("system:manage") ||
               permissions.contains("system:user:list") ||
               permissions.contains("system:role:list") ||
               permissions.contains("system:menu:list") ||
               permissions.contains("system:dept:list") ||
               isAdmin();
    }

    /**
     * 检查是否有指定权限
     */
    private boolean hasPermission(String permission) {
        List<String> permissions = getCurrentPermissions();
        return permissions.contains(permission) || isAdmin();
    }

    /**
     * 检查是否拥有所有指定权限
     */
    private boolean hasAllPermissions(String... permissions) {
        List<String> userPermissions = getCurrentPermissions();
        if (isAdmin()) {
            return true;
        }
        return Arrays.stream(permissions).allMatch(userPermissions::contains);
    }

    /**
     * 检查是否拥有任意一个指定权限
     */
    private boolean hasAnyPermission(String... permissions) {
        List<String> userPermissions = getCurrentPermissions();
        if (isAdmin()) {
            return true;
        }
        return Arrays.stream(permissions).anyMatch(userPermissions::contains);
    }

    /**
     * 检查资源权限
     */
    private boolean checkResourcePermission(String resource, String operation) {
        String permission = resource + ":" + operation;
        return hasPermission(permission);
    }

    /**
     * 检查是否可以管理部门
     */
    private boolean canManageDept(Long deptId) {
        // 管理员可以管理部门
        if (isAdmin()) {
            return true;
        }

        // 有部门管理权限的用户可以管理部门
        if (hasPermission("system:dept:manage") || hasPermission("system:dept:update")) {
            return true;
        }

        // 检查是否是本部门的数据
        Long currentUserDeptId = getCurrentUserDeptId();
        if (currentUserDeptId != null && currentUserDeptId.equals(deptId)) {
            return hasPermission("system:dept:update");
        }

        return false;
    }
}