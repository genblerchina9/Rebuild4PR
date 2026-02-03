package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.dto.RefreshTokenDTO;
import com.mallmanagesystem.entity.SysRefreshToken;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.mapper.RefreshTokenMapper;
import com.mallmanagesystem.service.IRedisService;
import com.mallmanagesystem.service.IRefreshTokenService;
import com.mallmanagesystem.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * RefreshToken服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Slf4j
@Service
public class RefreshTokenServiceImpl implements IRefreshTokenService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private RefreshTokenMapper refreshTokenMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generateRefreshToken(Long userId, String username, String deviceInfo, String ipAddress) {
        try {
            // 1. 生成RefreshToken JWT
            String refreshToken = jwtUtil.generateRefreshToken(username, userId);

            // 2. 计算过期时间
            Long expirationSeconds = jwtUtil.getRefreshTokenExpiration();
            LocalDateTime expireTime = LocalDateTime.now().plusSeconds(expirationSeconds);

            // 3. 保存到Redis（主存储）
            redisService.saveRefreshToken(userId, refreshToken, Duration.ofSeconds(expirationSeconds));

            // 4. 保存到数据库（备份存储）
            // 先删除旧的RefreshToken（一个用户只保留一个）
            refreshTokenMapper.deleteByUserId(userId);

            // 插入新的RefreshToken
            SysRefreshToken entity = new SysRefreshToken();
            entity.setUserId(userId);
            entity.setRefreshToken(refreshToken);
            entity.setDeviceInfo(deviceInfo);
            entity.setIpAddress(ipAddress);
            entity.setExpireTime(expireTime);
            entity.setCreateTime(LocalDateTime.now());
            refreshTokenMapper.insert(entity);

            log.info("生成RefreshToken成功, userId: {}, expireTime: {}", userId, expireTime);
            return refreshToken;

        } catch (Exception e) {
            log.error("生成RefreshToken失败, userId: {}", userId, e);
            throw new BusinessException("生成RefreshToken失败");
        }
    }

    @Override
    public boolean validateRefreshToken(String refreshToken) {
        try {
            // 1. 验证JWT签名和过期时间
            if (jwtUtil.isTokenExpired(refreshToken)) {
                log.debug("RefreshToken已过期");
                return false;
            }

            // 2. 验证Token类型
            if (!jwtUtil.isRefreshToken(refreshToken)) {
                log.warn("Token类型错误，不是RefreshToken");
                return false;
            }

            // 3. 从JWT中获取用户ID
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);

            // 4. 从Redis验证（优先）
            Boolean valid = redisService.validateRefreshToken(userId, refreshToken);
            if (valid != null && valid) {
                return true;
            }

            // 5. Redis未命中，从数据库验证（降级）
            SysRefreshToken entity = refreshTokenMapper.selectByRefreshToken(refreshToken);
            if (entity != null && entity.getExpireTime().isAfter(LocalDateTime.now())) {
                // 恢复到Redis
                long remainingSeconds = Duration.between(LocalDateTime.now(), entity.getExpireTime()).getSeconds();
                if (remainingSeconds > 0) {
                    redisService.saveRefreshToken(userId, refreshToken, Duration.ofSeconds(remainingSeconds));
                }
                return true;
            }

            log.debug("RefreshToken验证失败，未找到有效记录");
            return false;

        } catch (Exception e) {
            log.error("验证RefreshToken失败", e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean revokeRefreshToken(String refreshToken) {
        try {
            // 1. 从JWT中获取用户ID
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);

            // 2. 从Redis删除
            redisService.deleteRefreshToken(userId);

            // 3. 从数据库删除
            refreshTokenMapper.delete(new LambdaQueryWrapper<SysRefreshToken>()
                    .eq(SysRefreshToken::getRefreshToken, refreshToken));

            log.info("撤销RefreshToken成功, userId: {}", userId);
            return true;

        } catch (Exception e) {
            log.error("撤销RefreshToken失败", e);
            return false;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean revokeUserAllRefreshTokens(Long userId) {
        try {
            // 1. 从Redis删除
            redisService.deleteRefreshToken(userId);

            // 2. 从数据库删除
            refreshTokenMapper.deleteByUserId(userId);

            log.info("撤销用户所有RefreshToken成功, userId: {}", userId);
            return true;

        } catch (Exception e) {
            log.error("撤销用户所有RefreshToken失败, userId: {}", userId, e);
            return false;
        }
    }

    @Override
    public RefreshTokenDTO getRefreshTokenInfo(String refreshToken) {
        try {
            // 1. 从JWT中解析基础信息
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);
            String username = jwtUtil.getUsernameFromToken(refreshToken);

            // 2. 从数据库查询详细信息
            SysRefreshToken entity = refreshTokenMapper.selectByRefreshToken(refreshToken);

            if (entity != null) {
                return RefreshTokenDTO.builder()
                        .userId(userId)
                        .username(username)
                        .refreshToken(refreshToken)
                        .deviceInfo(entity.getDeviceInfo())
                        .ipAddress(entity.getIpAddress())
                        .expireTime(entity.getExpireTime())
                        .createTime(entity.getCreateTime())
                        .build();
            }

            return null;

        } catch (Exception e) {
            log.error("获取RefreshToken信息失败", e);
            return null;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredTokens() {
        try {
            int count = refreshTokenMapper.deleteExpiredTokens(LocalDateTime.now());
            log.info("清理过期RefreshToken成功, 清理数量: {}", count);
            return count;
        } catch (Exception e) {
            log.error("清理过期RefreshToken失败", e);
            return 0;
        }
    }
}
