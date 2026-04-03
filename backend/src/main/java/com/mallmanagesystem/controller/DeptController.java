package com.mallmanagesystem.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.annotation.RequirePermission;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.service.IDeptService;
import com.mallmanagesystem.util.PermissionUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 部门管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/dept")
@RequiredArgsConstructor
public class DeptController {

    private final IDeptService deptService;
    private final ICodeRuleService codeRuleService;

    /**
     * 获取部门列表（所有认证用户可访问，部门是基础参考数据）
     */
    @GetMapping("/list")
    public Result<List<SysDept>> list() {
        log.info("获取部门列表");
        try {
            List<SysDept> depts = deptService.listDepts();
            return Result.success(depts);
        } catch (Exception e) {
            log.error("获取部门列表失败", e);
            return Result.error("获取部门列表失败");
        }
    }

    /**
     * 获取部门树形结构（所有认证用户可访问，部门是基础参考数据）
     */
    @GetMapping("/tree")
    public Result<List<SysDept>> tree(@RequestParam(required = false) Long orgId) {
        log.info("获取部门树形结构, orgId={}", orgId);
        try {
            List<SysDept> tree;
            if (orgId != null) {
                tree = deptService.listDeptTreeByOrgId(orgId);
            } else {
                tree = deptService.listDeptTree();
            }
            return Result.success(tree);
        } catch (Exception e) {
            log.error("获取部门树形结构失败", e);
            return Result.error("获取部门树形结构失败");
        }
    }

    /**
     * 根据部门ID获取部门详情
     */
    @GetMapping("/{deptId}")
    @RequirePermission(resource = "dept", operation = "view", permissions = {"system:dept:list"}, dept = true)
    @PreAuthorize("hasAuthority('system:dept:list')")
    public Result<SysDept> getById(@PathVariable Long deptId) {
        log.info("获取部门详情，部门ID：{}", deptId);
        try {
            SysDept dept = deptService.getDeptById(deptId);
            if (dept != null) {
                return Result.success(dept);
            } else {
                return Result.error("部门不存在");
            }
        } catch (Exception e) {
            log.error("获取部门详情失败，部门ID：{}", deptId, e);
            return Result.error("获取部门详情失败");
        }
    }

    /**
     * 根据父部门ID获取子部门列表
     */
    @GetMapping("/children/{parentId}")
    @PreAuthorize("hasAuthority('system:dept:list')")
    public Result<List<SysDept>> getChildren(@PathVariable Long parentId) {
        log.info("获取子部门列表，父部门ID：{}", parentId);
        try {
            List<SysDept> children = deptService.listChildrenByParentId(parentId);
            return Result.success(children);
        } catch (Exception e) {
            log.error("获取子部门列表失败，父部门ID：{}", parentId, e);
            return Result.error("获取子部门列表失败");
        }
    }

    /**
     * 新增部门
     */
    @PostMapping("/create")
    @RequirePermission(resource = "dept", operation = "add", permissions = {"system:dept:add"}, system = true)
    @PreAuthorize("hasAuthority('system:dept:add')")
    @Log(module = "部门管理", function = "新增部门", description = "新增部门", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<String> create(@Valid @RequestBody SysDept dept) {
        log.info("新增部门，部门信息：{}", dept);

        try {
            // 验证必要字段
            if (!StringUtils.hasText(dept.getDeptName())) {
                return Result.error("部门名称不能为空");
            }
            if (dept.getSortOrder() == null || dept.getSortOrder() < 0) {
                return Result.error("显示排序必须为非负整数");
            }
            if (dept.getStatus() == null) {
                dept.setStatus(1); // 默认启用
            }

            boolean success = deptService.createDept(dept);
            if (success) {
                return Result.success("部门创建成功");
            } else {
                return Result.error("部门创建失败");
            }
        } catch (Exception e) {
            log.error("新增部门失败，部门信息：{}", dept, e);
            return Result.error("部门创建失败：" + e.getMessage());
        }
    }

    /**
     * 修改部门
     */
    @PutMapping("/update")
    @RequirePermission(resource = "dept", operation = "edit", permissions = {"system:dept:edit"}, system = true)
    @PreAuthorize("hasAuthority('system:dept:edit')")
    @Log(module = "部门管理", function = "修改部门", description = "修改部门信息", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<String> update(@Valid @RequestBody SysDept dept) {
        log.info("修改部门，部门信息：{}", dept);

        try {
            // 验证必要字段
            if (dept.getId() == null) {
                return Result.error("部门ID不能为空");
            }
            if (!StringUtils.hasText(dept.getDeptName())) {
                return Result.error("部门名称不能为空");
            }
            if (dept.getSortOrder() == null || dept.getSortOrder() < 0) {
                return Result.error("显示排序必须为非负整数");
            }

            boolean success = deptService.updateDept(dept);
            if (success) {
                return Result.success("部门更新成功");
            } else {
                return Result.error("部门更新失败");
            }
        } catch (Exception e) {
            log.error("修改部门失败，部门信息：{}", dept, e);
            return Result.error("部门更新失败：" + e.getMessage());
        }
    }

    /**
     * 删除部门
     */
    @DeleteMapping("/{deptId}")
    @RequirePermission(resource = "dept", operation = "delete", permissions = {"system:dept:remove"}, admin = true)
    @PreAuthorize("hasAuthority('system:dept:remove')")
    @Log(module = "部门管理", function = "删除部门", description = "删除部门", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<String> delete(@PathVariable Long deptId) {
        log.info("删除部门，部门ID：{}", deptId);
        try {
            boolean success = deptService.deleteDeptById(deptId);
            if (success) {
                return Result.success("部门删除成功");
            } else {
                return Result.error("部门删除失败");
            }
        } catch (Exception e) {
            log.error("删除部门失败，部门ID：{}", deptId, e);
            return Result.error("部门删除失败：" + e.getMessage());
        }
    }

    /**
     * 批量删除部门
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('system:dept:remove')")
    public Result<String> deleteBatch(@RequestBody List<Long> deptIds) {
        log.info("批量删除部门，部门ID列表：{}", deptIds);
        try {
            if (deptIds == null || deptIds.isEmpty()) {
                return Result.error("请选择要删除的部门");
            }

            int count = deptService.deleteDeptsByIds(deptIds);
            return Result.success("成功删除 " + count + " 个部门");
        } catch (Exception e) {
            log.error("批量删除部门失败，部门ID列表：{}", deptIds, e);
            return Result.error("批量删除部门失败");
        }
    }

    /**
     * 更新部门状态
     */
    @PutMapping("/{deptId}/status/{status}")
    @PreAuthorize("hasAuthority('system:dept:edit')")
    public Result<String> updateStatus(@PathVariable Long deptId, @PathVariable Integer status) {
        log.info("更新部门状态，部门ID：{}，状态：{}", deptId, status);
        try {
            boolean success = deptService.updateDeptStatus(deptId, status);
            if (success) {
                return Result.success("部门状态更新成功");
            } else {
                return Result.error("部门状态更新失败");
            }
        } catch (Exception e) {
            log.error("更新部门状态失败，部门ID：{}，状态：{}", deptId, status, e);
            return Result.error("部门状态更新失败");
        }
    }

    /**
     * 获取部门编码级次配置
     */
    @GetMapping("/code-config")
    public Result<Map<String, Object>> getDeptCodeConfig() {
        return Result.success(codeRuleService.getCodeConfig("DEPT"));
    }

    /**
     * 检查部门名称唯一性
     */
    @GetMapping("/check-name")
    public Result<Boolean> checkDeptNameUnique(@RequestParam String deptName,
                                             @RequestParam(required = false) Long parentId,
                                             @RequestParam(required = false) Long deptId) {
        log.info("检查部门名称唯一性，部门名称：{}，父部门ID：{}，排除部门ID：{}", deptName, parentId, deptId);
        try {
            boolean isUnique = deptService.checkDeptNameUnique(deptName, parentId, deptId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查部门名称唯一性失败", e);
            return Result.error("检查失败");
        }
    }

    /**
     * 检查部门编码唯一性
     */
    @GetMapping("/check-code")
    public Result<Boolean> checkDeptCodeUnique(@RequestParam String deptCode,
                                             @RequestParam(required = false) Long deptId) {
        log.info("检查部门编码唯一性，部门编码：{}，排除部门ID：{}", deptCode, deptId);
        try {
            boolean isUnique = deptService.checkDeptCodeUnique(deptCode, deptId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查部门编码唯一性失败", e);
            return Result.error("检查失败");
        }
    }

    /**
     * 根据角色ID获取部门列表
     */
    @GetMapping("/role/{roleId}")
    public Result<List<SysDept>> getDeptsByRoleId(@PathVariable Long roleId) {
        log.info("根据角色ID获取部门列表，角色ID：{}", roleId);
        try {
            List<SysDept> depts = deptService.listDeptsByRoleId(roleId);
            return Result.success(depts);
        } catch (Exception e) {
            log.error("根据角色ID获取部门列表失败，角色ID：{}", roleId, e);
            return Result.error("获取部门列表失败");
        }
    }

    /**
     * 根据用户ID获取部门信息
     */
    @GetMapping("/user/{userId}")
    public Result<SysDept> getDeptByUserId(@PathVariable Long userId) {
        log.info("根据用户ID获取部门信息，用户ID：{}", userId);
        try {
            SysDept dept = deptService.getDeptByUserId(userId);
            if (dept != null) {
                return Result.success(dept);
            } else {
                return Result.error("用户未分配部门");
            }
        } catch (Exception e) {
            log.error("根据用户ID获取部门信息失败，用户ID：{}", userId, e);
            return Result.error("获取部门信息失败");
        }
    }
}