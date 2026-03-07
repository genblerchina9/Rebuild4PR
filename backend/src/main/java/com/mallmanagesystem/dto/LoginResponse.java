package com.mallmanagesystem.dto;

import com.mallmanagesystem.entity.SysOrganization;
import lombok.Data;

import java.util.List;

/**
 * 登录响应DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Data
public class LoginResponse {

    /**
     * JWT Token（兼容字段，实际值为accessToken）
     */
    private String token;

    /**
     * AccessToken（访问令牌，有效期2小时）
     */
    private String accessToken;

    /**
     * RefreshToken（刷新令牌，有效期30天）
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
     * 邮箱
     */
    private String email;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 部门ID（保留兼容性）
     */
    private Long deptId;

    /**
     * 部门名称（保留兼容性）
     */
    private String deptName;

    /**
     * 当前登录组织信息
     */
    private SysOrganization currentOrg;

    /**
     * 用户可登录的组织列表
     */
    private List<SysOrganization> availableOrgs;

    /**
     * 组织ID
     */
    private Long orgId;

    /**
     * 组织代码
     */
    private String orgCode;

    /**
     * 组织名称
     */
    private String orgName;

    /**
     * 组织层级
     */
    private String orgLevel;

    /**
     * 组织路径
     */
    private String orgPath;

    /**
     * 角色列表
     */
    private String roles;

    /**
     * 权限列表
     */
    private String permissions;

    /**
     * 当前登录组织的权限列表
     */
    private String currentOrgPermissions;

    /**
     * 用户类型 STAFF=商管 MERCHANT=商户
     */
    private String userType;

    /**
     * 关联商户ID (仅商户用户)
     */
    private Long merchantId;

    /**
     * 关联商户名称 (仅商户用户)
     */
    private String merchantName;

    /**
     * 可用身份列表 (双身份用户会有 ["STAFF","MERCHANT"])
     */
    private List<String> availableIdentities;

    /**
     * 商户列表（商户身份时返回，包含合同信息）
     */
    private List<MerchantLoginInfo> merchantList;

    /**
     * 登录过期时间
     */
    private Long expiresIn;

    /**
     * Token类型
     */
    private String tokenType = "Bearer";
}