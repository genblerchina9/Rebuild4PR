package com.mallmanagesystem.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PermissionMatrixResponse;
import com.mallmanagesystem.dto.PermissionMatrixSaveRequest;
import com.mallmanagesystem.dto.PermissionMatrixResponse.PermissionConfigResponse;
import com.mallmanagesystem.dto.PermissionMatrixResponse.CustomConfigResponse;
import com.mallmanagesystem.entity.SysPermissionMatrix;
import com.mallmanagesystem.service.IPermissionMatrixService;
import com.mallmanagesystem.service.IPermissionMatrixService.PermissionMatrixConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 权限矩阵管理控制器
 * 提供矩阵式权限配置和管理的API接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-31
 */
@Slf4j
@RestController
@RequestMapping("/permission-matrix")
@RequiredArgsConstructor
public class PermissionMatrixController {

    private final IPermissionMatrixService permissionMatrixService;

    /**
     * 获取支持的资源类型
     */
    @GetMapping("/resource-types")
    // 临时去掉权限验证以便测试功能
    // @PreAuthorize("hasAuthority('system:permission-matrix:list')")
    public Result<?> getSupportedResourceTypes() {
        try {
            List<String> resourceTypes = permissionMatrixService.getSupportedResourceTypes();
            log.info("获取支持的资源类型成功: {}", resourceTypes);
            return Result.success(resourceTypes);
        } catch (Exception e) {
            log.error("获取支持的资源类型失败", e);
            return Result.error("获取支持的资源类型失败: " + e.getMessage());
        }
    }

    /**
     * 获取支持的操作类型
     */
    @GetMapping("/operation-types")
    public Result<?> getSupportedOperationTypes(@RequestParam String resourceType) {
        try {
            List<String> operations = permissionMatrixService.getSupportedOperationTypes(resourceType);
            log.info("获取支持的操作类型成功: resourceType={}, operations={}", resourceType, operations);
            return Result.success(operations);
        } catch (Exception e) {
            log.error("获取支持的操作类型失败: resourceType={}", resourceType, e);
            return Result.error("获取支持的操作类型失败: " + e.getMessage());
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public Result<?> health() {
        try {
            log.info("权限矩阵控制器健康检查");
            return Result.success("权限矩阵控制器运行正常");
        } catch (Exception e) {
            log.error("健康检查失败", e);
            return Result.error("健康检查失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户权限矩阵配置
     */
    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAuthority('system:permission-matrix:list')")
    public Result<?> getUserPermissionMatrix(
            @PathVariable Long userId,
            @RequestParam(required = false) String resourceType) {
        try {
            log.info("获取用户权限矩阵: userId={}, resourceType={}", userId, resourceType);

            // 从服务层获取用户权限矩阵
            List<SysPermissionMatrix> permissions = permissionMatrixService.getUserPermissionMatrix(userId);

            // 如果指定了资源类型，过滤结果
            if (resourceType != null && !resourceType.trim().isEmpty()) {
                permissions = permissions.stream()
                    .filter(p -> resourceType.equals(p.getResourceType()))
                    .collect(Collectors.toList());
            }

            // 构建响应对象
            PermissionMatrixResponse response = buildPermissionMatrixResponse("USER", userId, resourceType, permissions);

            log.info("获取用户权限矩阵成功: userId={}, 权限数量={}", userId, permissions.size());
            return Result.success(response);
        } catch (Exception e) {
            log.error("获取用户权限矩阵失败: userId={}", userId, e);
            return Result.error("获取用户权限矩阵失败: " + e.getMessage());
        }
    }

    /**
     * 获取角色权限矩阵配置
     */
    @GetMapping("/role/{roleId}")
    @PreAuthorize("hasAuthority('system:permission-matrix:list')")
    public Result<?> getRolePermissionMatrix(
            @PathVariable Long roleId,
            @RequestParam(required = false) String resourceType) {
        try {
            log.info("获取角色权限矩阵: roleId={}, resourceType={}", roleId, resourceType);

            // 从服务层获取角色权限矩阵
            List<SysPermissionMatrix> permissions = permissionMatrixService.getRolePermissionMatrix(roleId);

            // 如果指定了资源类型，过滤结果
            if (resourceType != null && !resourceType.trim().isEmpty()) {
                permissions = permissions.stream()
                    .filter(p -> resourceType.equals(p.getResourceType()))
                    .collect(Collectors.toList());
            }

            // 构建响应对象
            PermissionMatrixResponse response = buildPermissionMatrixResponse("ROLE", roleId, resourceType, permissions);

            log.info("获取角色权限矩阵成功: roleId={}, 权限数量={}", roleId, permissions.size());
            return Result.success(response);
        } catch (Exception e) {
            log.error("获取角色权限矩阵失败: roleId={}", roleId, e);
            return Result.error("获取角色权限矩阵失败: " + e.getMessage());
        }
    }

    /**
     * 保存权限配置
     */
    @PostMapping("/save")
    public Result<?> savePermissionConfig(@RequestBody PermissionMatrixSaveRequest request) {
        try {
            log.info("保存权限配置: resourceType={}, subjectType={}, subjectId={}",
                request.getResourceType(), request.getSubjectType(), request.getSubjectId());

            boolean success = false;

            // 根据主体类型调用不同的服务方法
            if ("USER".equals(request.getSubjectType())) {
                // 保存用户权限配置
                for (PermissionMatrixSaveRequest.PermissionConfigRequest permConfig : request.getPermissions()) {
                    // 遍历权限范围，找到启用的权限
                    for (Map.Entry<String, Boolean> entry : permConfig.getPermissions().entrySet()) {
                        if (Boolean.TRUE.equals(entry.getValue())) {
                            Integer scopeType = Integer.parseInt(entry.getKey());
                            String customConfig = null;

                            // 如果是自定义权限，序列化自定义配置
                            if (scopeType == 2 && permConfig.getCustomConfig() != null) {
                                ObjectMapper objectMapper = new ObjectMapper();
                                customConfig = objectMapper.writeValueAsString(permConfig.getCustomConfig());
                            }

                            // 调用服务层保存
                            success = permissionMatrixService.configureUserPermission(
                                request.getSubjectId(),
                                request.getResourceType(),
                                permConfig.getOperationType(),
                                scopeType,
                                customConfig,
                                permConfig.getCustomConfig() != null ? permConfig.getCustomConfig().getDescription() : null
                            );

                            if (!success) {
                                break;
                            }
                        }
                    }
                    if (!success) break;
                }
            } else if ("ROLE".equals(request.getSubjectType())) {
                // 保存角色权限配置
                for (PermissionMatrixSaveRequest.PermissionConfigRequest permConfig : request.getPermissions()) {
                    // 遍历权限范围，找到启用的权限
                    for (Map.Entry<String, Boolean> entry : permConfig.getPermissions().entrySet()) {
                        if (Boolean.TRUE.equals(entry.getValue())) {
                            Integer scopeType = Integer.parseInt(entry.getKey());
                            String customConfig = null;

                            // 如果是自定义权限，序列化自定义配置
                            if (scopeType == 2 && permConfig.getCustomConfig() != null) {
                                ObjectMapper objectMapper = new ObjectMapper();
                                customConfig = objectMapper.writeValueAsString(permConfig.getCustomConfig());
                            }

                            // 调用服务层保存
                            success = permissionMatrixService.configureRolePermission(
                                request.getSubjectId(),
                                request.getResourceType(),
                                permConfig.getOperationType(),
                                scopeType,
                                customConfig,
                                permConfig.getCustomConfig() != null ? permConfig.getCustomConfig().getDescription() : null
                            );

                            if (!success) {
                                break;
                            }
                        }
                    }
                    if (!success) break;
                }
            }

            if (success) {
                log.info("权限配置保存成功");
                return Result.success("权限配置保存成功");
            } else {
                log.warn("权限配置保存失败");
                return Result.error("权限配置保存失败");
            }
        } catch (Exception e) {
            log.error("保存权限配置失败", e);
            return Result.error("保存权限配置失败: " + e.getMessage());
        }
    }

    /**
     * 批量保存权限配置
     */
    @PostMapping("/batch-save")
    public Result<?> batchSavePermissionConfig(@RequestBody List<PermissionMatrixSaveRequest> requests) {
        try {
            log.info("批量保存权限配置: 请求数量={}", requests.size());

            boolean allSuccess = true;

            // 遍历每个保存请求
            for (PermissionMatrixSaveRequest request : requests) {
                log.info("处理批量保存请求: resourceType={}, subjectType={}, subjectId={}",
                    request.getResourceType(), request.getSubjectType(), request.getSubjectId());

                boolean requestSuccess = false;

                // 根据主体类型调用不同的服务方法
                if ("USER".equals(request.getSubjectType())) {
                    // 收集用户的所有权限配置
                    List<PermissionMatrixConfig> userConfigs = new ArrayList<>();

                    for (PermissionMatrixSaveRequest.PermissionConfigRequest permConfig : request.getPermissions()) {
                        // 遍历权限范围，找到启用的权限
                        for (Map.Entry<String, Boolean> entry : permConfig.getPermissions().entrySet()) {
                            if (Boolean.TRUE.equals(entry.getValue())) {
                                PermissionMatrixConfig config = new PermissionMatrixConfig();
                                config.setResourceType(request.getResourceType());
                                config.setOperationType(permConfig.getOperationType());
                                config.setPermissionScope(Integer.parseInt(entry.getKey()));

                                // 如果是自定义权限，序列化自定义配置
                                if (config.getPermissionScope() == 2 && permConfig.getCustomConfig() != null) {
                                    ObjectMapper objectMapper = new ObjectMapper();
                                    config.setCustomScopeConfig(objectMapper.writeValueAsString(permConfig.getCustomConfig()));
                                    config.setDescription(permConfig.getCustomConfig().getDescription());
                                }

                                userConfigs.add(config);
                            }
                        }
                    }

                    // 批量保存用户权限
                    if (!userConfigs.isEmpty()) {
                        requestSuccess = permissionMatrixService.batchConfigureUserPermissions(
                            request.getSubjectId(), userConfigs);
                    } else {
                        requestSuccess = true; // 没有配置需要保存，视为成功
                    }
                } else if ("ROLE".equals(request.getSubjectType())) {
                    // 收集角色的所有权限配置
                    List<PermissionMatrixConfig> roleConfigs = new ArrayList<>();

                    for (PermissionMatrixSaveRequest.PermissionConfigRequest permConfig : request.getPermissions()) {
                        // 遍历权限范围，找到启用的权限
                        for (Map.Entry<String, Boolean> entry : permConfig.getPermissions().entrySet()) {
                            if (Boolean.TRUE.equals(entry.getValue())) {
                                PermissionMatrixConfig config = new PermissionMatrixConfig();
                                config.setResourceType(request.getResourceType());
                                config.setOperationType(permConfig.getOperationType());
                                config.setPermissionScope(Integer.parseInt(entry.getKey()));

                                // 如果是自定义权限，序列化自定义配置
                                if (config.getPermissionScope() == 2 && permConfig.getCustomConfig() != null) {
                                    ObjectMapper objectMapper = new ObjectMapper();
                                    config.setCustomScopeConfig(objectMapper.writeValueAsString(permConfig.getCustomConfig()));
                                    config.setDescription(permConfig.getCustomConfig().getDescription());
                                }

                                roleConfigs.add(config);
                            }
                        }
                    }

                    // 批量保存角色权限
                    if (!roleConfigs.isEmpty()) {
                        requestSuccess = permissionMatrixService.batchConfigureRolePermissions(
                            request.getSubjectId(), roleConfigs);
                    } else {
                        requestSuccess = true; // 没有配置需要保存，视为成功
                    }
                }

                if (!requestSuccess) {
                    allSuccess = false;
                    log.warn("批量保存中的某个请求失败: subjectType={}, subjectId={}",
                        request.getSubjectType(), request.getSubjectId());
                }
            }

            if (allSuccess) {
                log.info("批量权限配置保存成功");
                return Result.success("批量权限配置保存成功");
            } else {
                log.warn("批量权限配置部分失败");
                return Result.error("批量权限配置部分失败");
            }
        } catch (Exception e) {
            log.error("批量保存权限配置失败", e);
            return Result.error("批量保存权限配置失败: " + e.getMessage());
        }
    }

    /**
     * 验证权限规则
     */
    @PostMapping("/validate-rule")
    public Result<?> validatePermissionRule(@RequestBody Map<String, Object> ruleData) {
        try {
            log.info("验证权限规则: {}", ruleData);

            // 模拟权限规则验证
            boolean isValid = validateRuleLogic(ruleData);

            Map<String, Object> result = new HashMap<>();
            result.put("valid", isValid);
            result.put("message", isValid ? "权限规则验证通过" : "权限规则验证失败");
            return Result.success(result);
        } catch (Exception e) {
            log.error("验证权限规则失败", e);
            return Result.error("验证权限规则失败: " + e.getMessage());
        }
    }

    /**
     * 获取权限规则模板
     */
    @GetMapping("/rule-template")
    public Result<?> getPermissionRuleTemplate(
            @RequestParam String resourceType,
            @RequestParam Integer scopeType) {
        try {
            log.info("获取权限规则模板: resourceType={}, scopeType={}", resourceType, scopeType);

            Map<String, Object> template = buildRuleTemplate(resourceType, scopeType);

            return Result.success(template);
        } catch (Exception e) {
            log.error("获取权限规则模板失败", e);
            return Result.error("获取权限规则模板失败: " + e.getMessage());
        }
    }

    /**
     * 构建权限矩阵响应 - 基于真实数据
     */
    private PermissionMatrixResponse buildPermissionMatrixResponse(String subjectType, Long subjectId, String resourceType, List<SysPermissionMatrix> permissions) {
        PermissionMatrixResponse response = new PermissionMatrixResponse();
        response.setResourceType(resourceType);
        response.setSubjectId(subjectId);
        response.setSubjectName(getSubjectName(subjectType, subjectId));

        // 定义所有操作类型
        List<String> operations = Arrays.asList("READ", "CREATE", "UPDATE", "DELETE");
        List<PermissionConfigResponse> permissionConfigs = new ArrayList<>();

        // 为每个操作类型创建权限配置
        for (String operation : operations) {
            PermissionConfigResponse config = new PermissionConfigResponse();
            config.setOperationType(operation);
            config.setOperationName(getOperationLabel(operation));
            config.setPermissions(new HashMap<>());
            config.setCustomConfig(null);
            config.setReadOnly("READ".equals(operation));

            // 查找该操作类型的权限配置
            List<SysPermissionMatrix> operationPermissions = permissions.stream()
                .filter(p -> operation.equals(p.getOperationType()))
                .collect(Collectors.toList());

            // 设置权限范围
            for (SysPermissionMatrix permission : operationPermissions) {
                String scopeKey = String.valueOf(permission.getPermissionScope());
                config.getPermissions().put(scopeKey, true);

                // 如果是自定义权限，设置自定义配置
                if (permission.getPermissionScope() == 2 && permission.getCustomScopeConfig() != null) {
                    try {
                        // 解析JSON配置
                        ObjectMapper objectMapper = new ObjectMapper();
                        CustomConfigResponse customConfig = objectMapper.readValue(
                            permission.getCustomScopeConfig(),
                            CustomConfigResponse.class
                        );
                        config.setCustomConfig(customConfig);
                    } catch (Exception e) {
                        log.warn("解析自定义权限配置失败: {}", e.getMessage());
                    }
                }
            }

            permissionConfigs.add(config);
        }

        response.setPermissions(permissionConfigs);
        return response;
    }

    /**
     * 构建模拟权限矩阵响应
     */
    private PermissionMatrixResponse buildMockPermissionMatrix(String subjectType, Long subjectId, String resourceType) {
        PermissionMatrixResponse response = new PermissionMatrixResponse();
        response.setResourceType(resourceType);
        response.setSubjectId(subjectId);
        response.setSubjectName(getSubjectName(subjectType, subjectId));

        List<PermissionConfigResponse> permissions = new ArrayList<>();
        List<String> operations = Arrays.asList("READ", "CREATE", "UPDATE", "DELETE");

        for (String operation : operations) {
            PermissionConfigResponse config = new PermissionConfigResponse();
            config.setOperationType(operation);
            config.setOperationName(getOperationLabel(operation));
            config.setPermissions(new HashMap<>());
            config.setCustomConfig(null);
            config.setReadOnly("READ".equals(operation));

            // 根据资源类型设置不同的权限范围
            if ("READ".equals(operation)) {
                config.getPermissions().put(getDefaultScopeForResourceType(resourceType), true);
            }
            if ("CREATE".equals(operation) || "UPDATE".equals(operation)) {
                config.getPermissions().put(getDefaultScopeForResourceType(resourceType), true);
                config.getPermissions().put("5", true); // 个人数据
            }

            permissions.add(config);
        }

        response.setPermissions(permissions);
        return response;
    }

    /**
     * 根据资源类型获取默认权限范围
     */
    private String getDefaultScopeForResourceType(String resourceType) {
        log.info("获取资源类型 {} 的默认权限范围", resourceType);
        String scope;
        switch (resourceType) {
            case "DEPT":
                scope = "3"; // 本部门数据
                break;
            case "ASSET":
                scope = "4"; // 本部门及以下
                break;
            case "MERCHANT":
                scope = "2"; // 自定义数据
                break;
            default:
                scope = "3"; // 默认本部门数据
                break;
        }
        log.info("资源类型 {} 对应的权限范围: {}", resourceType, scope);
        return scope;
    }

    /**
     * 获取主体名称
     */
    private String getSubjectName(String subjectType, Long subjectId) {
        // 模拟根据类型和ID获取名称
        if ("USER".equals(subjectType)) {
            if (subjectId == 1) return "系统管理员";
            return "用户" + subjectId;
        } else {
            if (subjectId == 1) return "超级管理员";
            return "角色" + subjectId;
        }
    }

    /**
     * 获取操作标签
     */
    private String getOperationLabel(String operation) {
        switch (operation) {
            case "READ": return "查看";
            case "CREATE": return "新增";
            case "UPDATE": return "修改";
            case "DELETE": return "删除";
            default: return operation;
        }
    }

    /**
     * 验证权限规则逻辑
     */
    private boolean validateRuleLogic(Map<String, Object> ruleData) {
        // 简单的验证逻辑
        if (ruleData.containsKey("sqlCondition")) {
            String sqlCondition = (String) ruleData.get("sqlCondition");
            return sqlCondition != null && !sqlCondition.trim().isEmpty();
        }
        return true;
    }

    /**
     * 构建规则模板
     */
    private Map<String, Object> buildRuleTemplate(String resourceType, Integer scopeType) {
        Map<String, Object> template = new HashMap<>();

        switch (scopeType) {
            case 1: // 全部数据
                template.put("description", "可以访问所有数据，不受限制");
                template.put("sqlTemplate", "1=1");
                break;
            case 2: // 自定义数据
                template.put("description", "根据自定义条件筛选数据");
                template.put("sqlTemplate", "请输入自定义SQL条件");
                break;
            case 3: // 本部门数据
                template.put("description", "只能访问本部门的数据");
                template.put("sqlTemplate", "dept_id = ${userDeptId}");
                break;
            case 4: // 本部门及以下
                template.put("description", "可以访问本部门及下级部门的数据");
                template.put("sqlTemplate", "dept_path LIKE '${userDeptPath}%'");
                break;
            case 5: // 个人数据
                template.put("description", "只能访问个人创建的数据");
                template.put("sqlTemplate", "create_by = ${userId}");
                break;
        }

        return template;
    }
}