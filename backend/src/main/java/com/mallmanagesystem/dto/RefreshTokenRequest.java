package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * RefreshToken请求DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
public class RefreshTokenRequest {

    /**
     * RefreshToken
     */
    @NotBlank(message = "RefreshToken不能为空")
    private String refreshToken;
}
