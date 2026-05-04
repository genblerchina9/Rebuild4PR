package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.service.ISysUserPreferenceService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户偏好接口（Phase 0-A · Task 15）。
 */
@RestController
@RequestMapping("/sys/user/preference")
@RequiredArgsConstructor
public class SysUserPreferenceController {

    private final ISysUserPreferenceService preferenceService;

    /** 读取一项偏好 */
    @GetMapping
    public Result<Map<String, String>> get(@RequestParam("key") String key,
                                           @RequestParam(value = "default", required = false) String defaultValue) {
        Long userId = SecurityUtils.getCurrentUserId();
        String value = preferenceService.getPreference(userId, key, defaultValue);
        Map<String, String> data = new HashMap<>();
        data.put("key", key);
        data.put("value", value);
        return Result.success(data);
    }

    /** 设置一项偏好 */
    @PostMapping
    @Log(module = "用户管理", function = "设置用户偏好",
         description = "设置用户偏好",
         businessType = Log.BusinessType.UPDATE,
         operationType = "UPDATE")
    public Result<Void> set(@RequestParam("key") String key,
                            @RequestParam("value") String value) {
        Long userId = SecurityUtils.getCurrentUserId();
        preferenceService.setPreference(userId, key, value);
        return Result.success();
    }
}
