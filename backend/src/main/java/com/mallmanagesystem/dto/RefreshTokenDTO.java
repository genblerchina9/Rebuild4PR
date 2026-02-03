package com.mallmanagesystem.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * RefreshToken数据传输对象
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
@Builder
public class RefreshTokenDTO {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * RefreshToken字符串
     */
    private String refreshToken;

    /**
     * 设备信息
     */
    private String deviceInfo;

    /**
     * 登录IP地址
     */
    private String ipAddress;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
