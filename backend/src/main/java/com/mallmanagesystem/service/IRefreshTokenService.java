package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.RefreshTokenDTO;

/**
 * RefreshToken服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
public interface IRefreshTokenService {

    /**
     * 生成RefreshToken
     *
     * @param userId     用户ID
     * @param username   用户名
     * @param deviceInfo 设备信息
     * @param ipAddress  IP地址
     * @return RefreshToken字符串
     */
    String generateRefreshToken(Long userId, String username, String deviceInfo, String ipAddress);

    /**
     * 验证RefreshToken有效性
     *
     * @param refreshToken RefreshToken字符串
     * @return 是否有效
     */
    boolean validateRefreshToken(String refreshToken);

    /**
     * 撤销RefreshToken
     *
     * @param refreshToken RefreshToken字符串
     * @return 是否撤销成功
     */
    boolean revokeRefreshToken(String refreshToken);

    /**
     * 撤销用户所有RefreshToken
     *
     * @param userId 用户ID
     * @return 是否撤销成功
     */
    boolean revokeUserAllRefreshTokens(Long userId);

    /**
     * 获取RefreshToken信息
     *
     * @param refreshToken RefreshToken字符串
     * @return RefreshToken信息
     */
    RefreshTokenDTO getRefreshTokenInfo(String refreshToken);

    /**
     * 清理过期的RefreshToken
     *
     * @return 清理的记录数
     */
    int cleanExpiredTokens();
}
