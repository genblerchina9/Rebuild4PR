package com.mallmanagesystem.service;

/**
 * JWT服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
public interface JwtService {

    /**
     * 验证Token是否有效
     *
     * @param token JWT Token
     * @return 是否有效
     */
    boolean validateToken(String token);

    /**
     * 解析Token
     *
     * @param token JWT Token
     * @return Claims
     */
    io.jsonwebtoken.Claims parseToken(String token);

    /**
     * 从Token中获取用户名
     *
     * @param token JWT Token
     * @return 用户名
     */
    String getUsernameFromToken(String token);

    /**
     * 从Token中获取用户ID
     *
     * @param token JWT Token
     * @return 用户ID
     */
    Long getUserIdFromToken(String token);
}