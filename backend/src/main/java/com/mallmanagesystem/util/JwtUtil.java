package com.mallmanagesystem.util;

import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JWT工具类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret:mallManageSystemSecretKeyForJWT2025ThisIsASecureKeyLongEnoughForHMACSHA256AndHMACSHA512Algorithm}")
    private String secret;

    @Value("${jwt.access-token-expiration:7200}")
    private Long accessTokenExpiration; // AccessToken有效期（秒）

    @Value("${jwt.refresh-token-expiration:2592000}")
    private Long refreshTokenExpiration; // RefreshToken有效期（秒）

    @Value("${jwt.header:Authorization}")
    private String header;

    @Value("${jwt.prefix:Bearer }")
    private String prefix;

    /**
     * 获取密钥
     */
    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    /**
     * 生成AccessToken（不包含权限信息）
     *
     * @param username 用户名
     * @param userId   用户ID
     * @return AccessToken
     */
    public String generateAccessToken(String username, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("tokenType", "access");
        return generateToken(claims, accessTokenExpiration);
    }

    /**
     * 生成RefreshToken
     *
     * @param username 用户名
     * @param userId   用户ID
     * @return RefreshToken
     */
    public String generateRefreshToken(String username, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("tokenType", "refresh");
        return generateToken(claims, refreshTokenExpiration);
    }

    /**
     * 生成JWT Token（兼容旧版本）
     *
     * @param username 用户名
     * @param userId   用户ID
     * @return JWT Token
     */
    @Deprecated
    public String generateToken(String username, Long userId) {
        return generateAccessToken(username, userId);
    }

    /**
     * 生成JWT Token (包含权限信息) - 已废弃，不再使用
     * 权限信息应该从缓存实时查询，而不是存储在JWT中
     *
     * @param username    用户名
     * @param userId      用户ID
     * @param roles       用户角色列表
     * @param permissions 用户权限列表
     * @return JWT Token
     */
    @Deprecated
    public String generateToken(String username, Long userId, List<String> roles, List<String> permissions) {
        // 不再将权限存储在JWT中，只生成基础AccessToken
        return generateAccessToken(username, userId);
    }

    /**
     * 生成JWT Token (包含组织和权限信息) - 已废弃，不再使用
     * 权限信息应该从缓存实时查询，而不是存储在JWT中
     *
     * @param user                用户信息
     * @param loginOrg            登录组织信息
     * @param roles               用户角色列表
     * @param permissions         用户权限列表
     * @param currentOrgPermissions 当前组织权限范围
     * @return JWT Token
     */
    @Deprecated
    public String generateTokenWithOrg(SysUser user, SysOrganization loginOrg,
                                      List<String> roles, List<String> permissions,
                                      List<String> currentOrgPermissions) {
        return generateTokenWithOrgAndScope(user, loginOrg, "5");
    }

    /**
     * 生成包含组织和数据范围的JWT Token
     *
     * @param user      用户信息
     * @param loginOrg  登录组织
     * @param dataScope 数据范围（"1"-"5"）
     * @return JWT Token
     */
    public String generateTokenWithOrgAndScope(SysUser user, SysOrganization loginOrg,
                                                String dataScope) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("tokenType", "access");

        // 组织信息
        claims.put("orgId", loginOrg.getId());
        claims.put("orgName", loginOrg.getOrgName());
        claims.put("orgCode", loginOrg.getOrgCode());
        claims.put("orgLevel", loginOrg.getOrgLevel());
        claims.put("orgPath", loginOrg.getOrgPath());

        // 部门信息
        if (user.getDeptId() != null) {
            claims.put("deptId", user.getDeptId());
        }

        // 数据范围提示
        if (dataScope != null) {
            claims.put("dataScope", dataScope);
        }

        return generateToken(claims, accessTokenExpiration);
    }

    /**
     * 生成JWT Token
     *
     * @param claims     载荷信息
     * @param expiration 有效期（秒）
     * @return JWT Token
     */
    public String generateToken(Map<String, Object> claims, Long expiration) {
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(generateExpirationDate(expiration))
                .signWith(getSecretKey(), SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * 生成JWT Token（使用默认AccessToken有效期）
     *
     * @param claims 载荷信息
     * @return JWT Token
     */
    @Deprecated
    public String generateToken(Map<String, Object> claims) {
        return generateToken(claims, accessTokenExpiration);
    }

    /**
     * 生成过期时间
     *
     * @param expiration 有效期（秒）
     */
    private Date generateExpirationDate(Long expiration) {
        return new Date(System.currentTimeMillis() + expiration * 1000);
    }

    /**
     * 从Token中获取Claims
     *
     * @param token JWT Token
     * @return Claims
     */
    public Claims getClaimsFromToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSecretKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 从Token中获取用户名
     *
     * @param token JWT Token
     * @return 用户名
     */
    public String getUsernameFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.get("username", String.class);
    }

    /**
     * 从Token中获取用户ID
     *
     * @param token JWT Token
     * @return 用户ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.get("userId", Long.class);
    }

    /**
     * 从Token中获取过期时间
     *
     * @param token JWT Token
     * @return 过期时间
     */
    public Date getExpirationDateFromToken(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.getExpiration();
    }

    /**
     * 判断Token是否过期
     *
     * @param token JWT Token
     * @return 是否过期
     */
    public Boolean isTokenExpired(String token) {
        Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());
    }

    /**
     * 验证Token
     *
     * @param token    JWT Token
     * @param username 用户名
     * @return 是否有效
     */
    public Boolean validateToken(String token, String username) {
        String tokenUsername = getUsernameFromToken(token);
        return (username.equals(tokenUsername) && !isTokenExpired(token));
    }

    /**
     * 刷新Token - 已废弃
     * 新的刷新机制使用RefreshToken，由RefreshTokenService处理
     *
     * @param token 旧Token
     * @return 新Token
     */
    @Deprecated
    public String refreshToken(String token) {
        Claims claims = getClaimsFromToken(token);
        String username = claims.get("username", String.class);
        Long userId = claims.get("userId", Long.class);
        return generateAccessToken(username, userId);
    }

    /**
     * 获取Token类型
     *
     * @param token JWT Token
     * @return Token类型（access/refresh）
     */
    public String getTokenType(String token) {
        Claims claims = getClaimsFromToken(token);
        return claims.get("tokenType", String.class);
    }

    /**
     * 验证是否为AccessToken
     *
     * @param token JWT Token
     * @return 是否为AccessToken
     */
    public Boolean isAccessToken(String token) {
        String tokenType = getTokenType(token);
        return "access".equals(tokenType);
    }

    /**
     * 验证是否为RefreshToken
     *
     * @param token JWT Token
     * @return 是否为RefreshToken
     */
    public Boolean isRefreshToken(String token) {
        String tokenType = getTokenType(token);
        return "refresh".equals(tokenType);
    }

    /**
     * 从请求头中获取Token
     *
     * @param authHeader Authorization Header
     * @return Token
     */
    public String getTokenFromHeader(String authHeader) {
        if (authHeader != null && authHeader.startsWith(prefix)) {
            return authHeader.substring(prefix.length());
        }
        return null;
    }

    // Getter方法
    public String getHeader() {
        return header;
    }

    public String getPrefix() {
        return prefix;
    }

    /**
     * 获取AccessToken有效期（秒）
     */
    public Long getAccessTokenExpiration() {
        return accessTokenExpiration;
    }

    /**
     * 获取RefreshToken有效期（秒）
     */
    public Long getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }

    /**
     * 获取AccessToken过期时间戳
     *
     * @return 过期时间戳（秒）
     */
    public Long getAccessTokenExpirationTimestamp() {
        return System.currentTimeMillis() / 1000 + accessTokenExpiration;
    }

    /**
     * 获取RefreshToken过期时间戳
     *
     * @return 过期时间戳（秒）
     */
    public Long getRefreshTokenExpirationTimestamp() {
        return System.currentTimeMillis() / 1000 + refreshTokenExpiration;
    }

    /**
     * 计算Token剩余有效时间（秒）
     *
     * @param token JWT Token
     * @return 剩余有效时间（秒），如果已过期返回0
     */
    public Long getRemainingExpiration(String token) {
        try {
            Date expiration = getExpirationDateFromToken(token);
            long remaining = (expiration.getTime() - System.currentTimeMillis()) / 1000;
            return Math.max(0, remaining);
        } catch (Exception e) {
            return 0L;
        }
    }
}