package com.mallmanagesystem.dto;

import lombok.Data;

import java.util.List;

/**
 * 微信小程序登录响应DTO
 *
 * @author system
 * @since 2026-03-04
 */
@Data
public class WxLoginResponse {

    /**
     * 是否需要绑定系统账号
     */
    private Boolean needBind;

    /**
     * 临时令牌（仅 needBind=true 时有值，用于绑定接口）
     */
    private String tempToken;

    /**
     * AccessToken（仅 needBind=false 时有值）
     */
    private String accessToken;

    /**
     * RefreshToken（仅 needBind=false 时有值）
     */
    private String refreshToken;

    /**
     * AccessToken过期时间戳（秒）
     */
    private Long accessTokenExpireTime;

    /**
     * RefreshToken过期时间戳（秒）
     */
    private Long refreshTokenExpireTime;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 角色列表
     */
    private String roles;

    /**
     * 权限列表
     */
    private String permissions;

    /**
     * 用户类型 STAFF=商管 MERCHANT=商户
     */
    private String userType;

    /**
     * 关联商户ID
     */
    private Long merchantId;

    /**
     * 关联商户名称
     */
    private String merchantName;

    /**
     * 可用身份列表（双身份用户为 ["STAFF","MERCHANT"]）
     */
    private List<String> availableIdentities;

    /**
     * 商户列表（商户身份时返回，包含合同信息）
     */
    private List<MerchantLoginInfo> merchantList;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 组织名称
     */
    private String orgName;

    /**
     * Token类型
     */
    private String tokenType = "Bearer";
}
