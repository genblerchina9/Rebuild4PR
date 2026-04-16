package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.annotation.RequirePermission;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.MenuCreateRequest;
import com.mallmanagesystem.dto.MenuOrderRequest;
import com.mallmanagesystem.entity.SysMenu;
import com.mallmanagesystem.service.IMenuService;
import com.mallmanagesystem.util.PermissionUtils;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

/**
 * 菜单管理控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@RestController
@RequestMapping("/menu")
@RequiredArgsConstructor
public class MenuController {

    private final IMenuService menuService;

    /**
     * 获取菜单列表
     */
    @GetMapping("/list")
    @RequirePermission(permissions = {"system:menu:list"})
    @PreAuthorize("hasAuthority('system:menu:list')")
    public Result<List<SysMenu>> list() {
        log.info("获取菜单列表");
        try {
            List<SysMenu> menus = menuService.listNormalMenus();
            return Result.success(menus);
        } catch (Exception e) {
            log.error("获取菜单列表失败", e);
            return Result.error("获取菜单列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取菜单树结构
     */
    @GetMapping("/tree")
    @RequirePermission(permissions = {"system:menu:list"})
    @PreAuthorize("hasAuthority('system:menu:list')")
    public Result<List<SysMenu>> tree() {
        log.info("获取菜单树");
        try {
            List<SysMenu> menuTree = menuService.getAllMenuTree();
            return Result.success(menuTree);
        } catch (Exception e) {
            log.error("获取菜单树失败", e);
            return Result.error("获取菜单树失败：" + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户的菜单树（无需特殊权限，只需登录）
     */
    @GetMapping("/current")
    public Result<List<SysMenu>> getCurrentUserMenuTree() {
        try {
            Long userId = SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.error(401, "用户未登录");
            }
            log.info("获取当前用户菜单树，用户ID：{}", userId);
            List<SysMenu> menuTree = menuService.getMenuTreeByUserId(userId);
            return Result.success(menuTree);
        } catch (Exception e) {
            log.error("获取当前用户菜单树失败", e);
            return Result.error("获取菜单树失败：" + e.getMessage());
        }
    }

    /**
     * 根据用户ID获取菜单树
     */
    @GetMapping("/user/{userId}")
    @RequirePermission(permissions = {"system:menu:list"}, owner = true)
    public Result<List<SysMenu>> getUserMenuTree(@PathVariable Long userId) {
        log.info("根据用户ID获取菜单树，用户ID：{}", userId);
        try {
            List<SysMenu> menuTree = menuService.getMenuTreeByUserId(userId);
            return Result.success(menuTree);
        } catch (Exception e) {
            log.error("根据用户ID获取菜单树失败，用户ID：{}", userId, e);
            return Result.error("获取用户菜单树失败：" + e.getMessage());
        }
    }

    /**
     * 根据菜单ID获取详细信息
     */
    @GetMapping("/{menuId}")
    @PreAuthorize("hasAuthority('system:menu:query')")
    public Result<SysMenu> getInfo(@PathVariable Long menuId) {
        log.info("获取菜单详细信息，菜单ID：{}", menuId);
        try {
            SysMenu menu = menuService.getById(menuId);
            if (menu == null) {
                return Result.error("菜单不存在");
            }
            return Result.success(menu);
        } catch (Exception e) {
            log.error("获取菜单详细信息失败，菜单ID：{}", menuId, e);
            return Result.error("获取菜单信息失败：" + e.getMessage());
        }
    }

    /**
     * 创建菜单
     */
    @PostMapping
    @RequirePermission(permissions = {"system:menu:add"}, system = true)
    @PreAuthorize("hasAuthority('system:menu:add')")
    @Log(module = "菜单管理", function = "创建菜单", description = "创建菜单", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<String> create(@Valid @RequestBody MenuCreateRequest request) {
        log.info("创建菜单，菜单名称：{}", request.getMenuName());
        try {
            SysMenu menu = new SysMenu();
            BeanUtils.copyProperties(request, menu);

            boolean result = menuService.createMenu(menu);
            if (result) {
                return Result.success("创建菜单成功");
            } else {
                return Result.error("创建菜单失败");
            }
        } catch (Exception e) {
            log.error("创建菜单失败，菜单名称：{}", request.getMenuName(), e);
            return Result.error("创建菜单失败：" + e.getMessage());
        }
    }

    /**
     * 更新菜单
     */
    @PutMapping
    @RequirePermission(permissions = {"system:menu:edit"}, system = true)
    @PreAuthorize("hasAuthority('system:menu:edit')")
    @Log(module = "菜单管理", function = "更新菜单", description = "更新菜单", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<String> update(@Valid @RequestBody SysMenu menu) {
        log.info("更新菜单，菜单ID：{}", menu.getId());
        try {
            boolean result = menuService.updateMenu(menu);
            if (result) {
                return Result.success("更新菜单成功");
            } else {
                return Result.error("更新菜单失败");
            }
        } catch (Exception e) {
            log.error("更新菜单失败，菜单ID：{}", menu.getId(), e);
            return Result.error("更新菜单失败：" + e.getMessage());
        }
    }

    /**
     * 删除菜单
     */
    @DeleteMapping("/{menuId}")
    @RequirePermission(permissions = {"system:menu:remove"}, admin = true)
    @PreAuthorize("hasAuthority('system:menu:remove')")
    @Log(module = "菜单管理", function = "删除菜单", description = "删除菜单", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<String> remove(@PathVariable Long menuId) {
        log.info("删除菜单，菜单ID：{}", menuId);
        try {
            boolean result = menuService.deleteMenu(menuId);
            if (result) {
                return Result.success("删除菜单成功");
            } else {
                return Result.error("删除菜单失败");
            }
        } catch (Exception e) {
            log.error("删除菜单失败，菜单ID：{}", menuId, e);
            return Result.error("删除菜单失败：" + e.getMessage());
        }
    }

    /**
     * 批量删除菜单
     */
    @DeleteMapping
    @PreAuthorize("hasAuthority('system:menu:remove')")
    public Result<String> removes(@RequestBody List<Long> menuIds) {
        log.info("批量删除菜单，菜单ID列表：{}", menuIds);
        try {
            boolean result = menuService.deleteMenus(menuIds);
            if (result) {
                return Result.success("批量删除菜单成功");
            } else {
                return Result.error("批量删除菜单失败");
            }
        } catch (Exception e) {
            log.error("批量删除菜单失败，菜单ID列表：{}", menuIds, e);
            return Result.error("批量删除菜单失败：" + e.getMessage());
        }
    }

    /**
     * 更新菜单状态
     */
    @PutMapping("/status")
    @PreAuthorize("hasAuthority('system:menu:edit')")
    public Result<String> updateStatus(@RequestParam Long menuId, @RequestParam Integer status) {
        log.info("更新菜单状态，菜单ID：{}，状态：{}", menuId, status);
        try {
            boolean result = menuService.updateMenuStatus(menuId, status);
            if (result) {
                return Result.success("更新菜单状态成功");
            } else {
                return Result.error("更新菜单状态失败");
            }
        } catch (Exception e) {
            log.error("更新菜单状态失败，菜单ID：{}，状态：{}", menuId, status, e);
            return Result.error("更新菜单状态失败：" + e.getMessage());
        }
    }

    /**
     * 批量更新菜单排序
     */
    @PutMapping("/order")
    @PreAuthorize("hasAuthority('system:menu:edit')")
    public Result<String> updateMenuOrders(@RequestBody List<MenuOrderRequest> orders) {
        log.info("批量更新菜单排序，数量：{}", orders != null ? orders.size() : 0);
        try {
            menuService.updateMenuOrders(orders);
            return Result.success("更新排序成功");
        } catch (Exception e) {
            log.error("批量更新菜单排序失败", e);
            return Result.error("更新排序失败：" + e.getMessage());
        }
    }

    /**
     * 检查菜单名称是否唯一
     */
    @GetMapping("/check-name-unique")
    public Result<Boolean> checkMenuNameUnique(@RequestParam String menuName,
                                             @RequestParam Long parentId,
                                             @RequestParam(required = false) Long excludeMenuId) {
        log.info("检查菜单名称唯一性，菜单名称：{}，父菜单ID：{}，排除菜单ID：{}", menuName, parentId, excludeMenuId);
        try {
            boolean isUnique = menuService.checkMenuNameUnique(menuName, parentId, excludeMenuId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查菜单名称唯一性失败，菜单名称：{}", menuName, e);
            return Result.error("检查菜单名称唯一性失败：" + e.getMessage());
        }
    }

    /**
     * 根据角色ID获取菜单列表
     */
    @GetMapping("/role/{roleId}")
    @PreAuthorize("hasAuthority('system:menu:list')")
    public Result<List<SysMenu>> getMenusByRoleId(@PathVariable Long roleId) {
        log.info("根据角色ID获取菜单列表，角色ID：{}", roleId);
        try {
            List<SysMenu> menus = menuService.getMenusByRoleId(roleId);
            return Result.success(menus);
        } catch (Exception e) {
            log.error("根据角色ID获取菜单列表失败，角色ID：{}", roleId, e);
            return Result.error("获取角色菜单列表失败：" + e.getMessage());
        }
    }
}