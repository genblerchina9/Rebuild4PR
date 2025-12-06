package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.UserResourcePermissionDTO;
import com.mallmanagesystem.entity.UserResourcePermission;
import com.mallmanagesystem.service.IUserResourcePermissionService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户资源权限控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-30
 */
@Slf4j
@RestController
@RequestMapping("/user-resource-permission")
@RequiredArgsConstructor
public class UserResourcePermissionController {

    private final IUserResourcePermissionService userResourcePermissionService;

    /**
     * 分页查询用户资源权限
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('system:user:permission:list')")
    public Result<PageResult<UserResourcePermission>> getPermissionPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) Long resourceId,
            @RequestParam(required = false) String permissionType,
            @RequestParam(required = false) Integer status) {

        Page<UserResourcePermission> page = new Page<>(current, size);
        IPage<UserResourcePermission> result = userResourcePermissionService.getPermissionPage(
                page, userId, resourceType, resourceId, permissionType, status);

        return Result.success(PageResult.of(result));
    }

    /**
     * 获取当前用户的资源权限列表
     */
    @GetMapping("/my-permissions")
    public Result<List<UserResourcePermission>> getMyPermissions(
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String permissionType) {

        Long currentUserId = SecurityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return Result.error("用户未登录");
        }

        List<UserResourcePermission> permissions = userResourcePermissionService.getUserPermissions(
                currentUserId, resourceType, permissionType);
        return Result.success(permissions);
    }

    /**
     * 获取指定用户的资源权限列表
     */
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('system:user:permission:list')")
    public Result<List<UserResourcePermission>> getUserPermissions(
            @PathVariable Long userId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) String permissionType) {

        List<UserResourcePermission> permissions = userResourcePermissionService.getUserPermissions(
                userId, resourceType, permissionType);
        return Result.success(permissions);
    }

    /**
     * 检查用户是否有指定资源的权限
     */
    @GetMapping("/check")
    public Result<Boolean> checkPermission(
            @RequestParam(required = false) Long userId,
            @RequestParam String resourceType,
            @RequestParam Long resourceId,
            @RequestParam String permissionType) {

        // 如果未指定用户ID，则使用当前登录用户
        if (userId == null) {
            userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.error("用户未登录");
            }
        }

        boolean hasPermission = userResourcePermissionService.hasPermission(
                userId, resourceType, resourceId, permissionType);
        return Result.success(hasPermission);
    }

    /**
     * 获取用户可访问的资源ID列表
     */
    @GetMapping("/accessible-resources")
    public Result<List<Long>> getAccessibleResourceIds(
            @RequestParam(required = false) Long userId,
            @RequestParam String resourceType,
            @RequestParam(required = false) String permissionType) {

        // 如果未指定用户ID，则使用当前登录用户
        if (userId == null) {
            userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.error("用户未登录");
            }
        }

        List<Long> resourceIds = userResourcePermissionService.getUserAccessibleResourceIds(
                userId, resourceType, permissionType);
        return Result.success(resourceIds);
    }

    /**
     * 分配用户资源权限
     */
    @PostMapping("/grant")
    @PreAuthorize("hasAuthority('system:user:permission:grant')")
    public Result<Void> grantPermission(@Valid @RequestBody UserResourcePermissionDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        boolean success = userResourcePermissionService.grantPermission(
                dto.getUserId(),
                dto.getResourceType(),
                dto.getResourceId(),
                dto.getPermissionType(),
                dto.getExpireTime(),
                dto.getRemark(),
                currentUserId
        );

        if (success) {
            return Result.success("权限分配成功");
        } else {
            return Result.error("权限分配失败");
        }
    }

    /**
     * 批量分配用户资源权限
     */
    @PostMapping("/grant-batch")
    @PreAuthorize("hasAuthority('system:user:permission:grant')")
    public Result<String> grantPermissionsBatch(@Valid @RequestBody UserResourcePermissionDTO dto) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        if (dto.getResourceIds() == null || dto.getResourceIds().isEmpty()) {
            return Result.error("资源ID列表不能为空");
        }

        boolean success = userResourcePermissionService.grantPermissionsBatch(
                dto.getUserId(),
                dto.getResourceType(),
                dto.getResourceIds(),
                dto.getPermissionType(),
                dto.getExpireTime(),
                dto.getRemark(),
                currentUserId
        );

        if (success) {
            return Result.success("批量权限分配成功，共处理 " + dto.getResourceIds().size() + " 个资源");
        } else {
            return Result.error("批量权限分配失败");
        }
    }

    /**
     * 撤销用户资源权限
     */
    @PutMapping("/revoke/{permissionId}")
    @PreAuthorize("hasAuthority('system:user:permission:revoke')")
    public Result<Void> revokePermission(@PathVariable Long permissionId) {
        Long currentUserId = SecurityUtils.getCurrentUserId();

        boolean success = userResourcePermissionService.revokePermission(permissionId, currentUserId);

        if (success) {
            return Result.success("权限撤销成功");
        } else {
            return Result.error("权限撤销失败");
        }
    }

    /**
     * 批量撤销用户资源权限
     */
    @DeleteMapping("/revoke-batch")
    @PreAuthorize("hasAuthority('system:user:permission:revoke')")
    public Result<Integer> revokePermissionsBatch(
            @RequestParam Long userId,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) Long resourceId) {

        Long currentUserId = SecurityUtils.getCurrentUserId();

        int count = userResourcePermissionService.revokePermissionsBatch(
                userId, resourceType, resourceId, currentUserId);

        return Result.success("批量撤销权限成功，共处理 " + count + " 条记录");
    }

    /**
     * 更新权限状态
     */
    @PutMapping("/status/{permissionId}")
    @PreAuthorize("hasAuthority('system:user:permission:edit')")
    public Result<Void> updatePermissionStatus(
            @PathVariable Long permissionId,
            @RequestParam Integer status) {

        Long currentUserId = SecurityUtils.getCurrentUserId();

        boolean success = userResourcePermissionService.updatePermissionStatus(
                permissionId, status, currentUserId);

        if (success) {
            return Result.success("权限状态更新成功");
        } else {
            return Result.error("权限状态更新失败");
        }
    }

    /**
     * 续期权限
     */
    @PutMapping("/extend/{permissionId}")
    @PreAuthorize("hasAuthority('system:user:permission:edit')")
    public Result<Void> extendPermission(
            @PathVariable Long permissionId,
            @RequestParam LocalDateTime newExpireTime) {

        Long currentUserId = SecurityUtils.getCurrentUserId();

        boolean success = userResourcePermissionService.extendPermission(
                permissionId, newExpireTime, currentUserId);

        if (success) {
            return Result.success("权限续期成功");
        } else {
            return Result.error("权限续期失败");
        }
    }

    /**
     * 获取权限统计信息
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('system:user:permission:list')")
    public Result<Object> getStatistics(
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String resourceType) {

        int totalCount = userResourcePermissionService.countPermissions(userId, resourceType);

        // 可以添加更多统计信息，比如按权限类型统计等
        return Result.success(new java.util.HashMap<String, Object>() {{
            put("totalCount", totalCount);
            put("userId", userId);
            put("resourceType", resourceType);
        }});
    }

    /**
     * 清理过期权限（管理员功能）
     */
    @PostMapping("/clean-expired")
    @PreAuthorize("hasAuthority('admin')")
    public Result<Integer> cleanExpiredPermissions() {
        int count = userResourcePermissionService.cleanExpiredPermissions();
        return Result.success("清理过期权限完成，共处理 " + count + " 条记录");
    }

    /**
     * 获取即将过期的权限列表
     */
    @GetMapping("/expiring")
    @PreAuthorize("hasAuthority('system:user:permission:list')")
    public Result<List<UserResourcePermission>> getExpiringPermissions(
            @RequestParam(defaultValue = "7") Integer days) {

        List<UserResourcePermission> permissions = userResourcePermissionService.getExpiringPermissions(days);
        return Result.success(permissions);
    }
}