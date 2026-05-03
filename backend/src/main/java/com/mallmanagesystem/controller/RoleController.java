package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.annotation.RequirePermission;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.BatchPermissionDTO;
import com.mallmanagesystem.dto.RolePermissionDTO;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysMenu;
import com.mallmanagesystem.service.RoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Arrays;
import java.util.List;

/**
 * 角色控制器
 *
 * <p>异常处理统一交由 GlobalExceptionHandler，方法体不再做冗余 try-catch。
 */
@Slf4j
@RestController
@RequestMapping("/role")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    /**
     * 获取角色列表
     */
    @GetMapping("/list")
    @RequirePermission(permissions = {"system:role:list"})
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<SysRole>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String roleName) {
        log.info("获取角色列表，页码：{}，每页数量：{}，角色名称：{}", page, size, roleName);
        return Result.success(roleService.getAllRoles());
    }

    /**
     * 根据用户ID获取角色
     */
    @GetMapping("/user/{userId}")
    public Result<List<SysRole>> getRolesByUserId(@PathVariable Long userId) {
        log.info("根据用户ID获取角色，用户ID：{}", userId);
        return Result.success(roleService.getRolesByUserId(userId));
    }

    /**
     * 获取角色的权限ID列表
     */
    @GetMapping("/{roleId}/permissions")
    @RequirePermission(permissions = {"system:role:list"})
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<Long>> getRolePermissions(@PathVariable Long roleId) {
        log.info("获取角色权限列表，角色ID：{}", roleId);
        return Result.success(roleService.getMenuIdsByRoleId(roleId));
    }

    /**
     * 分配角色权限
     */
    @PostMapping("/{roleId}/permissions")
    @RequirePermission(permissions = {"system:role:edit"})
    @PreAuthorize("hasAuthority('system:role:edit')")
    @Log(module = "角色管理", function = "分配权限", description = "分配角色权限", businessType = Log.BusinessType.GRANT, operationType = "GRANT")
    public Result<String> assignPermissions(@PathVariable Long roleId,
                                           @RequestBody RolePermissionDTO rolePermissionDTO) {
        log.info("分配角色权限，角色ID：{}，权限ID列表：{}", roleId, rolePermissionDTO.getMenuIds());
        boolean success = roleService.assignRolePermissions(roleId, rolePermissionDTO);
        return success ? Result.success("权限分配成功") : Result.error("权限分配失败");
    }

    /**
     * 获取所有权限树（用于权限配置）
     */
    @GetMapping("/permissions/tree")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<SysMenu>> getPermissionTree() {
        log.info("获取权限树");
        return Result.success(roleService.getPermissionTree());
    }

    /**
     * 根据角色ID获取角色详情
     */
    @GetMapping("/{roleId}")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<SysRole> getRoleById(@PathVariable Long roleId) {
        log.info("获取角色详情，角色ID：{}", roleId);
        SysRole role = roleService.getRoleById(roleId);
        return role != null ? Result.success(role) : Result.error("角色不存在");
    }

    /**
     * 创建角色
     */
    @PostMapping("/create")
    @RequirePermission(permissions = {"system:role:add"}, system = true)
    @PreAuthorize("hasAuthority('system:role:add')")
    @Log(module = "角色管理", function = "创建角色", description = "创建角色", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<String> createRole(@Valid @RequestBody SysRole role) {
        log.info("创建角色，角色信息：{}", role);

        // 验证必要字段
        if (!StringUtils.hasText(role.getRoleName())) {
            return Result.error("角色名称不能为空");
        }
        if (!StringUtils.hasText(role.getRoleKey())) {
            return Result.error("角色权限字符串不能为空");
        }
        if (role.getRoleSort() == null || role.getRoleSort() < 0) {
            return Result.error("显示排序必须为非负整数");
        }
        if (role.getStatus() == null) {
            role.setStatus(1); // 默认启用
        }

        boolean success = roleService.createRole(role);
        return success ? Result.success("角色创建成功") : Result.error("角色创建失败");
    }

    /**
     * 更新角色
     */
    @PutMapping("/update")
    @RequirePermission(permissions = {"system:role:edit"}, system = true)
    @PreAuthorize("hasAuthority('system:role:edit')")
    @Log(module = "角色管理", function = "更新角色", description = "更新角色信息", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<String> updateRole(@Valid @RequestBody SysRole role) {
        log.info("更新角色，角色信息：{}", role);

        // 验证必要字段
        if (role.getId() == null) {
            return Result.error("角色ID不能为空");
        }
        if (!StringUtils.hasText(role.getRoleName())) {
            return Result.error("角色名称不能为空");
        }
        if (!StringUtils.hasText(role.getRoleKey())) {
            return Result.error("角色权限字符串不能为空");
        }
        if (role.getRoleSort() == null || role.getRoleSort() < 0) {
            return Result.error("显示排序必须为非负整数");
        }

        boolean success = roleService.updateRole(role);
        return success ? Result.success("角色更新成功") : Result.error("角色更新失败");
    }

    /**
     * 更新角色状态
     */
    @PutMapping("/{roleId}/status/{status}")
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<String> updateRoleStatus(@PathVariable Long roleId, @PathVariable Integer status) {
        log.info("更新角色状态，角色ID：{}，状态：{}", roleId, status);
        boolean success = roleService.updateRoleStatus(roleId, status);
        return success ? Result.success("角色状态更新成功") : Result.error("角色状态更新失败");
    }

    /**
     * 删除角色
     */
    @DeleteMapping("/{roleId}")
    @RequirePermission(permissions = {"system:role:remove"}, admin = true)
    @PreAuthorize("hasAuthority('system:role:remove')")
    @Log(module = "角色管理", function = "删除角色", description = "删除角色", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<String> deleteRole(@PathVariable Long roleId) {
        log.info("删除角色，角色ID：{}", roleId);
        boolean success = roleService.deleteRole(roleId);
        return success ? Result.success("角色删除成功") : Result.error("角色删除失败");
    }

    /**
     * 批量删除角色
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('system:role:remove')")
    public Result<String> deleteRolesByIds(@RequestBody List<Long> roleIds) {
        log.info("批量删除角色，角色ID列表：{}", roleIds);
        int count = roleService.deleteRolesByIds(roleIds);
        return Result.success("成功删除 " + count + " 个角色");
    }

    /**
     * 批量分配角色权限
     */
    @PostMapping("/batch/permissions")
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<String> batchAssignPermissions(@RequestBody BatchPermissionDTO batchPermissionDTO) {
        log.info("批量分配角色权限，角色权限映射：{}", batchPermissionDTO.getRolePermissions());
        int successCount = 0;
        for (RolePermissionDTO rolePermission : batchPermissionDTO.getRolePermissions()) {
            if (roleService.assignRolePermissions(rolePermission.getRoleId(), rolePermission)) {
                successCount++;
            }
        }
        return Result.success("成功为 " + successCount + " 个角色分配权限");
    }

    /**
     * 复制角色权限
     */
    @PostMapping("/{sourceRoleId}/copy-permissions/{targetRoleId}")
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<String> copyRolePermissions(@PathVariable Long sourceRoleId, @PathVariable Long targetRoleId) {
        log.info("复制角色权限，源角色ID：{}，目标角色ID：{}", sourceRoleId, targetRoleId);
        // 获取源角色权限
        List<Long> sourceMenuIds = roleService.getMenuIdsByRoleId(sourceRoleId);
        if (sourceMenuIds.isEmpty()) {
            return Result.error("源角色无权限可复制");
        }

        // 分配给目标角色
        RolePermissionDTO rolePermissionDTO = new RolePermissionDTO();
        rolePermissionDTO.setMenuIds(sourceMenuIds);
        boolean success = roleService.assignRolePermissions(targetRoleId, rolePermissionDTO);

        return success ? Result.success("权限复制成功") : Result.error("权限复制失败");
    }

    /**
     * 检查角色名称唯一性
     */
    @GetMapping("/check-name")
    public Result<Boolean> checkRoleNameUnique(@RequestParam String roleName,
                                            @RequestParam(required = false) Long roleId) {
        log.info("检查角色名称唯一性，角色名称：{}，排除角色ID：{}", roleName, roleId);
        int count = roleService.checkRoleNameUnique(roleName, roleId);
        return Result.success(count == 0);
    }

    /**
     * 检查角色键唯一性
     */
    @GetMapping("/check-key")
    public Result<Boolean> checkRoleKeyUnique(@RequestParam String roleKey,
                                           @RequestParam(required = false) Long roleId) {
        log.info("检查角色键唯一性，角色键：{}，排除角色ID：{}", roleKey, roleId);
        int count = roleService.checkRoleKeyUnique(roleKey, roleId);
        return Result.success(count == 0);
    }

    /**
     * 根据角色键获取角色信息
     */
    @GetMapping("/by-key/{roleKey}")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<SysRole> getRoleByKey(@PathVariable String roleKey) {
        log.info("根据角色键获取角色信息，角色键：{}", roleKey);
        SysRole role = roleService.getRoleByKey(roleKey);
        return role != null ? Result.success(role) : Result.error("角色不存在");
    }

    /**
     * 获取角色统计信息
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<Object> getRoleStatistics() {
        log.info("获取角色统计信息");
        List<SysRole> allRoles = roleService.getAllRoles();
        long totalRoles = allRoles.size();
        long activeRoles = allRoles.stream().filter(role -> role.getStatus() == 1).count();
        long inactiveRoles = totalRoles - activeRoles;

        return Result.success(new java.util.HashMap<String, Object>() {{
            put("totalRoles", totalRoles);
            put("activeRoles", activeRoles);
            put("inactiveRoles", inactiveRoles);
            put("activeRate", totalRoles > 0 ? (double) activeRoles / totalRoles * 100 : 0);
        }});
    }

    /**
     * 获取角色权限树（包含已选中的权限）
     */
    @GetMapping("/{roleId}/permission-tree")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<Object> getRolePermissionTree(@PathVariable Long roleId) {
        log.info("获取角色权限树，角色ID：{}", roleId);
        List<SysMenu> permissionTree = roleService.getPermissionTree();
        List<Long> checkedMenuIds = roleService.getMenuIdsByRoleId(roleId);

        return Result.success(new java.util.HashMap<String, Object>() {{
            put("permissionTree", permissionTree);
            put("checkedMenuIds", checkedMenuIds);
        }});
    }

    /**
     * 批量更新角色状态
     */
    @PutMapping("/batch-status")
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<Integer> batchUpdateStatus(@RequestBody Long[] roleIds, @RequestParam Integer status) {
        log.info("批量更新角色状态，角色ID列表：{}，状态：{}", Arrays.toString(roleIds), status);
        int count = 0;
        for (Long roleId : roleIds) {
            if (roleService.updateRoleStatus(roleId, status)) {
                count++;
            }
        }
        return Result.success("批量更新角色状态成功，共更新 " + count + " 个角色");
    }

    /**
     * 角色权限继承
     */
    @PostMapping("/{sourceRoleId}/inherit/{targetRoleId}")
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<String> inheritPermissions(@PathVariable Long sourceRoleId,
                                           @PathVariable Long targetRoleId,
                                           @RequestParam(required = false, defaultValue = "true") Boolean replace) {
        log.info("角色权限继承，源角色ID：{}，目标角色ID：{}，替换模式：{}", sourceRoleId, targetRoleId, replace);
        // 获取源角色权限
        List<Long> sourceMenuIds = roleService.getMenuIdsByRoleId(sourceRoleId);
        if (sourceMenuIds.isEmpty()) {
            return Result.error("源角色无权限可继承");
        }

        // 获取目标角色已有权限
        List<Long> targetMenuIds = roleService.getMenuIdsByRoleId(targetRoleId);

        // 根据模式处理权限
        List<Long> finalMenuIds;
        if (replace) {
            // 替换模式：直接使用源角色权限
            finalMenuIds = sourceMenuIds;
        } else {
            // 合并模式：合并两个角色的权限
            finalMenuIds = new java.util.ArrayList<>(targetMenuIds);
            for (Long menuId : sourceMenuIds) {
                if (!finalMenuIds.contains(menuId)) {
                    finalMenuIds.add(menuId);
                }
            }
        }

        // 分权限给目标角色
        RolePermissionDTO rolePermissionDTO = new RolePermissionDTO();
        rolePermissionDTO.setMenuIds(finalMenuIds);
        boolean success = roleService.assignRolePermissions(targetRoleId, rolePermissionDTO);

        return success
                ? Result.success("权限继承成功，" + (replace ? "替换" : "合并") + "了 " + finalMenuIds.size() + " 个权限")
                : Result.error("权限继承失败");
    }

    // ==================== 数据权限管理相关API ====================

    /**
     * 获取角色数据权限（部门权限）
     */
    @GetMapping("/{roleId}/data-permissions")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<Object> getRoleDataPermissions(@PathVariable Long roleId) {
        log.info("获取角色数据权限，角色ID：{}", roleId);
        SysRole role = roleService.getRoleById(roleId);
        if (role == null) {
            return Result.error("角色不存在");
        }

        // 获取角色部门权限
        List<Long> deptIds = roleService.getRoleDeptIds(roleId);

        return Result.success(new java.util.HashMap<String, Object>() {{
            put("dataScope", role.getDataScope());
            put("deptIds", deptIds);
        }});
    }

    /**
     * 分配角色数据权限
     */
    @PostMapping("/{roleId}/data-permissions")
    @PreAuthorize("hasAuthority('system:role:edit')")
    public Result<String> assignDataPermissions(@PathVariable Long roleId,
                                              @RequestBody java.util.Map<String, Object> dataPermissionMap) {
        log.info("分配角色数据权限，角色ID：{}，数据权限：{}", roleId, dataPermissionMap);
        Integer dataScope = Integer.parseInt(dataPermissionMap.get("dataScope").toString());
        @SuppressWarnings("unchecked")
        List<Long> deptIds = (List<Long>) dataPermissionMap.get("deptIds");

        // 更新角色的数据权限范围
        SysRole role = new SysRole();
        role.setId(roleId);
        role.setDataScope(dataScope.toString());

        boolean success = roleService.updateRole(role);
        if (!success) {
            return Result.error("更新角色数据权限范围失败");
        }

        // 如果是自定义数据权限，保存部门权限
        if ("2".equals(dataScope.toString()) && deptIds != null && !deptIds.isEmpty()) {
            success = roleService.assignRoleDeptPermissions(roleId, deptIds);
            if (!success) {
                return Result.error("保存角色部门权限失败");
            }
        } else {
            // 清除自定义部门权限
            roleService.deleteRoleDeptPermissions(roleId);
        }

        return Result.success("数据权限分配成功");
    }

    /**
     * 获取数据权限范围选项
     */
    @GetMapping("/data-scope-options")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<List<java.util.Map<String, Object>>> getDataScopeOptions() {
        log.info("获取数据权限范围选项");
        List<java.util.Map<String, Object>> options = new java.util.ArrayList<>();

        options.add(new java.util.HashMap<String, Object>() {{
            put("value", "1");
            put("label", "全部数据权限");
            put("description", "可以查看所有数据");
            put("level", 0);
        }});

        options.add(new java.util.HashMap<String, Object>() {{
            put("value", "2");
            put("label", "自定义数据权限");
            put("description", "可以查看指定部门的数据");
            put("level", 1);
        }});

        options.add(new java.util.HashMap<String, Object>() {{
            put("value", "3");
            put("label", "本部门数据权限");
            put("description", "只能查看本部门的数据");
            put("level", 2);
        }});

        options.add(new java.util.HashMap<String, Object>() {{
            put("value", "4");
            put("label", "本部门及以下数据权限");
            put("description", "可以查看本部门及子部门的数据");
            put("level", 3);
        }});

        return Result.success(options);
    }

    /**
     * 获取权限类型统计
     */
    @GetMapping("/permission-stats")
    @PreAuthorize("hasAuthority('system:role:list')")
    public Result<Object> getPermissionStats() {
        log.info("获取权限类型统计");
        List<SysMenu> allMenus = roleService.getPermissionTree();

        int menuCount = 0;
        int functionCount = 0;

        for (SysMenu menu : allMenus) {
            if ("F".equals(menu.getMenuType())) {
                functionCount++;
            } else if ("C".equals(menu.getMenuType()) || "M".equals(menu.getMenuType())) {
                menuCount++;
            }
        }

        java.util.HashMap<String, Object> statistics = new java.util.HashMap<>();
        statistics.put("menuCount", menuCount);
        statistics.put("functionCount", functionCount);
        statistics.put("totalCount", menuCount + functionCount);
        statistics.put("functionPercentage", menuCount + functionCount > 0 ? (double) functionCount / (menuCount + functionCount) * 100 : 0);

        return Result.success(statistics);
    }
}
