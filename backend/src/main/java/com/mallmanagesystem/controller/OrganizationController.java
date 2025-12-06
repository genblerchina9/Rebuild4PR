package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.UserAvailableOrgsResponse;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.service.IOrganizationService;
import com.mallmanagesystem.service.IUserLoginOrgService;
import com.mallmanagesystem.service.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Collections;
import java.util.List;

/**
 * 组织架构控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@RestController
@RequestMapping("/organization")
@RequiredArgsConstructor
public class OrganizationController {

    private final IOrganizationService organizationService;
    private final IUserLoginOrgService userLoginOrgService;
    private final IUserService userService;

    /**
     * 获取组织详情
     */
    @GetMapping("/{orgId}")
    @PreAuthorize("hasAuthority('system:org:query')")
    public Result<SysOrganization> getById(@PathVariable Long orgId) {
        log.info("获取组织详情，组织ID：{}", orgId);
        try {
            SysOrganization org = organizationService.getOrgById(orgId);
            if (org == null) {
                return Result.error("组织不存在");
            }
            return Result.success(org);
        } catch (Exception e) {
            log.error("获取组织详情失败，组织ID：{}", orgId, e);
            return Result.error("获取组织详情失败");
        }
    }

    /**
     * 获取组织列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysOrganization>> list(@RequestParam(required = false) String orgName,
                                                  @RequestParam(required = false) String orgCode,
                                                  @RequestParam(required = false) Integer orgLevel,
                                                  @RequestParam(required = false) Long parentId,
                                                  @RequestParam(required = false) Integer status) {
        log.info("获取组织列表，组织名称：{}，组织编码：{}，组织层级：{}，父组织ID：{}，状态：{}",
                orgName, orgCode, orgLevel, parentId, status);

        try {
            SysOrganization queryOrg = new SysOrganization();
            queryOrg.setOrgName(orgName);
            queryOrg.setOrgCode(orgCode);
            queryOrg.setOrgLevel(orgLevel);
            queryOrg.setParentId(parentId);
            queryOrg.setStatus(status);

            List<SysOrganization> orgs = organizationService.listOrgs(queryOrg);
            return Result.success(orgs);
        } catch (Exception e) {
            log.error("获取组织列表失败", e);
            return Result.error("获取组织列表失败");
        }
    }

    /**
     * 获取组织树形结构
     */
    @GetMapping("/tree")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysOrganization>> tree() {
        log.info("获取组织树形结构");
        try {
            List<SysOrganization> orgTree = organizationService.listOrgTree();
            return Result.success(orgTree);
        } catch (Exception e) {
            log.error("获取组织树形结构失败", e);
            return Result.error("获取组织树形结构失败");
        }
    }

    /**
     * 根据父组织ID获取子组织列表
     */
    @GetMapping("/children/{parentId}")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysOrganization>> getChildren(@PathVariable Long parentId) {
        log.info("获取子组织列表，父组织ID：{}", parentId);
        try {
            List<SysOrganization> children = organizationService.listChildrenByParentId(parentId);
            return Result.success(children);
        } catch (Exception e) {
            log.error("获取子组织列表失败，父组织ID：{}", parentId, e);
            return Result.error("获取子组织列表失败");
        }
    }

    /**
     * 获取组织层级统计
     */
    @GetMapping("/statistics")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysOrganization>> getStatistics() {
        log.info("获取组织层级统计");
        try {
            List<SysOrganization> statistics = organizationService.getOrgLevelStatistics();
            return Result.success(statistics);
        } catch (Exception e) {
            log.error("获取组织层级统计失败", e);
            return Result.error("获取组织层级统计失败");
        }
    }

    /**
     * 新增组织
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('system:org:add')")
    public Result<String> create(@Valid @RequestBody SysOrganization org) {
        log.info("新增组织，组织信息：{}", org);
        try {
            // 验证必要字段
            if (!StringUtils.hasText(org.getOrgName())) {
                return Result.error("组织名称不能为空");
            }
            if (!StringUtils.hasText(org.getOrgCode())) {
                return Result.error("组织编码不能为空");
            }
            if (org.getSortOrder() == null || org.getSortOrder() < 0) {
                org.setSortOrder(0);
            }
            if (org.getStatus() == null) {
                org.setStatus(1);
            }

            boolean success = organizationService.createOrg(org);
            if (success) {
                log.info("新增组织成功，组织名称：{}", org.getOrgName());
                return Result.success("组织创建成功");
            } else {
                return Result.error("组织创建失败");
            }
        } catch (Exception e) {
            log.error("新增组织失败，组织信息：{}", org, e);
            return Result.error("组织创建失败：" + e.getMessage());
        }
    }

    /**
     * 修改组织
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('system:org:edit')")
    public Result<String> update(@Valid @RequestBody SysOrganization org) {
        log.info("修改组织，组织信息：{}", org);
        try {
            // 验证必要字段
            if (org.getId() == null) {
                return Result.error("组织ID不能为空");
            }
            if (!StringUtils.hasText(org.getOrgName())) {
                return Result.error("组织名称不能为空");
            }
            if (!StringUtils.hasText(org.getOrgCode())) {
                return Result.error("组织编码不能为空");
            }
            if (org.getSortOrder() == null || org.getSortOrder() < 0) {
                org.setSortOrder(0);
            }

            boolean success = organizationService.updateOrg(org);
            if (success) {
                log.info("修改组织成功，组织ID：{}", org.getId());
                return Result.success("组织更新成功");
            } else {
                return Result.error("组织更新失败");
            }
        } catch (Exception e) {
            log.error("修改组织失败，组织信息：{}", org, e);
            return Result.error("组织更新失败：" + e.getMessage());
        }
    }

    /**
     * 删除组织
     */
    @DeleteMapping("/{orgId}")
    @PreAuthorize("hasAuthority('system:org:remove')")
    public Result<String> delete(@PathVariable Long orgId) {
        log.info("删除组织，组织ID：{}", orgId);
        try {
            boolean success = organizationService.deleteOrgById(orgId);
            if (success) {
                log.info("删除组织成功，组织ID：{}", orgId);
                return Result.success("组织删除成功");
            } else {
                return Result.error("组织删除失败");
            }
        } catch (Exception e) {
            log.error("删除组织失败，组织ID：{}", orgId, e);
            return Result.error("组织删除失败：" + e.getMessage());
        }
    }

    /**
     * 批量删除组织
     */
    @DeleteMapping("/batch")
    @PreAuthorize("hasAuthority('system:org:remove')")
    public Result<String> deleteBatch(@RequestBody List<Long> orgIds) {
        log.info("批量删除组织，组织ID列表：{}", orgIds);
        try {
            if (orgIds == null || orgIds.isEmpty()) {
                return Result.error("请选择要删除的组织");
            }

            int count = organizationService.deleteOrgsByIds(orgIds);
            return Result.success("成功删除 " + count + " 个组织");
        } catch (Exception e) {
            log.error("批量删除组织失败，组织ID列表：{}", orgIds, e);
            return Result.error("批量删除组织失败");
        }
    }

    /**
     * 更新组织状态
     */
    @PutMapping("/{orgId}/status/{status}")
    @PreAuthorize("hasAuthority('system:org:edit')")
    public Result<String> updateStatus(@PathVariable Long orgId, @PathVariable Integer status) {
        log.info("更新组织状态，组织ID：{}，状态：{}", orgId, status);
        try {
            boolean success = organizationService.updateOrgStatus(orgId, status);
            if (success) {
                log.info("更新组织状态成功，组织ID：{}，新状态：{}", orgId, status);
                return Result.success("组织状态更新成功");
            } else {
                return Result.error("组织状态更新失败");
            }
        } catch (Exception e) {
            log.error("更新组织状态失败，组织ID：{}，状态：{}", orgId, status, e);
            return Result.error("组织状态更新失败");
        }
    }

    /**
     * 移动组织
     */
    @PutMapping("/{orgId}/move/{newParentId}")
    @PreAuthorize("hasAuthority('system:org:edit')")
    public Result<String> move(@PathVariable Long orgId, @PathVariable Long newParentId) {
        log.info("移动组织，组织ID：{}，新父组织ID：{}", orgId, newParentId);
        try {
            boolean success = organizationService.moveOrg(orgId, newParentId);
            if (success) {
                log.info("移动组织成功，组织ID：{}，新父组织ID：{}", orgId, newParentId);
                return Result.success("组织移动成功");
            } else {
                return Result.error("组织移动失败");
            }
        } catch (Exception e) {
            log.error("移动组织失败，组织ID：{}，新父组织ID：{}", orgId, newParentId, e);
            return Result.error("组织移动失败：" + e.getMessage());
        }
    }

    /**
     * 检查组织编码唯一性
     */
    @GetMapping("/check-code")
    public Result<Boolean> checkOrgCodeUnique(@RequestParam String orgCode,
                                               @RequestParam(required = false) Long orgId) {
        log.info("检查组织编码唯一性，组织编码：{}，排除组织ID：{}", orgCode, orgId);
        try {
            boolean isUnique = organizationService.checkOrgCodeUnique(orgCode, orgId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查组织编码唯一性失败", e);
            return Result.error("检查失败");
        }
    }

    /**
     * 检查组织名称唯一性
     */
    @GetMapping("/check-name")
    public Result<Boolean> checkOrgNameUnique(@RequestParam String orgName,
                                              @RequestParam(required = false) Long parentId,
                                              @RequestParam(required = false) Long orgId) {
        log.info("检查组织名称唯一性，组织名称：{}，父组织ID：{}，排除组织ID：{}", orgName, parentId, orgId);
        try {
            boolean isUnique = organizationService.checkOrgNameUnique(orgName, parentId, orgId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查组织名称唯一性失败", e);
            return Result.error("检查失败");
        }
    }

    /**
     * 根据用户ID获取可登录的组织列表
     */
    @GetMapping("/user/{userId}/available-orgs")
    public Result<?> getUserAvailableOrgs(@PathVariable Long userId) {
        log.info("获取用户可登录的组织列表，用户ID：{}", userId);
        try {
            UserAvailableOrgsResponse response = userLoginOrgService.getUserAvailableOrgs(userId);
            return Result.success(response);
        } catch (Exception e) {
            log.error("获取用户可登录组织列表失败，用户ID：{}", userId, e);
            return Result.error("获取用户可登录组织列表失败");
        }
    }

    /**
     * 为用户分配组织登录权限
     */
    @PostMapping("/user/{userId}/assign-org")
    @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<String> assignUserOrgPermission(@PathVariable Long userId,
                                                     @RequestParam Long orgId,
                                                     @RequestParam(required = false, defaultValue = "false") Boolean isDefault) {
        log.info("为用户分配组织权限，用户ID：{}，组织ID：{}，是否默认：{}", userId, orgId, isDefault);
        try {
            boolean success = userLoginOrgService.assignUserOrgPermission(userId, orgId, isDefault);
            if (success) {
                log.info("分配用户组织权限成功，用户ID：{}，组织ID：{}", userId, orgId);
                return Result.success("权限分配成功");
            } else {
                return Result.error("权限分配失败");
            }
        } catch (Exception e) {
            log.error("分配用户组织权限失败，用户ID：{}，组织ID：{}", userId, orgId, e);
            return Result.error("权限分配失败：" + e.getMessage());
        }
    }

    /**
     * 移除用户组织登录权限
     */
    @DeleteMapping("/user/{userId}/remove-org/{orgId}")
    @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<String> removeUserOrgPermission(@PathVariable Long userId,
                                                      @PathVariable Long orgId) {
        log.info("移除用户组织权限，用户ID：{}，组织ID：{}", userId, orgId);
        try {
            boolean success = userLoginOrgService.removeUserOrgPermission(userId, orgId);
            if (success) {
                log.info("移除用户组织权限成功，用户ID：{}，组织ID：{}", userId, orgId);
                return Result.success("权限移除成功");
            } else {
                return Result.error("权限移除失败");
            }
        } catch (Exception e) {
            log.error("移除用户组织权限失败，用户ID：{}，组织ID：{}", userId, orgId, e);
            return Result.error("权限移除失败：" + e.getMessage());
        }
    }

    /**
     * 设置用户默认登录组织
     */
    @PutMapping("/user/{userId}/default-org/{orgId}")
    @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<String> setUserDefaultOrg(@PathVariable Long userId,
                                                   @PathVariable Long orgId) {
        log.info("设置用户默认登录组织，用户ID：{}，组织ID：{}", userId, orgId);
        try {
            boolean success = userLoginOrgService.setUserDefaultOrg(userId, orgId);
            if (success) {
                log.info("设置用户默认登录组织成功，用户ID：{}，组织ID：{}", userId, orgId);
                return Result.success("默认组织设置成功");
            } else {
                return Result.error("默认组织设置失败");
            }
        } catch (Exception e) {
            log.error("设置用户默认登录组织失败，用户ID：{}，组织ID：{}", userId, orgId, e);
            return Result.error("默认组织设置失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户默认登录组织
     */
    @GetMapping("/user/{userId}/default-org")
    public Result<SysOrganization> getUserDefaultOrg(@PathVariable Long userId) {
        log.info("获取用户默认登录组织，用户ID：{}", userId);
        try {
            SysOrganization defaultOrg = userLoginOrgService.getUserDefaultOrg(userId);
            if (defaultOrg == null) {
                return Result.error("用户没有设置默认登录组织");
            }
            return Result.success(defaultOrg);
        } catch (Exception e) {
            log.error("获取用户默认登录组织失败，用户ID：{}", userId, e);
            return Result.error("获取默认登录组织失败");
        }
    }

    /**
     * 根据组织层级查询组织
     */
    @GetMapping("/by-level/{orgLevel}")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysOrganization>> getOrgsByLevel(@PathVariable Integer orgLevel) {
        log.info("根据组织层级查询组织，组织层级：{}", orgLevel);
        try {
            List<SysOrganization> orgs = organizationService.getOrgsByLevel(orgLevel);
            return Result.success(orgs);
        } catch (Exception e) {
            log.error("根据组织层级查询组织失败，组织层级：{}", orgLevel, e);
            return Result.error("根据组织层级查询组织失败");
        }
    }

    /**
     * 根据组织路径查询组织
     */
    @GetMapping("/by-path")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysOrganization>> getOrgsByPath(@RequestParam String orgPath) {
        log.info("根据组织路径查询组织，组织路径：{}", orgPath);
        try {
            List<SysOrganization> orgs = organizationService.getOrgsByPath(orgPath);
            return Result.success(orgs);
        } catch (Exception e) {
            log.error("根据组织路径查询组织失败，组织路径：{}", orgPath, e);
            return Result.error("根据组织路径查询组织失败");
        }
    }
}