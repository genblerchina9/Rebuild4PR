package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysConfig;
import com.mallmanagesystem.service.ISysConfigService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 系统配置Controller
 */
@Slf4j
@RestController
@RequestMapping("/system/config")
@RequiredArgsConstructor
public class SysConfigController {

    private final ISysConfigService sysConfigService;

    /**
     * 获取指定分组的配置（公开接口，登录即可访问）
     * 仅返回 configKey 和 configValue，不暴露管理字段
     */
    @GetMapping("/group/{group}")
    public Result<List<Map<String, String>>> getByGroup(@PathVariable String group) {
        List<SysConfig> configs = sysConfigService.getByGroup(group);
        // 仅返回 key + value，不暴露管理结构信息
        List<Map<String, String>> result = configs.stream()
                .map(c -> {
                    Map<String, String> map = new java.util.HashMap<>();
                    map.put("configKey", c.getConfigKey());
                    map.put("configValue", c.getConfigValue());
                    return map;
                })
                .collect(Collectors.toList());
        return Result.success(result);
    }

    /**
     * 获取所有配置（管理员接口，支持按分组过滤）
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('system:config:list')")
    public Result<List<SysConfig>> list(@RequestParam(required = false) String group) {
        return Result.success(sysConfigService.listAll(group));
    }

    /**
     * 获取所有分组名（管理员接口）
     */
    @GetMapping("/groups")
    @PreAuthorize("hasAuthority('system:config:list')")
    public Result<List<String>> getGroups() {
        return Result.success(sysConfigService.getGroups());
    }

    /**
     * 批量更新配置
     */
    @PutMapping
    @PreAuthorize("hasAuthority('system:config:edit')")
    @Log(module = "系统配置", function = "修改配置", description = "批量修改系统配置项",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> batchUpdate(@RequestBody List<SysConfig> items) {
        String operator = SecurityUtils.getCurrentUsername();
        sysConfigService.batchUpdate(items, operator);
        return Result.success(null);
    }
}
