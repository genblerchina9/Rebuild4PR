package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.service.JwtService;
import com.mallmanagesystem.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * JWT服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Service
@RequiredArgsConstructor
public class JwtServiceImpl implements JwtService {

    private final JwtUtil jwtUtil;

    @Override
    public boolean validateToken(String token) {
        try {
            String username = getUsernameFromToken(token);
            return jwtUtil.validateToken(token, username);
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public io.jsonwebtoken.Claims parseToken(String token) {
        return jwtUtil.getClaimsFromToken(token);
    }

    @Override
    public String getUsernameFromToken(String token) {
        return jwtUtil.getUsernameFromToken(token);
    }

    @Override
    public Long getUserIdFromToken(String token) {
        return jwtUtil.getUserIdFromToken(token);
    }
}