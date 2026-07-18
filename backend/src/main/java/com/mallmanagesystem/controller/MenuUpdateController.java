package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysMenu;
import com.mallmanagesystem.service.IMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * 临时菜单更新控制器
 * 用于更新资产管理菜单配置
 */
@Slf4j
@RestController
@RequestMapping("/admin/temp")
public class MenuUpdateController {

    @Autowired
    private IMenuService menuService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 更新资产管理菜单 - 添加index页面
     * 访问: POST /api/admin/temp/update-asset-menu
     */
    @PostMapping("/update-asset-menu")
    public Result<String> updateAssetMenu() {
        try {
            // 1. 检查是否已存在菜单 1104
            SysMenu existingMenu = menuService.getById(1104L);

            if (existingMenu == null) {
                // 2. 创建新的资产管理首页菜单
                SysMenu indexMenu = new SysMenu();
                indexMenu.setId(1104L);
                indexMenu.setMenuName("资产管理首页");
                indexMenu.setParentId(1100L);
                indexMenu.setOrderNum(0);
                indexMenu.setPath("index");
                indexMenu.setComponent("asset/index");
                indexMenu.setMenuType("C"); // C=菜单
                indexMenu.setVisible(0);    // 0=显示
                indexMenu.setStatus(1);     // 1=正常
                indexMenu.setPerms("asset:list");
                indexMenu.setIcon("House");
                indexMenu.setCreateBy("system");
                indexMenu.setCreateTime(LocalDateTime.now());
                indexMenu.setRemark("资产管理统一入口，包含建筑物、楼层、铺位管理");

                menuService.createMenu(indexMenu);
            } else {
                // 更新现有菜单
                existingMenu.setComponent("asset/index");
                existingMenu.setMenuType("C");
                existingMenu.setVisible(0);
                existingMenu.setStatus(1);
                existingMenu.setPerms("asset:list");
                existingMenu.setUpdateBy("system");
                existingMenu.setUpdateTime(LocalDateTime.now());
                menuService.updateMenu(existingMenu);
            }

            // 3. 使用 JDBC 直接插入角色菜单关联（避免复杂的Mapper依赖）
            assignMenuToRole(1L, 1104L); // 超级管理员
            assignMenuToRole(2L, 1104L); // 运营经理
            assignMenuToRole(3L, 1104L); // 招商经理

            return Result.success("资产管理菜单更新成功！已添加/更新菜单 ID 1104 (asset/index)，请退出重新登录。");
        } catch (Exception e) {
            log.error("异常堆栈", e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    /**
     * 为角色分配菜单权限 - 使用JDBC直接执行
     */
    private void assignMenuToRole(Long roleId, Long menuId) {
        try {
            // 检查是否已存在关联
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_role_menu WHERE role_id = ? AND menu_id = ?",
                Integer.class,
                roleId, menuId
            );

            if (count != null && count > 0) {
                return; // 已存在，跳过
            }

            // 创建新的角色菜单关联
            jdbcTemplate.update(
                "INSERT INTO sys_role_menu (role_id, menu_id) VALUES (?, ?)",
                roleId, menuId
            );
        } catch (Exception e) {
            // 忽略重复键错误或其他异常
            System.err.println("分配角色菜单权限时出错: " + e.getMessage());
        }
    }
}
