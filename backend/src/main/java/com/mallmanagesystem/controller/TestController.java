package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.util.SecurityUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 测试控制器
 */
@RestController
@RequestMapping("/test")
public class TestController {

    @GetMapping("/hello")
    public Result<String> hello() {
        return Result.success("测试Controller工作正常！");
    }

    /**
     * 测试增强的SecurityUtils方法
     */
    @GetMapping("/security-utils")
    public Result<Map<String, Object>> testSecurityUtils() {
        Map<String, Object> result = new HashMap<>();

        try {
            // 测试基本的用户信息获取
            result.put("currentUserId", SecurityUtils.getCurrentUserId());
            result.put("currentUsername", SecurityUtils.getCurrentUsername());
            result.put("isAuthenticated", SecurityUtils.isAuthenticated());
            result.put("isSuperAdmin", SecurityUtils.isSuperAdmin());

            // 测试新增的组织信息获取方法
            result.put("currentOrgId", SecurityUtils.getCurrentOrgId());
            result.put("currentOrgName", SecurityUtils.getCurrentOrgName());
            result.put("currentOrgPath", SecurityUtils.getCurrentOrgPath());
            result.put("currentOrgLevel", SecurityUtils.getCurrentOrgLevel());

            // 测试新增的权限和角色获取方法
            result.put("currentUserPermissions", SecurityUtils.getCurrentUserPermissions());
            result.put("currentUserRoles", SecurityUtils.getCurrentUserRoles());
            result.put("currentOrgPermissions", SecurityUtils.getCurrentOrgPermissions());

            // 测试新增的Token相关方法
            result.put("tokenExpirationTime", SecurityUtils.getTokenExpirationTime());
            result.put("isTokenExpiringSoon", SecurityUtils.isTokenExpiringSoon());

            result.put("status", "success");
            result.put("message", "SecurityUtils增强功能测试成功");

        } catch (Exception e) {
            result.put("status", "error");
            result.put("message", "SecurityUtils测试失败: " + e.getMessage());
            result.put("error", e.getClass().getSimpleName());
        }

        return Result.success(result);
    }
}