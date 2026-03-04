package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 微信小程序登录请求DTO
 *
 * @author system
 * @since 2026-03-04
 */
@Data
public class WxLoginRequest {

    /**
     * 微信小程序 wx.login() 返回的临时登录凭证
     */
    @NotBlank(message = "code不能为空")
    private String code;
}
