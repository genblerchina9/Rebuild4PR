package com.mallmanagesystem.util;

import com.mallmanagesystem.security.LoginUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;

/**
 * Security工具类
 * 提供统一的用户信息和权限获取方法
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@Slf4j
public class SecurityUtils {

    /**
     * 获取当前登录用户ID
     *
     * @param authentication 当前用户认证信息
     * @return 用户ID
     */
    public static Long getCurrentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }

        try {
            Object principal = authentication.getPrincipal();

            // 从JWT Token解析的Claims中获取用户信息
            if (principal instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> claims = (Map<String, Object>) principal;
                return extractUserIdFromClaims(claims);
            }

            // 从Authentication的Details中获取
            Object details = authentication.getDetails();
            if (details instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> detailsMap = (Map<String, Object>) details;
                return extractUserIdFromClaims(detailsMap);
            }

            // 处理其他类型的principal
            if (principal instanceof String) {
                try {
                    return Long.parseLong((String) principal);
                } catch (NumberFormatException e) {
                    log.debug("无法将principal转换为Long: {}", principal);
                }
            } else if (principal instanceof Number) {
                return ((Number) principal).longValue();
            } else if (principal instanceof LoginUser) {
                // 直接从LoginUser获取userId
                return ((LoginUser) principal).getUserId();
            } else if (principal instanceof UserDetails) {
                // 如果是UserDetails，需要从其他方式获取用户ID
                String username = ((UserDetails) principal).getUsername();
                return getUserIdFromUsername(username);
            }

        } catch (Exception e) {
            log.error("获取用户ID失败: {}", e.getMessage(), e);
        }

        return null;
    }

    /**
     * 获取当前登录用户ID
     *
     * @return 用户ID
     */
    public static Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return getCurrentUserId(authentication);
    }

    /**
     * 获取当前登录用户名
     *
     * @return 用户名
     */
    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }

        return authentication.getName();
    }

    /**
     * 获取当前认证信息
     *
     * @return Authentication
     */
    public static Authentication getCurrentAuthentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    /**
     * 检查当前用户是否已认证
     *
     * @return 是否已认证
     */
    public static boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal());
    }

    /**
     * 检查当前用户是否有指定权限
     *
     * @param authority 权限标识
     * @return 是否有权限
     */
    public static boolean hasAuthority(String authority) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                return authentication.getAuthorities().stream()
                        .anyMatch(auth -> auth.getAuthority().equals(authority));
            }
        } catch (Exception e) {
            log.error("检查用户权限失败: {}", e.getMessage(), e);
        }
        return false;
    }

    /**
     * 检查当前用户是否是超级管理员
     *
     * @return 是否是超级管理员
     */
    public static boolean isSuperAdmin() {
        return hasAuthority("ROLE_ADMIN") || hasAuthority("ROLE_admin") || hasAuthority("admin");
    }

    /**
     * 获取当前用户的组织ID
     *
     * @return 组织ID
     */
    public static Long getCurrentOrgId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getOrgId();
                }
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractLongFromClaims(claims, "orgId");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户组织ID失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户的部门ID
     *
     * @return 部门ID
     */
    public static Long getCurrentDeptId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getDeptId();
                }
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractLongFromClaims(claims, "deptId");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户部门ID失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户的商户ID（小程序端使用）
     *
     * @return 商户ID
     */
    public static Long getCurrentMerchantId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractLongFromClaims(claims, "merchantId");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户商户ID失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户的所有权限
     *
     * @return 权限列表
     */
    public static List<String> getCurrentUserPermissions() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    Object permissions = claims.get("permissions");
                    if (permissions instanceof List) {
                        return (List<String>) permissions;
                    }
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户权限失败: {}", e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    /**
     * 获取当前用户的所有角色
     *
     * @return 角色列表
     */
    public static List<String> getCurrentUserRoles() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    Object authorities = claims.get("authorities");
                    if (authorities instanceof List) {
                        return (List<String>) authorities;
                    }
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户角色失败: {}", e.getMessage(), e);
        }
        return new ArrayList<>();
    }

    /**
     * 获取当前用户组织层级
     *
     * @return 组织层级
     */
    public static Integer getCurrentOrgLevel() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getOrgLevel();
                }
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractIntegerFromClaims(claims, "orgLevel");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户组织层级失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户组织路径
     *
     * @return 组织路径
     */
    public static String getCurrentOrgPath() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getOrgPath();
                }
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractStringFromClaims(claims, "orgPath");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户组织路径失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户组织名称
     *
     * @return 组织名称
     */
    public static String getCurrentOrgName() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getOrgName();
                }
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractStringFromClaims(claims, "orgName");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户组织名称失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户组织编码
     *
     * @return 组织编码
     */
    public static String getCurrentOrgCode() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof LoginUser) {
                    return ((LoginUser) principal).getOrgCode();
                }
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractStringFromClaims(claims, "orgCode");
                }
            }
        } catch (Exception e) {
            log.error("获取当前用户组织编码失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 获取当前用户当前组织权限范围
     *
     * @return 当前组织权限范围
     */
    public static List<String> getCurrentOrgPermissions() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    Object currentOrgPermissions = claims.get("currentOrgPermissions");
                    if (currentOrgPermissions instanceof List) {
                        return (List<String>) currentOrgPermissions;
                    }
                }
            }
        } catch (Exception e) {
            log.error("异常堆栈", e);
            log.error("获取当前用户组织权限范围失败: {}", e.getMessage());
        }
        return new ArrayList<>();
    }

    /**
     * 获取JWT Token过期时间
     *
     * @return 过期时间戳
     */
    public static Long getTokenExpirationTime() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> claims = (Map<String, Object>) principal;
                    return extractLongFromClaims(claims, "exp");
                }
            }
        } catch (Exception e) {
            log.error("获取Token过期时间失败: {}", e.getMessage(), e);
        }
        return null;
    }

    /**
     * 检查Token是否即将过期（30分钟内）
     *
     * @return 是否即将过期
     */
    public static boolean isTokenExpiringSoon() {
        try {
            Long expirationTime = getTokenExpirationTime();
            if (expirationTime != null) {
                long currentTime = System.currentTimeMillis() / 1000;
                long thirtyMinutesInSeconds = 30 * 60;
                return (expirationTime - currentTime) <= thirtyMinutesInSeconds;
            }
        } catch (Exception e) {
            log.error("检查Token是否即将过期失败: {}", e.getMessage(), e);
        }
        return false;
    }

    // =================== 私有辅助方法 ===================

    /**
     * 从Claims中提取用户ID
     */
    private static Long extractUserIdFromClaims(Map<String, Object> claims) {
        try {
            // 尝试多种可能的用户ID字段名
            String[] userIdFields = {"userId", "user_id", "id", "sub"};

            for (String field : userIdFields) {
                Object userId = claims.get(field);
                if (userId != null) {
                    if (userId instanceof Long) {
                        return (Long) userId;
                    } else if (userId instanceof Integer) {
                        return ((Integer) userId).longValue();
                    } else if (userId instanceof String) {
                        try {
                            return Long.parseLong((String) userId);
                        } catch (NumberFormatException e) {
                            log.debug("无法将用户ID字段{}转换为Long: {}", field, userId);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("从Claims中提取用户ID失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 从Claims中提取Long类型字段
     */
    private static Long extractLongFromClaims(Map<String, Object> claims, String fieldName) {
        try {
            Object value = claims.get(fieldName);
            if (value != null) {
                if (value instanceof Long) {
                    return (Long) value;
                } else if (value instanceof Integer) {
                    return ((Integer) value).longValue();
                } else if (value instanceof String) {
                    try {
                        return Long.parseLong((String) value);
                    } catch (NumberFormatException e) {
                        log.debug("无法将字段{}转换为Long: {}", fieldName, value);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("从Claims中提取字段{}失败: {}", fieldName, e.getMessage());
        }
        return null;
    }

    /**
     * 从Claims中提取Integer类型字段
     */
    private static Integer extractIntegerFromClaims(Map<String, Object> claims, String fieldName) {
        try {
            Object value = claims.get(fieldName);
            if (value != null) {
                if (value instanceof Integer) {
                    return (Integer) value;
                } else if (value instanceof Long) {
                    return ((Long) value).intValue();
                } else if (value instanceof String) {
                    try {
                        return Integer.parseInt((String) value);
                    } catch (NumberFormatException e) {
                        log.debug("无法将字段{}转换为Integer: {}", fieldName, value);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("从Claims中提取字段{}失败: {}", fieldName, e.getMessage());
        }
        return null;
    }

    /**
     * 从Claims中提取String类型字段
     */
    private static String extractStringFromClaims(Map<String, Object> claims, String fieldName) {
        try {
            Object value = claims.get(fieldName);
            if (value != null) {
                if (value instanceof String) {
                    return (String) value;
                } else {
                    return value.toString();
                }
            }
        } catch (Exception e) {
            log.warn("从Claims中提取字段{}失败: {}", fieldName, e.getMessage());
        }
        return null;
    }

    /**
     * 通过用户名获取用户ID
     */
    private static Long getUserIdFromUsername(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }

        try {
            // 这里暂时返回null，在实际使用中可以通过依赖注入方式获取
            // 或者改进为通过SpringContextHolder获取ApplicationContext
            log.debug("通过用户名查询用户ID功能待实现: {}", username);
            return null;
        } catch (Exception e) {
            log.error("通过用户名查询用户ID失败: {}", e.getMessage());
            return null;
        }
    }
}