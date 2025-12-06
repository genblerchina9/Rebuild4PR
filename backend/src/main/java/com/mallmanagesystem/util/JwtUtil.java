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

    @Value("${jwt.expiration:86400}")
    private Long expiration;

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
     * 生成JWT Token
     *
     * @param username 用户名
     * @param userId   用户ID
     * @return JWT Token
     */
    public String generateToken(String username, Long userId) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        return generateToken(claims);
    }

    /**
     * 生成JWT Token (包含权限信息)
     *
     * @param username    用户名
     * @param userId      用户ID
     * @param roles       用户角色列表
     * @param permissions 用户权限列表
     * @return JWT Token
     */
    public String generateToken(String username, Long userId, List<String> roles, List<String> permissions) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("authorities", roles);
        claims.put("permissions", permissions);
        return generateToken(claims);
    }

    /**
     * 生成JWT Token (包含组织和权限信息)
     *
     * @param user                用户信息
     * @param loginOrg            登录组织信息
     * @param roles               用户角色列表
     * @param permissions         用户权限列表
     * @param currentOrgPermissions 当前组织权限范围
     * @return JWT Token
     */
    public String generateTokenWithOrg(SysUser user, SysOrganization loginOrg,
                                      List<String> roles, List<String> permissions,
                                      List<String> currentOrgPermissions) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());
        claims.put("authorities", roles);
        claims.put("permissions", permissions);

        // 组织信息
        claims.put("orgId", loginOrg.getId());
        claims.put("orgName", loginOrg.getOrgName());
        claims.put("orgCode", loginOrg.getOrgCode());
        claims.put("orgLevel", loginOrg.getOrgLevel());
        claims.put("orgPath", loginOrg.getOrgPath());

        // 当前组织权限范围
        claims.put("currentOrgPermissions", currentOrgPermissions);

        return generateToken(claims);
    }

    /**
     * 生成JWT Token
     *
     * @param claims 载荷信息
     * @return JWT Token
     */
    public String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(generateExpirationDate())
                .signWith(getSecretKey(), SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * 生成过期时间
     */
    private Date generateExpirationDate() {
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
     * 刷新Token
     *
     * @param token 旧Token
     * @return 新Token
     */
    public String refreshToken(String token) {
        Claims claims = getClaimsFromToken(token);
        claims.put("created", new Date());
        return generateToken(claims);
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

    public Long getExpiration() {
        return expiration;
    }

    /**
     * 获取Token过期时间戳
     *
     * @return 过期时间戳（秒）
     */
    public Long getTokenExpiration() {
        return System.currentTimeMillis() / 1000 + expiration;
    }
}