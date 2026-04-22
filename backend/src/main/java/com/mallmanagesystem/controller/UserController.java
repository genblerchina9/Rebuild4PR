package com.mallmanagesystem.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.PasswordResetRequest;
import com.mallmanagesystem.dto.UserCreateRequest;
import com.mallmanagesystem.dto.UserUpdateRequest;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.ICodeRuleService;
import com.mallmanagesystem.service.IDeptService;
import com.mallmanagesystem.service.IUserService;
import com.mallmanagesystem.util.JwtUtil;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.util.PasswordValidator;
import com.mallmanagesystem.util.PermissionUtils;
import com.mallmanagesystem.annotation.RequirePermission;
import com.mallmanagesystem.annotation.Log;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户控制器
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Slf4j
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;
    private final IDeptService deptService;
    private final ICodeRuleService codeRuleService;
    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    /**
     * 分页查询用户列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<PageResult<SysUser>> list(@RequestParam Map<String, Object> params) {
        try {
            int pageNum = Integer.parseInt(params.getOrDefault("pageNum", "1").toString());
            int pageSize = Integer.parseInt(params.getOrDefault("pageSize", "10").toString());

            Page<SysUser> page = new Page<>(pageNum, pageSize);
            LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<SysUser>();

            Object usernameParam = params.get("username");
            Object realnameParam = params.get("realname");
            Object statusParam = params.get("status");
            Object userTypeParam = params.get("userType");

            if (usernameParam != null) {
                queryWrapper.like(SysUser::getUsername, usernameParam.toString());
            }
            if (realnameParam != null) {
                queryWrapper.like(SysUser::getRealname, realnameParam.toString());
            }
            if (statusParam != null) {
                queryWrapper.eq(SysUser::getStatus, Integer.parseInt(statusParam.toString()));
            }
            // 用户管理默认只显示商管用户，排除纯商户账号
            if (userTypeParam != null && !"".equals(userTypeParam.toString())) {
                queryWrapper.eq(SysUser::getUserType, userTypeParam.toString());
            } else {
                queryWrapper.and(w -> w.isNull(SysUser::getUserType)
                        .or().eq(SysUser::getUserType, "")
                        .or().eq(SysUser::getUserType, "STAFF"));
            }

            queryWrapper.orderByDesc(SysUser::getCreateTime);

            IPage<SysUser> userPage = userService.page(page, queryWrapper);

            PageResult<SysUser> pageResult = PageResult.of(userPage);

            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("获取用户列表失败", e);
            return Result.error("获取用户列表失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:query')")
    public Result<SysUser> getById(@PathVariable Long id) {
        try {
            SysUser user = userService.getById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }
            return Result.success(user);
        } catch (Exception e) {
            log.error("获取用户详情失败", e);
            return Result.error("获取用户详情失败：" + e.getMessage());
        }
    }

    /**
     * 新增用户
     */
    @PostMapping("/add")
    @PreAuthorize("hasAuthority('system:user:add')")
    @RequirePermission(permissions = {"system:user:add"})
    @Log(module = "用户管理", function = "新增用户", description = "新增用户", businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> add(@Valid @RequestBody UserCreateRequest request) {
        log.info("新增用户，用户名：{}", request.getUsername());

        try {
            // 检查用户名是否唯一
            if (!userService.checkUsernameUnique(request.getUsername(), null)) {
                return Result.error("用户名已存在");
            }

            // 校验用户编码
            if (StringUtils.hasText(request.getUserCode())) {
                boolean valid = codeRuleService.validateCode("USER", request.getUserCode(), null);
                if (!valid) {
                    return Result.error("用户编码格式不符合编码规则要求");
                }
                // 检查编码唯一性
                LambdaQueryWrapper<SysUser> codeWrapper = new LambdaQueryWrapper<>();
                codeWrapper.eq(SysUser::getUserCode, request.getUserCode());
                if (userMapper.selectCount(codeWrapper) > 0) {
                    return Result.error("用户编码已存在");
                }
            }

            // 超级管理员角色（id=1）只允许分配给admin用户
            if (request.getRoleIds() != null) {
                for (Long roleId : request.getRoleIds()) {
                    if (roleId != null && roleId == 1L && !"admin".equals(request.getUsername())) {
                        return Result.error("超级管理员角色仅限admin用户，其他用户请选择其他角色");
                    }
                }
            }

            // 创建用户对象
            SysUser user = new SysUser();
            user.setUsername(request.getUsername());
            user.setUserCode(request.getUserCode());
            user.setRealname(request.getRealname());
            user.setEmail(request.getEmail());
            user.setPhone(request.getPhone());
            user.setSex(request.getGender() != null ? String.valueOf(request.getGender()) : null);
            user.setDeptId(request.getDeptId());
            user.setStatus(request.getStatus() != null ? request.getStatus() : 1);
            user.setExpireTime(request.getExpireTime());

            // 设置组织信息：优先使用请求中的orgId，否则从部门推导
            Long orgId = request.getOrgId();
            if (orgId == null && request.getDeptId() != null) {
                SysDept dept = deptService.getDeptById(request.getDeptId());
                if (dept != null && dept.getOrgId() != null) {
                    orgId = dept.getOrgId();
                }
            }
            user.setOrgId(orgId);

            // 使用请求中的密码并加密
            user.setPassword(passwordEncoder.encode(request.getPassword()));

            boolean result = userService.createUser(user, request.getRoleIds());
            if (result) {
                log.info("新增用户成功，用户ID：{}", user.getId());
                return Result.success();
            } else {
                return Result.error("新增用户失败");
            }
        } catch (Exception e) {
            log.error("新增用户失败", e);
            return Result.error("新增用户失败：" + e.getMessage());
        }
    }

    /**
     * 修改用户
     */
    @PutMapping("/edit")
    @PreAuthorize("hasAuthority('system:user:edit')")
    @RequirePermission(permissions = {"system:user:edit"})
    @Log(module = "用户管理", function = "修改用户", description = "修改用户信息", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> edit(@Valid @RequestBody UserUpdateRequest request) {
        log.info("修改用户，用户ID：{}", request.getId());

        try {
            SysUser user = userService.getById(request.getId());
            if (user == null) {
                return Result.error("用户不存在");
            }

            // 检查用户名是否唯一（排除当前用户）
            if (!userService.checkUsernameUnique(request.getUsername(), request.getId())) {
                return Result.error("用户名已存在");
            }

            // 超级管理员角色（id=1）只允许分配给admin用户
            if (request.getRoleIds() != null) {
                for (Long roleId : request.getRoleIds()) {
                    if (roleId != null && roleId == 1L && !"admin".equals(request.getUsername())) {
                        return Result.error("超级管理员角色仅限admin用户，其他用户请选择其他角色");
                    }
                }
            }

            // 更新用户信息
            user.setUsername(request.getUsername());
            user.setUserCode(request.getUserCode());
            user.setRealname(request.getRealname());
            user.setEmail(request.getEmail());
            user.setPhone(request.getPhone());
            user.setSex(request.getGender() != null ? String.valueOf(request.getGender()) : null);
            user.setDeptId(request.getDeptId());
            user.setStatus(request.getStatus());
            user.setExpireTime(request.getExpireTime());
            user.setRemark(request.getRemark());

            // 设置组织信息：优先使用请求中的orgId，否则从部门推导
            Long orgId = request.getOrgId();
            if (orgId == null && request.getDeptId() != null) {
                SysDept dept = deptService.getDeptById(request.getDeptId());
                if (dept != null && dept.getOrgId() != null) {
                    orgId = dept.getOrgId();
                }
            }
            user.setOrgId(orgId);

            boolean result = userService.updateUser(user, request.getRoleIds());
            if (result) {
                log.info("修改用户成功，用户ID：{}", user.getId());
                return Result.success();
            } else {
                return Result.error("修改用户失败");
            }
        } catch (Exception e) {
            log.error("修改用户失败", e);
            return Result.error("修改用户失败：" + e.getMessage());
        }
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/remove/{ids}")
    @PreAuthorize("hasAuthority('system:user:remove')")
    @RequirePermission(permissions = {"system:user:remove"})
    @Log(module = "用户管理", function = "删除用户", description = "删除用户", businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> remove(@PathVariable Long[] ids) {
        log.info("删除用户，用户ID：{}", Arrays.toString(ids));

        try {
            for (Long id : ids) {
                if (id != null) {
                    SysUser u = userService.getById(id);
                    if (u != null && "admin".equals(u.getUsername())) {
                        return Result.error("不能删除系统管理员");
                    }
                }
            }

            boolean result = userService.removeByIds(Arrays.asList(ids));
            if (result) {
                log.info("删除用户成功，用户ID：{}", Arrays.toString(ids));
                return Result.success();
            } else {
                return Result.error("删除用户失败");
            }
        } catch (Exception e) {
            log.error("删除用户失败", e);
            return Result.error("删除用户失败：" + e.getMessage());
        }
    }

    /**
     * 重置密码
     */
    @PutMapping("/reset-password")
    @PreAuthorize("hasAuthority('system:user:resetPwd')")
    @RequirePermission(permissions = {"system:user:resetPwd"})
    @Log(module = "用户管理", function = "重置密码", description = "重置用户密码", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> resetPassword(@RequestBody PasswordResetRequest request) {
        log.info("重置用户密码，用户ID：{}", request.getUserId());

        try {
            if (request.getUserId() == null) {
                return Result.error("用户ID不能为空");
            }
            // 检查是否为系统管理员（按用户名判断，不依赖固定ID）
            SysUser targetUser = userService.getById(request.getUserId());
            if (targetUser != null && "admin".equals(targetUser.getUsername())) {
                return Result.error("不能重置系统管理员密码");
            }

            // 验证新密码
            PasswordValidator.ValidationResult validationResult = PasswordValidator.validatePassword(request.getNewPassword());
            if (!validationResult.isSuccess()) {
                return Result.error(validationResult.getMessage());
            }

            boolean result = userService.resetPassword(request.getUserId(), request.getNewPassword());
            if (result) {
                log.info("重置用户密码成功，用户ID：{}", request.getUserId());
                return Result.success();
            } else {
                return Result.error("重置密码失败");
            }
        } catch (Exception e) {
            log.error("重置用户密码失败", e);
            return Result.error("重置密码失败：" + e.getMessage());
        }
    }

    /**
     * 状态修改
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('system:user:edit')")
    @Log(module = "用户管理", function = "修改状态", description = "修改用户状态", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        log.info("修改用户状态，用户ID：{}，状态：{}", id, status);

        try {
            SysUser user = userService.getById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }

            if ("admin".equals(user.getUsername())) {
                return Result.error("不能修改系统管理员状态");
            }

            SysUser updateUser = new SysUser();
            updateUser.setId(id);
            updateUser.setStatus(status);

            boolean result = userService.updateById(updateUser);
            if (result) {
                log.info("修改用户状态成功，用户ID：{}，新状态：{}", id, status);
                return Result.success();
            } else {
                return Result.error("修改用户状态失败");
            }
        } catch (Exception e) {
            log.error("修改用户状态失败", e);
            return Result.error("修改用户状态失败");
        }
    }

    /**
     * 获取用户角色
     */
    @GetMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('system:user:query')")
    public Result<List<Long>> getUserRoles(@PathVariable Long id) {
        try {
            List<Long> roleIds = userService.getUserRoleIds(id);
            return Result.success(roleIds);
        } catch (Exception e) {
            log.error("获取用户角色失败", e);
            return Result.error("获取用户角色失败：" + e.getMessage());
        }
    }

    /**
     * 分配用户角色
     */
    @PostMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('system:user:edit')")
    @RequirePermission(permissions = {"system:user:edit"})
    @Log(module = "用户管理", function = "分配角色", description = "分配用户角色", businessType = Log.BusinessType.GRANT, operationType = "GRANT")
    public Result<Void> assignRoles(@PathVariable Long id, @RequestBody Long[] roleIds) {
        log.info("分配用户角色，用户ID：{}，角色ID：{}", id, Arrays.toString(roleIds));

        try {
            boolean result = userService.assignUserRoles(id, roleIds);
            if (result) {
                log.info("分配用户角色成功，用户ID：{}", id);
                return Result.success();
            } else {
                return Result.error("分配用户角色失败");
            }
        } catch (Exception e) {
            log.error("分配用户角色失败", e);
            return Result.error("分配用户角色失败：" + e.getMessage());
        }
    }

    /**
     * 根据部门ID获取用户列表
     */
    @GetMapping("/dept/{deptId}")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<List<SysUser>> getUsersByDeptId(@PathVariable Long deptId) {
        try {
            List<SysUser> users = userService.getUsersByDeptId(deptId);
            return Result.success(users);
        } catch (Exception e) {
            log.error("获取部门用户失败", e);
            return Result.error("获取部门用户失败：" + e.getMessage());
        }
    }

    /**
     * 根据角色ID获取用户列表
     */
    @GetMapping("/role/{roleId}")
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<List<SysUser>> getUsersByRoleId(@PathVariable Long roleId) {
        try {
            List<SysUser> users = userService.getUsersByRoleId(roleId);
            return Result.success(users);
        } catch (Exception e) {
            log.error("获取角色用户失败", e);
            return Result.error("获取角色用户失败：" + e.getMessage());
        }
    }

    /**
     * 修改个人资料（当前登录用户）
     */
    @PutMapping("/profile")
    @Log(module = "个人中心", function = "修改个人资料", description = "修改个人资料", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateProfile(@RequestBody SysUser partial) {
        try {
            Long userId = com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.error("无法获取当前用户信息");
            }
            boolean result = userService.updateProfile(userId, partial);
            if (result) {
                return Result.success();
            } else {
                return Result.error("修改个人资料失败");
            }
        } catch (Exception e) {
            log.error("修改个人资料失败", e);
            return Result.error("修改个人资料失败：" + e.getMessage());
        }
    }

    /**
     * 修改密码（当前登录用户）
     */
    @PutMapping("/change-password")
    @Log(module = "个人中心", function = "修改密码", description = "修改密码", businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> changePassword(@RequestBody Map<String, String> params) {
        try {
            Long userId = com.mallmanagesystem.util.SecurityUtils.getCurrentUserId();
            if (userId == null) {
                return Result.error("无法获取当前用户信息");
            }
            String oldPassword = params.get("oldPassword");
            String newPassword = params.get("newPassword");
            if (oldPassword == null || newPassword == null) {
                return Result.error("请输入旧密码和新密码");
            }
            userService.changePassword(userId, oldPassword, newPassword);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("修改密码失败", e);
            return Result.error("修改密码失败：" + e.getMessage());
        }
    }

    /**
     * 检查用户名唯一性
     */
    @GetMapping("/check-username")
    public Result<Boolean> checkUsernameUnique(@RequestParam String username,
                                                    @RequestParam(required = false) Long excludeId) {
        try {
            boolean isUnique = userService.checkUsernameUnique(username, excludeId);
            return Result.success(isUnique);
        } catch (Exception e) {
            log.error("检查用户名唯一性失败", e);
            return Result.error("检查用户名唯一性失败：" + e.getMessage());
        }
    }

    /**
     * 验证用户密码
     */
    @PostMapping("/validate-password")
    public Result<Boolean> validatePassword(@RequestParam String password) {
        try {
            PasswordValidator.ValidationResult result = PasswordValidator.validatePassword(password);
            return Result.success(result.isSuccess());
        } catch (Exception e) {
            log.error("验证密码失败", e);
            return Result.error("验证密码失败：" + e.getMessage());
        }
    }
}