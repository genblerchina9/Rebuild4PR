package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.ResourceDepartmentManager;
import com.mallmanagesystem.service.IResourceDepartmentService;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 资源管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@RestController
@RequestMapping("/rm")
@RequiredArgsConstructor
public class ResourceManagementController {

    private final IResourceDepartmentService resourceDepartmentService;

    /**
     * 分页查询资源管辖关系
     */
    @GetMapping("/department-managers")
    @PreAuthorize("hasAuthority('system:resource:list')")
    public Result<com.mallmanagesystem.common.PageResult<ResourceDepartmentManager>> getResourceDepartmentPage(
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) Long resourceId,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {

        com.mallmanagesystem.common.PageResult<ResourceDepartmentManager> result = resourceDepartmentService
                .getResourceDepartmentPage(resourceType, resourceId, departmentId, status, page, size);
        return Result.success(result);
    }

    /**
     * 根据资源获取管辖部门列表
     */
    @GetMapping("/resource/{resourceType}/{resourceId}/departments")
    @PreAuthorize("hasAuthority('system:resource:list')")
    public Result<List<ResourceDepartmentManager>> getDepartmentsByResource(
            @PathVariable String resourceType,
            @PathVariable Long resourceId) {

        List<ResourceDepartmentManager> departments = resourceDepartmentService
                .getDepartmentsByResource(resourceType, resourceId);
        return Result.success(departments);
    }

    /**
     * 根据部门获取管辖资源列表
     */
    @GetMapping("/department/{departmentId}/resources")
    @PreAuthorize("hasAuthority('system:resource:list')")
    public Result<List<ResourceDepartmentManager>> getResourcesByDepartment(
            @PathVariable Long departmentId,
            @RequestParam(required = false) String resourceType) {

        List<ResourceDepartmentManager> resources = resourceDepartmentService
                .getResourcesByDepartment(departmentId, resourceType);
        return Result.success(resources);
    }

    /**
     * 分配资源管辖权限
     */
    @PostMapping("/department-managers")
    @PreAuthorize("hasAuthority('system:resource:assign')")
    public Result<Void> assignResourceManager(@RequestBody ResourceDepartmentManager manager) {
        resourceDepartmentService.assignResourceManager(manager);
        return Result.success();
    }

    /**
     * 批量分配资源管辖权限
     */
    @PostMapping("/department-managers/batch")
    @PreAuthorize("hasAuthority('system:resource:assign')")
    public Result<Void> assignResourceManagersBatch(@RequestBody List<ResourceDepartmentManager> managers) {
        resourceDepartmentService.assignResourceManagersBatch(managers);
        return Result.success();
    }

    /**
     * 取消资源管辖权限
     */
    @DeleteMapping("/department-managers/{id}")
    @PreAuthorize("hasAuthority('system:resource:cancel')")
    public Result<Void> cancelResourceManager(@PathVariable Long id) {
        resourceDepartmentService.cancelResourceManager(id);
        return Result.success();
    }

    /**
     * 更新管辖状态
     */
    @PutMapping("/department-managers/{id}/status/{status}")
    @PreAuthorize("hasAuthority('system:resource:update')")
    public Result<Void> updateManagerStatus(@PathVariable Long id, @PathVariable Integer status) {
        resourceDepartmentService.updateManagerStatus(id, status);
        return Result.success();
    }

    /**
     * 获取部门管辖统计信息
     */
    @GetMapping("/department/{departmentId}/stats")
    @PreAuthorize("hasAuthority('system:resource:stats')")
    public Result<Map<String, Object>> getDepartmentManageStats(@PathVariable Long departmentId) {
        Map<String, Object> stats = resourceDepartmentService.getDepartmentManageStats(departmentId);
        return Result.success(stats);
    }

    /**
     * 检查当前用户对资源的权限
     */
    @GetMapping("/check-permission/{resourceType}/{resourceId}")
    public Result<Boolean> checkResourcePermission(
            @PathVariable String resourceType,
            @PathVariable Long resourceId,
            @RequestParam(required = false) String permissionType,
            Authentication authentication) {

        Long userId = SecurityUtils.getCurrentUserId(authentication);
        boolean hasPermission;

        if (permissionType != null) {
            hasPermission = resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId, permissionType);
        } else {
            hasPermission = resourceDepartmentService.hasResourcePermission(userId, resourceType, resourceId);
        }

        return Result.success(hasPermission);
    }

    /**
     * 获取用户可访问的资源ID列表
     */
    @GetMapping("/user-accessible-resources/{resourceType}")
    public Result<List<Long>> getUserAccessibleResources(
            @PathVariable String resourceType,
            Authentication authentication) {

        Long userId = SecurityUtils.getCurrentUserId(authentication);
        List<Long> resources = resourceDepartmentService.getUserAccessibleResources(userId, resourceType);
        return Result.success(resources);
    }

    /**
     * 资源类型选项
     */
    @GetMapping("/resource-types")
    public Result<List<Map<String, String>>> getResourceTypes() {
        List<Map<String, String>> resourceTypes = new java.util.ArrayList<>();
        resourceTypes.add(createOption("BUILDING", "建筑物"));
        resourceTypes.add(createOption("FLOOR", "楼层"));
        resourceTypes.add(createOption("SHOP", "铺位"));
        resourceTypes.add(createOption("ADVERTISING", "广告位"));
        resourceTypes.add(createOption("SHARED_SPACE", "共享空间"));
        resourceTypes.add(createOption("PARKING", "车位"));
        resourceTypes.add(createOption("WAREHOUSE", "仓库"));
        return Result.success(resourceTypes);
    }

    /**
     * 管理类型选项
     */
    @GetMapping("/manage-types")
    public Result<List<Map<String, String>>> getManageTypes() {
        List<Map<String, String>> manageTypes = new java.util.ArrayList<>();
        manageTypes.add(createOption("FULL", "全部管理"));
        manageTypes.add(createOption("PARTIAL", "部分管理"));
        manageTypes.add(createOption("SUPERVISE", "监督"));
        return Result.success(manageTypes);
    }

    /**
     * 权限类型选项
     */
    @GetMapping("/permission-types")
    public Result<List<Map<String, String>>> getPermissionTypes() {
        List<Map<String, String>> permissionTypes = new java.util.ArrayList<>();
        permissionTypes.add(createOption("VIEW", "查看"));
        permissionTypes.add(createOption("EDIT", "编辑"));
        permissionTypes.add(createOption("DELETE", "删除"));
        permissionTypes.add(createOption("ASSIGN", "分配"));
        permissionTypes.add(createOption("APPROVE", "审批"));
        permissionTypes.add(createOption("RENT", "租赁"));
        return Result.success(permissionTypes);
    }

    /**
     * 创建选项Map
     */
    private Map<String, String> createOption(String code, String name) {
        Map<String, String> map = new java.util.HashMap<>();
        map.put("code", code);
        map.put("name", name);
        return map;
    }
}