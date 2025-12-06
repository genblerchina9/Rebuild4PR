package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 登录请求DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Data
public class LoginRequest {

    /**
     * 用户名
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母、数字和下划线")
    private String username;

    /**
     * 密码
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度必须在6-20个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9!@#$%^&*()_+={}:;<>?~`\\[\\]\\\\-]+$", message = "密码包含非法字符")
    private String password;

    /**
     * 登录组织ID
     */
    @NotNull(message = "登录组织不能为空")
    private Long orgId;

    /**
     * 验证码
     */
    @Pattern(regexp = "^[a-zA-Z0-9]{0,6}$", message = "验证码格式不正确")
    private String code;

    /**
     * 验证码Key
     */
    @Pattern(regexp = "^[a-zA-Z0-9-]{0,36}$", message = "验证码Key格式不正确")
    private String uuid;
}