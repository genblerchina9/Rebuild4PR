package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 资源管理控制器（简化版用于测试）
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-29
 */
@RestController
@RequestMapping("/rm-simple")
public class ResourceManagementControllerSimple {

    /**
     * 资源类型选项
     */
    @GetMapping("/resource-types")
    public Result<List<Map<String, String>>> getResourceTypes() {
        List<Map<String, String>> resourceTypes = new ArrayList<>();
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
        List<Map<String, String>> manageTypes = new ArrayList<>();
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
        List<Map<String, String>> permissionTypes = new ArrayList<>();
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
        Map<String, String> map = new HashMap<>();
        map.put("code", code);
        map.put("name", name);
        return map;
    }

    /**
     * 测试端点
     */
    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("简化版ResourceManagementController工作正常！");
    }
}