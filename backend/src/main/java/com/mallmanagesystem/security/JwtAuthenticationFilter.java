package com.mallmanagesystem.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * JWT认证过滤器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                  FilterChain filterChain) throws ServletException, IOException {

        String method = request.getMethod();
        String path = request.getRequestURI();
        log.debug("JWT过滤器处理请求: {} {}", method, path);

        try {
            // 获取JWT token
            String jwt = getJwtFromRequest(request);
            log.debug("从请求中获取JWT token: {}", StringUtils.hasText(jwt) ? "存在" : "不存在");

            if (StringUtils.hasText(jwt)) {
                // 验证token并设置认证信息
                if (jwtService.validateToken(jwt)) {
                    Claims claims = jwtService.parseToken(jwt);

                    String username = claims.get("username", String.class);
                    Long userId = claims.get("userId", Long.class);
                    log.debug("JWT解析成功: username={}, userId={}", username, userId);

                    // 获取权限信息
                    List<String> permissions = new ArrayList<>();

                    // 从permissions字段获取权限
                    Object permissionsObj = claims.get("permissions");
                    log.debug("JWT permissions字段原始值: {}, 类型: {}", permissionsObj, permissionsObj != null ? permissionsObj.getClass().getSimpleName() : "null");

                    if (permissionsObj instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<String> permissionsList = (List<String>) permissionsObj;
                        permissions.addAll(permissionsList);
                        log.debug("从List格式解析到权限: {}", permissionsList);
                    } else if (permissionsObj instanceof String) {
                        // 如果是字符串，按逗号分割
                        String permissionsStr = (String) permissionsObj;
                        log.debug("JWT permissions字符串: [{}]", permissionsStr);
                        if (!permissionsStr.trim().isEmpty()) {
                            permissions = Arrays.asList(permissionsStr.split(","));
                            log.debug("按逗号分割后权限: {}", permissions);
                        }
                    }

                    // 始终从authorities字段加载角色（加ROLE_前缀），与permissions并存
                    Object authoritiesObj = claims.get("authorities");
                    if (authoritiesObj instanceof List) {
                        @SuppressWarnings("unchecked")
                        List<String> authoritiesList = (List<String>) authoritiesObj;
                        for (String role : authoritiesList) {
                            String roleAuthority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                            if (!permissions.contains(roleAuthority)) {
                                permissions.add(roleAuthority);
                            }
                        }
                        log.debug("从authorities字段加载角色: {}", authoritiesList);
                    } else if (authoritiesObj instanceof String) {
                        String authoritiesStr = (String) authoritiesObj;
                        if (!authoritiesStr.trim().isEmpty()) {
                            for (String role : authoritiesStr.split(",")) {
                                String roleAuthority = role.startsWith("ROLE_") ? role : "ROLE_" + role;
                                if (!permissions.contains(roleAuthority)) {
                                    permissions.add(roleAuthority);
                                }
                            }
                        }
                    }

                    // JWT中没有权限信息时，从数据库加载
                    if (permissions.isEmpty() && userId != null) {
                        log.debug("JWT中无权限信息，从数据库加载用户权限, userId={}", userId);
                        try {
                            List<String> dbPermissions = sysUserMapper.selectPermissionsByUserId(userId);
                            List<String> dbRoles = sysUserMapper.selectRolesByUserId(userId);
                            if (dbPermissions != null && !dbPermissions.isEmpty()) {
                                permissions = new ArrayList<>(dbPermissions);
                            }
                            // 将角色也加入权限列表，以ROLE_前缀标识
                            if (dbRoles != null && !dbRoles.isEmpty()) {
                                for (String role : dbRoles) {
                                    permissions.add("ROLE_" + role);
                                }
                            }
                            log.info("从数据库加载权限成功: userId={}, 权限数={}, 角色数={}",
                                    userId, dbPermissions != null ? dbPermissions.size() : 0,
                                    dbRoles != null ? dbRoles.size() : 0);
                        } catch (Exception e) {
                            log.error("从数据库加载权限失败: userId={}", userId, e);
                        }
                    }

                    // admin角色自动拥有所有权限，加载系统全部权限标识
                    boolean isAdmin = permissions.stream()
                            .anyMatch(p -> "ROLE_admin".equals(p) || "ROLE_ADMIN".equals(p));
                    if (isAdmin) {
                        try {
                            List<String> allPermissions = sysUserMapper.selectAllPermissions();
                            if (allPermissions != null) {
                                for (String perm : allPermissions) {
                                    if (!permissions.contains(perm)) {
                                        permissions.add(perm);
                                    }
                                }
                                log.info("admin角色加载全部权限: 共{}个", allPermissions.size());
                            }
                        } catch (Exception e) {
                            log.error("admin角色加载全部权限失败", e);
                        }
                    }

                    List<SimpleGrantedAuthority> grantedAuthorities = permissions.stream()
                            .map(SimpleGrantedAuthority::new)
                            .collect(Collectors.toList());

                    // 创建LoginUser对象，包含JWT中的组织信息
                    LoginUser loginUser = new LoginUser(userId, username, grantedAuthorities);
                    // 从JWT中提取组织信息
                    Object orgIdObj = claims.get("orgId");
                    if (orgIdObj != null) {
                        loginUser.setOrgId(Long.valueOf(orgIdObj.toString()));
                    }
                    Object deptIdObj = claims.get("deptId");
                    if (deptIdObj != null) {
                        loginUser.setDeptId(Long.valueOf(deptIdObj.toString()));
                    }
                    Object orgLevelObj = claims.get("orgLevel");
                    if (orgLevelObj != null) {
                        loginUser.setOrgLevel(Integer.valueOf(orgLevelObj.toString()));
                    }
                    Object orgNameObj = claims.get("orgName");
                    if (orgNameObj != null) {
                        loginUser.setOrgName(orgNameObj.toString());
                    }
                    Object orgCodeObj = claims.get("orgCode");
                    if (orgCodeObj != null) {
                        loginUser.setOrgCode(orgCodeObj.toString());
                    }
                    Object orgPathObj = claims.get("orgPath");
                    if (orgPathObj != null) {
                        loginUser.setOrgPath(orgPathObj.toString());
                    }

                    // 加载dataScope提示值（实际过滤时从DB实时读取）
                    try {
                        Object dataScopeObj = claims.get("dataScope");
                        if (dataScopeObj != null) {
                            loginUser.setDataScope(dataScopeObj.toString());
                        } else {
                            // JWT中没有时从DB查
                            List<SysRole> roles = sysRoleMapper.selectRolesByUserId(userId);
                            String minScope = "5";
                            if (roles != null) {
                                for (SysRole role : roles) {
                                    if (role.getDataScope() != null && role.getDataScope().compareTo(minScope) < 0) {
                                        minScope = role.getDataScope();
                                    }
                                }
                            }
                            loginUser.setDataScope(minScope);
                        }
                    } catch (Exception e) {
                        log.debug("加载数据范围提示失败 userId={}", userId);
                        loginUser.setDataScope("5");
                    }

                    // 创建认证对象
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(loginUser, null, grantedAuthorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 设置到SecurityContext
                    SecurityContextHolder.getContext().setAuthentication(authentication);

                    log.info("JWT认证成功: username={}, userId={}, uri={}, 权限数量={}", username, userId, path, grantedAuthorities.size());
                    log.debug("用户权限列表: {}", grantedAuthorities.stream().map(GrantedAuthority::getAuthority).collect(Collectors.joining(", ")));

                    // 检查是否包含菜单权限
                    boolean hasMenuPermission = grantedAuthorities.stream()
                        .anyMatch(auth -> "system:menu:list".equals(auth.getAuthority()));
                    log.debug("用户是否有system:menu:list权限: {}", hasMenuPermission);
                } else {
                    log.warn("JWT token验证失败: {}", path);
                }
            } else {
                log.debug("请求未包含JWT token: {} {}", method, path);
            }
        } catch (JwtException ex) {
            log.error("JWT token解析失败: {} - {}", path, ex.getMessage());
            // 清除可能存在的认证信息
            SecurityContextHolder.clearContext();
        } catch (Exception ex) {
            log.error("JWT认证过程中发生错误: {} - {}", path, ex.getMessage(), ex);
            // 清除可能存在的认证信息
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 从请求中获取JWT token
     */
    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken == null) {
            return null;
        }
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        String path = request.getRequestURI();
        // 添加调试日志
        log.debug("JWT过滤器检查路径: {}", path);

        // 跳过这些路径的JWT认证（考虑context-path）
        // 注意：/api/mobile/wx/unbind 解绑接口需要JWT认证，所以不在跳过列表中
        boolean shouldSkip = path.startsWith("/api/auth/login") ||
                           path.startsWith("/api/auth/refresh") ||
                           path.startsWith("/api/auth/validate") ||
                           path.equals("/api/health") ||
                           path.startsWith("/api/actuator/") ||
                           path.startsWith("/api/swagger-ui/") ||
                           path.startsWith("/api/v3/api-docs/") ||
                           path.startsWith("/api/webjars/") ||
                           path.startsWith("/api/swagger-resources/") ||
                           path.equals("/api/sse/subscribe") ||
                           path.startsWith("/database-fix/") ||
                           path.startsWith("/test/") ||
                           path.startsWith("/simple/") ||
                           path.startsWith("/rm-simple/") ||
                           path.equals("/api/error");

        log.debug("JWT过滤器是否跳过路径 {}: {}", path, shouldSkip);
        return shouldSkip;
    }
}