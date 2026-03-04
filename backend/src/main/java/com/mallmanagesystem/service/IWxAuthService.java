package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.WxBindRequest;
import com.mallmanagesystem.dto.WxLoginResponse;

/**
 * 微信小程序认证服务接口
 *
 * @author system
 * @since 2026-03-04
 */
public interface IWxAuthService {

    /**
     * 微信小程序登录
     *
     * @param code wx.login() 返回的临时登录凭证
     * @return 登录结果（已绑定返回JWT，未绑定返回tempToken）
     */
    WxLoginResponse wxLogin(String code);

    /**
     * 绑定微信账号与系统账号
     *
     * @param request 绑定请求
     * @return 绑定成功后的登录信息
     */
    WxLoginResponse wxBind(WxBindRequest request);

    /**
     * 解除当前用户的微信绑定
     *
     * @param userId 当前登录用户ID
     */
    void wxUnbind(Long userId);
}
