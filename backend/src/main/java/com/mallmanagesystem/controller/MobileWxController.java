package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.IWxAuthService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 移动端微信相关接口（需要认证）
 *
 * @author system
 * @since 2026-03-09
 */
@Slf4j
@RestController
@RequestMapping("/mobile/wx")
@RequiredArgsConstructor
public class MobileWxController {

    private final IWxAuthService wxAuthService;

    /**
     * 解绑微信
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
