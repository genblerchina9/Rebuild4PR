package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.WxBindRequest;
import com.mallmanagesystem.dto.WxLoginRequest;
import com.mallmanagesystem.dto.WxLoginResponse;
import com.mallmanagesystem.service.IWxAuthService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 微信小程序认证控制器
 * 路径以 /public 开头，SecurityConfig 已放行 /public/**
 *
 * @author system
 * @since 2026-03-04
 */
@Slf4j
@RestController
@RequestMapping("/public/wx")
@RequiredArgsConstructor
public class WxAuthController {

    private final IWxAuthService wxAuthService;

    /**
     * 微信小程序登录
     * 接收 wx.login() 的 code，返回 JWT 或 needBind + tempToken
     */
    @PostMapping("/login")
    public Result<WxLoginResponse> login(@Valid @RequestBody WxLoginRequest request) {
        WxLoginResponse data = wxAuthService.wxLogin(request.getCode());
        return Result.success("登录成功", data);
    }

    /**
     * 绑定微信与系统账号
     */
    @PostMapping("/bind")
    @Log(module = "认证管理", function = "微信绑定", description = "微信小程序绑定系统账号",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<WxLoginResponse> bind(@Valid @RequestBody WxBindRequest request) {
        WxLoginResponse data = wxAuthService.wxBind(request);
        return Result.success("绑定成功", data);
    }

    /**
     * 解除微信绑定（需要 JWT 认证）
     */
    @PostMapping("/unbind")
    @Log(module = "认证管理", function = "微信解绑", description = "微信小程序解绑系统账号",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> unbind() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            return Result.unauthorized("请先登录");
        }
        wxAuthService.wxUnbind(userId);
        return Result.success("微信解绑成功");
    }
}
