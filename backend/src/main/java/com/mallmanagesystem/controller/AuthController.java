package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.LoginRequest;
import com.mallmanagesystem.dto.LoginResponse;
import com.mallmanagesystem.dto.RefreshTokenRequest;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.security.LoginRateLimiter;
import com.mallmanagesystem.service.ILoginService;
import com.mallmanagesystem.service.IOrganizationService;
import com.mallmanagesystem.util.JwtUtil;
import com.mallmanagesystem.annotation.Log;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 认证控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final ILoginService loginService;
    private final JwtUtil jwtUtil;
    private final IOrganizationService organizationService;
    private final LoginRateLimiter loginRateLimiter;

    /**
     * 获取启用的组织列表（公开接口，用于登录页组织选择）
     */
    @GetMapping("/organizations")
    public Result<List<Map<String, Object>>> listActiveOrganizations() {
        try {
            SysOrganization query = new SysOrganization();
            query.setStatus(1);
            List<SysOrganization> orgs = organizationService.listOrgs(query);
            List<Map<String, Object>> result = orgs.stream().map(org -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", org.getId());
                map.put("orgName", org.getOrgName());
                map.put("orgLevel", org.getOrgLevel());
                return map;
            }).collect(Collectors.toList());
            return Result.success(result);
        } catch (Exception e) {
            log.error("获取组织列表失败", e);
            return Result.error("获取组织列表失败");
        }
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    @Log(module = "认证管理", function = "用户认证", description = "用户登录", businessType = Log.BusinessType.LOGIN, saveResponseData = true)
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest loginRequest, HttpServletRequest request) {
        String clientIp = getClientIp(request);
        String username = loginRequest.getUsername();
        log.info("用户登录尝试 - 用户名: {}, 客户端IP: {}", username, clientIp);

        // 入参基础校验（先做，避免空用户名进入限流统计）
        if (!StringUtils.hasText(username)) {
            throw BusinessException.validateFailed("用户名不能为空");
        }
        if (!StringUtils.hasText(loginRequest.getPassword())) {
            throw BusinessException.validateFailed("密码不能为空");
        }

        // 限流与锁定前置检查
        LoginRateLimiter.CheckResult check = loginRateLimiter.check(username, clientIp);
        if (!check.isAllowed()) {
            log.warn("登录限流命中 - 用户名: {}, IP: {}, locked={}, 原因: {}",
                username, clientIp, check.isLocked(), check.getMessage());
            // 用 429 而非 401：前端把 401 当成"登录态过期"会强制登出
            throw BusinessException.tooManyRequests(check.getMessage());
        }

        try {
            LoginResponse response = loginService.login(loginRequest);

            // 登录成功：清零该账号的失败计数
            loginRateLimiter.recordSuccess(username);

            log.info("用户登录成功 - 用户名: {}, 用户ID: {}, 客户端IP: {}",
                username, response.getUserId(), clientIp);

            return Result.success("登录成功", response);
        } catch (BusinessException e) {
            // 业务异常视为凭证错误，累加失败计数
            loginRateLimiter.recordFailure(username);
            log.warn("用户登录失败 - 用户名: {}, 客户端IP: {}, 错误: {}",
                username, clientIp, e.getMessage());
            throw e;
        } catch (Exception e) {
            loginRateLimiter.recordFailure(username);
            log.error("用户登录异常 - 用户名: {}, 客户端IP: {}", username, clientIp, e);
            throw new BusinessException("登录失败，请稍后重试");
        }
    }

    /**
     * 用户登出
     */
    @PostMapping("/logout")
    @Log(module = "认证管理", function = "用户登出", description = "用户登出", businessType = Log.BusinessType.LOGOUT, operationType = "LOGOUT")
    public Result<Void> logout(HttpServletRequest request) {
        String clientIp = getClientIp(request);
        String token = getTokenFromRequest(request);

        try {
            if (token != null) {
                // 尝试获取用户名用于日志记录，Token过期也允许登出
                String username = null;
                try {
                    username = jwtUtil.getUsernameFromToken(token);
                } catch (Exception e) {
                    log.debug("登出时Token解析失败（可能已过期）: {}", e.getMessage());
                }
                log.info("用户登出 - 用户名: {}, 客户端IP: {}", username != null ? username : "unknown", clientIp);

                // 实现Token黑名单机制（简化版本，使用Redis存储黑名单）
                loginService.logout();
            } else {
                log.warn("用户登出尝试 - Token为空, 客户端IP: {}", clientIp);
            }
            return Result.success("登出成功");
        } catch (Exception e) {
            log.error("用户登出异常 - 客户端IP: {}", clientIp, e);
            // 即使登出过程出现异常，也返回成功，让前端清理本地状态
            return Result.success("登出成功");
        }
    }

    /**
     * 刷新AccessToken（使用RefreshToken）
     */
    @PostMapping("/refresh")
    public Result<Map<String, Object>> refreshToken(@Valid @RequestBody RefreshTokenRequest request, HttpServletRequest httpRequest) {
        String clientIp = getClientIp(httpRequest);

        try {
            String refreshToken = request.getRefreshToken();
            if (!StringUtils.hasText(refreshToken)) {
                log.warn("Token刷新失败 - RefreshToken为空, 客户端IP: {}", clientIp);
                throw BusinessException.unauthorized("RefreshToken不存在");
            }

            // 使用RefreshToken刷新AccessToken
            String newAccessToken = loginService.refreshToken(refreshToken);

            // 构建响应
            Map<String, Object> data = new HashMap<>();
            data.put("accessToken", newAccessToken);
            data.put("accessTokenExpireTime", jwtUtil.getAccessTokenExpirationTimestamp());
            data.put("expiresIn", jwtUtil.getAccessTokenExpiration());

            log.info("Token刷新成功 - 客户端IP: {}", clientIp);
            return Result.success("Token刷新成功", data);

        } catch (BusinessException e) {
            log.warn("Token刷新失败 - 客户端IP: {}, 错误: {}", clientIp, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Token刷新异常 - 客户端IP: {}", clientIp, e);
            throw new BusinessException("Token刷新失败，请稍后重试");
        }
    }

    /**
     * 验证Token有效性
     */
    @GetMapping("/validate")
    public Result<Boolean> validateToken(HttpServletRequest request) {
        String clientIp = getClientIp(request);
        String token = getTokenFromRequest(request);

        try {
            if (token == null) {
                log.debug("Token验证 - Token为空, 客户端IP: {}", clientIp);
                return Result.success(false);
            }

            // 这里可以添加更复杂的Token验证逻辑
            // 例如：检查Token是否在黑名单中
            boolean isValid = !jwtUtil.isTokenExpired(token);

            log.debug("Token验证结果 - 有效: {}, 客户端IP: {}", isValid, clientIp);
            return Result.success(isValid);
        } catch (Exception e) {
            log.warn("Token验证异常 - 客户端IP: {}, 错误: {}", clientIp, e.getMessage());
            return Result.success(false);
        }
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/user-info")
    public Result<LoginResponse> getUserInfo(HttpServletRequest request) {
        String clientIp = getClientIp(request);
        String token = getTokenFromRequest(request);

        try {
            if (token == null) {
                log.warn("获取用户信息失败 - Token为空, 客户端IP: {}", clientIp);
                throw BusinessException.unauthorized("Token不存在");
            }

            String username = jwtUtil.getUsernameFromToken(token);
            Long userId = jwtUtil.getUserIdFromToken(token);

            if (username == null || userId == null) {
                log.warn("获取用户信息失败 - Token无效, 客户端IP: {}", clientIp);
                throw BusinessException.unauthorized("Token无效");
            }

            // 构建并返回用户信息
            LoginResponse userInfo = loginService.getUserInfo(username);

            log.debug("获取用户信息成功 - 用户名: {}, 客户端IP: {}", username, clientIp);
            return Result.success(userInfo);
        } catch (BusinessException e) {
            log.warn("获取用户信息失败 - 客户端IP: {}, 错误: {}", clientIp, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("获取用户信息异常 - 客户端IP: {}", clientIp, e);
            throw new BusinessException("获取用户信息失败，请稍后重试");
        }
    }

    /**
     * 从请求中获取Token
     */
    private String getTokenFromRequest(HttpServletRequest request) {
        String authHeader = request.getHeader(jwtUtil.getHeader());
        return jwtUtil.getTokenFromHeader(authHeader);
    }

    /**
     * 获取客户端真实IP地址
     */
    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 如果是多个代理的情况，第一个IP为客户端真实IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }
}