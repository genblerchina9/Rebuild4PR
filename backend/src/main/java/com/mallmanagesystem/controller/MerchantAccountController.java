package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.MerchantAccountCreateDTO;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.IMerchantAccountService;
import com.mallmanagesystem.vo.MerchantAccountVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Map;

/**
 * 商户账号管理
 */
@Slf4j
@RestController
@RequestMapping("/merchant/account")
@RequiredArgsConstructor
@Validated
public class MerchantAccountController {

    private final IMerchantAccountService merchantAccountService;
    private final SysUserMapper sysUserMapper;

    /**
     * 搜索可绑定的用户（未绑定商户的用户）
     */
    @GetMapping("/search-users")
    @PreAuthorize("hasAuthority('merchant:account:add')")
    public Result<java.util.List<java.util.Map<String, Object>>> searchUsers(@RequestParam String keyword) {
        if (keyword == null || keyword.trim().length() < 2) {
            return Result.success(java.util.Collections.emptyList());
        }
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.mallmanagesystem.entity.SysUser> qw =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        qw.eq(com.mallmanagesystem.entity.SysUser::getDeleted, 0)
                .isNull(com.mallmanagesystem.entity.SysUser::getMerchantId)
                .and(w -> w.like(com.mallmanagesystem.entity.SysUser::getUsername, keyword.trim())
                        .or().like(com.mallmanagesystem.entity.SysUser::getRealname, keyword.trim())
                        .or().like(com.mallmanagesystem.entity.SysUser::getPhone, keyword.trim()))
                .last("LIMIT 20");
        java.util.List<com.mallmanagesystem.entity.SysUser> users = sysUserMapper.selectList(qw);
        java.util.List<java.util.Map<String, Object>> result = new java.util.ArrayList<>();
        for (com.mallmanagesystem.entity.SysUser u : users) {
            java.util.Map<String, Object> item = new java.util.LinkedHashMap<>();
            item.put("userId", u.getId());
            item.put("username", u.getUsername());
            item.put("realname", u.getRealname());
            item.put("phone", u.getPhone());
            item.put("userType", u.getUserType());
            result.add(item);
        }
        return Result.success(result);
    }

    /**
     * 商户账号分页列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('merchant:account:list')")
    public Result<Page<MerchantAccountVO>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String merchantStatus) {
        try {
            Page<MerchantAccountVO> result = merchantAccountService.getMerchantAccountPage(page, size, keyword, merchantStatus);
            return Result.success(result);
        } catch (Exception e) {
            log.error("查询商户账号列表失败", e);
            return Result.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 新增商户账号
     */
    @PostMapping("/add")
    @PreAuthorize("hasAuthority('merchant:account:add')")
    @Log(module = "商户账号管理", function = "新增账号", description = "为商户创建新的系统账号",
            businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Map<String, String>> add(@Valid @RequestBody MerchantAccountCreateDTO dto) {
        try {
            Map<String, String> result = merchantAccountService.createMerchantAccount(dto);
            return Result.success(result);
        } catch (Exception e) {
            log.error("新增商户账号失败", e);
            return Result.error("新增失败：" + e.getMessage());
        }
    }

    /**
     * 绑定已有账号到商户
     */
    @PostMapping("/bind")
    @PreAuthorize("hasAuthority('merchant:account:add')")
    @Log(module = "商户账号管理", function = "绑定已有账号", description = "将已有系统账号绑定到商户",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> bind(@RequestBody java.util.Map<String, Long> params) {
        try {
            Long merchantId = params.get("merchantId");
            Long userId = params.get("userId");
            if (merchantId == null || userId == null) {
                return Result.error("参数不完整");
            }
            merchantAccountService.bindExistingAccount(merchantId, userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("绑定已有账号失败", e);
            return Result.error("绑定失败：" + e.getMessage());
        }
    }

    /**
     * 解绑账号
     */
    @PutMapping("/{userId}/unbind")
    @PreAuthorize("hasAuthority('merchant:account:unbind')")
    @Log(module = "商户账号管理", function = "解绑账号", description = "解除账号与商户的关联",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> unbind(@PathVariable Long userId) {
        try {
            merchantAccountService.unbindAccount(userId);
            return Result.success(null);
        } catch (Exception e) {
            log.error("解绑商户账号失败, userId={}", userId, e);
            return Result.error("解绑失败：" + e.getMessage());
        }
    }

    /**
     * 重置密码
     */
    @PutMapping("/{userId}/reset-password")
    @PreAuthorize("hasAuthority('merchant:account:resetPwd')")
    @Log(module = "商户账号管理", function = "重置密码", description = "重置商户账号密码",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Map<String, String>> resetPassword(@PathVariable Long userId) {
        try {
            String newPassword = merchantAccountService.resetMerchantPassword(userId);
            java.util.HashMap<String, String> result = new java.util.HashMap<String, String>();
            result.put("password", newPassword);
            return Result.success(result);
        } catch (Exception e) {
            log.error("重置商户账号密码失败, userId={}", userId, e);
            return Result.error("重置失败：" + e.getMessage());
        }
    }

    /**
     * 启用/禁用账号
     */
    @PutMapping("/{userId}/status")
    @PreAuthorize("hasAuthority('merchant:account:edit')")
    @Log(module = "商户账号管理", function = "切换账号状态", description = "启用或禁用商户账号",
            businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> toggleStatus(@PathVariable Long userId, @RequestParam Integer status) {
        try {
            merchantAccountService.toggleAccountStatus(userId, status);
            return Result.success(null);
        } catch (Exception e) {
            log.error("切换商户账号状态失败, userId={}", userId, e);
            return Result.error("操作失败：" + e.getMessage());
        }
    }
}
