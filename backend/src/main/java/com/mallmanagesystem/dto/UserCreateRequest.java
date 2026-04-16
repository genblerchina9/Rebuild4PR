package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.*;

/**
 * 用户创建请求DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Data
public class UserCreateRequest {

    /**
     * 用户名
     */
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 20, message = "用户名长度必须在3-20个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "用户名只能包含字母、数字和下划线")
    private String username;

    /**
     * 用户编码（留空则自动生成）
     */
    @Size(max = 20, message = "用户编码长度不能超过20个字符")
    private String userCode;

    /**
     * 密码
     */
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度必须在8-32个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9!@#$%^&*()_+\\-=\\[\\]{};':\"\\|,.<>/?]+$", message = "密码包含非法字符")
    private String password;

    /**
     * 确认密码
     */
    @NotBlank(message = "确认密码不能为空")
    private String confirmPassword;

    /**
     * 真实姓名
     */
    @NotBlank(message = "真实姓名不能为空")
    @Size(min = 2, max = 10, message = "真实姓名长度必须在2-10个字符之间")
    @Pattern(regexp = "^[\u4e00-\u9fa5a-zA-Z0-9·\\s]+$", message = "真实姓名只能包含中文、字母、数字和空格")
    private String realname;

    /**
     * 邮箱
     */
    @Pattern(regexp = "^$|^[\\w.%+-]+@[\\w.-]+\\.[a-zA-Z]{2,}$", message = "邮箱格式不正确")
    @Size(max = 50, message = "邮箱长度不能超过50个字符")
    private String email;

    /**
     * 手机号
     */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    /**
     * 性别：0-女，1-男
     */
    @Min(value = 0, message = "性别值不正确")
    @Max(value = 1, message = "性别值不正确")
    private Integer gender;

    /**
     * 所属组织ID
     */
    private Long orgId;

    /**
     * 部门ID
     */
    @NotNull(message = "部门不能为空")
    @Positive(message = "部门ID必须为正数")
    private Long deptId;

    /**
     * 角色ID列表
     */
    @NotEmpty(message = "至少选择一个角色")
    private Long[] roleIds;

    /**
     * 状态：0-禁用，1-启用
     */
    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态值不正确")
    @Max(value = 1, message = "状态值不正确")
    private Integer status;

    /**
     * 账号有效期，NULL表示长期有效
     */
    private java.time.LocalDateTime expireTime;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;
}