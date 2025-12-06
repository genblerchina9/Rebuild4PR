package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.LoginRequest;
import com.mallmanagesystem.dto.LoginResponse;

/**
 * 登录服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
public interface ILoginService {

    /**
     * 用户登录
     *
     * @param loginRequest 登录请求参数
     * @return 登录响应结果
     */
    LoginResponse login(LoginRequest loginRequest);

    /**
     * 用户登出
     */
    void logout();

    /**
     * 刷新Token
     *
     * @param token 当前Token
     * @return 新Token
     */
    String refreshToken(String token);

    /**
     * 获取用户信息
     *
     * @param username 用户名
     * @return 用户信息
     */
    LoginResponse getUserInfo(String username);
}