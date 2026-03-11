package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 微信小程序绑定账号请求DTO
 *
 * @author system
 * @since 2026-03-04
 */
@Data
public class WxBindRequest {

    /**
     * 临时令牌（由 /login 接口返回，含 openid）
     */
    @NotBlank(message = "临时令牌不能为空")
    private String tempToken;

    /**
     * 系统用户名
     */
    @NotBlank(message = "用户名不能为空")
    private String username;

    /**
     * 系统密码
     */
    @NotBlank(message = "密码不能为空")
    private String password;

    /**
     * 微信昵称（可选）
     */
    private String wxNickname;

    /**
     * 微信头像URL（可选）
     */
    private String wxAvatar;
}
