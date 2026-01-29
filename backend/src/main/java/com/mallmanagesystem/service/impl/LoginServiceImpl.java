package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.dto.LoginRequest;
import com.mallmanagesystem.dto.LoginResponse;
import com.mallmanagesystem.dto.UserAvailableOrgsResponse;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.ILoginService;
import com.mallmanagesystem.service.IOrganizationService;
import com.mallmanagesystem.service.IUserLoginOrgService;
import com.mallmanagesystem.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 登录服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginServiceImpl implements ILoginService {

    private final SysUserMapper sysUserMapper;
    private final JwtUtil jwtUtil;
    private final IOrganizationService organizationService;
    private final IUserLoginOrgService userLoginOrgService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public LoginResponse login(LoginRequest loginRequest) {
        try {
            // 1. 参数校验
            validateLoginRequest(loginRequest);

            // 2. 查询用户信息
            SysUser user = sysUserMapper.selectUserByUsername(loginRequest.getUsername());
            if (user == null) {
                throw new BusinessException("用户名或密码错误");
            }

            // 3. 校验用户状态
            if (user.getStatus() != 1) {
                throw new BusinessException("用户已被禁用");
            }

            // 4. 校验密码
            log.info("校验密码: 用户名={}", loginRequest.getUsername());
            boolean passwordMatches;
            try {
                passwordMatches = passwordEncoder.matches(loginRequest.getPassword(), user.getPassword());
                log.info("密码匹配结果: {}", passwordMatches);
            } catch (Exception e) {
                log.error("密码验证异常: {}", e.getMessage(), e);
                throw new BusinessException("用户名或密码错误");
            }
            if (!passwordMatches) {
                throw new BusinessException("用户名或密码错误");
            }

            // 5. 验证用户是否有该组织的登录权限
            Long orgId = loginRequest.getOrgId();
            if (!userLoginOrgService.hasUserOrgPermission(user.getId(), orgId)) {
                throw new BusinessException("您没有权限登录该组织");
            }

            // 6. 获取登录组织信息
            SysOrganization loginOrg = organizationService.getOrgById(orgId);
            if (loginOrg == null) {
                throw new BusinessException("登录组织不存在");
            }

            // 7. 验证组织登录权限（只允许总部和门店/项目级别登录）
            if (loginOrg.getOrgLevel() != null && loginOrg.getOrgLevel() > 2) {
                throw new BusinessException("只允许在总部或门店/项目级别登录，不能登录到部门或团队");
            }

            // 8. 查询用户角色和权限
            List<String> roles = sysUserMapper.selectRolesByUserId(user.getId());
            List<String> permissions = sysUserMapper.selectPermissionsByUserId(user.getId());

            // 9. 查询用户在当前组织的权限
            List<String> currentOrgPermissions = userLoginOrgService.getUserOrgPermissionScopes(user.getId(), orgId);

            // 10. 查询用户可登录的组织列表
            UserAvailableOrgsResponse userAvailableOrgsResponse = userLoginOrgService.getUserAvailableOrgs(user.getId());
            List<SysOrganization> availableOrgs = userAvailableOrgsResponse.getAvailableOrgs();
            SysOrganization defaultOrg = userAvailableOrgsResponse.getDefaultOrg();

            // 11. 生成JWT Token (包含组织信息)
            String token = jwtUtil.generateTokenWithOrg(user, loginOrg, roles, permissions, currentOrgPermissions);

            // 12. 更新用户最后登录信息
            String loginIp = getClientIpAddress();
            sysUserMapper.updateUserLoginInfo(user.getId(), loginIp);

            // 13. 构建响应结果
            LoginResponse response = new LoginResponse();
            response.setUserId(user.getId());
            response.setUsername(user.getUsername());
            response.setRealname(user.getRealname());
            response.setEmail(user.getEmail());
            response.setAvatar(user.getAvatar());

            // 保留部门信息兼容性
            response.setDeptId(user.getDeptId());
            if (user.getDept() != null) {
                response.setDeptName(user.getDept().getDeptName());
            }

            // 设置Token
            response.setToken(token);

            // 设置组织相关信息
            response.setCurrentOrg(loginOrg);
            response.setAvailableOrgs(availableOrgs);
            response.setRoles(String.join(",", roles));
            response.setPermissions(String.join(",", permissions));
            response.setCurrentOrgPermissions(String.join(",", currentOrgPermissions));

            // 设置组织信息到响应中
            response.setOrgId(loginOrg.getId());
            response.setOrgCode(loginOrg.getOrgCode());
            response.setOrgName(loginOrg.getOrgName());
            response.setOrgLevel(loginOrg.getOrgLevel().toString());
            response.setOrgPath(loginOrg.getOrgPath());

            response.setExpiresIn(jwtUtil.getTokenExpiration());
            response.setTokenType("Bearer");

            log.info("用户多组织登录成功: username={}, userId={}, orgId={}, orgName={}",
                user.getUsername(), user.getId(), orgId, loginOrg.getOrgName());
            return response;

        } catch (BusinessException e) {
            log.error("用户登录失败: username={}, orgId={}, error={}",
                loginRequest.getUsername(), loginRequest.getOrgId(), e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("用户登录异常: username={}, orgId={}",
                loginRequest.getUsername(), loginRequest.getOrgId(), e);
            throw new BusinessException("登录异常，请稍后重试");
        }
    }

    @Override
    public void logout() {
        // TODO: 实现Token黑名单机制，将Token加入黑名单
        log.info("用户登出成功");
    }

    @Override
    public String refreshToken(String token) {
        try {
            // 1. 验证Token有效性
            String username = jwtUtil.getUsernameFromToken(token);
            if (username == null) {
                throw new BusinessException("Token无效");
            }

            // 2. 查询用户信息
            SysUser user = sysUserMapper.selectUserByUsername(username);
            if (user == null || user.getStatus() != 1) {
                throw new BusinessException("用户不存在或已被禁用");
            }

            // 3. 刷新Token
            String newToken = jwtUtil.refreshToken(token);
            log.info("Token刷新成功: username={}", username);
            return newToken;

        } catch (Exception e) {
            log.error("Token刷新失败", e);
            throw new BusinessException("Token刷新失败");
        }
    }

    /**
     * 校验登录请求参数
     */
    private void validateLoginRequest(LoginRequest loginRequest) {
        if (!StringUtils.hasText(loginRequest.getUsername())) {
            throw new BusinessException("用户名不能为空");
        }
        if (!StringUtils.hasText(loginRequest.getPassword())) {
            throw new BusinessException("密码不能为空");
        }
    }

    /**
     * 获取客户端IP地址
     */
    private String getClientIpAddress() {
        // TODO: 实现获取真实客户端IP的逻辑
        return "127.0.0.1";
    }

    /**
     * 重置admin用户密码为安全密码
     */
    public void resetAdminPassword() {
        try {
            // 生成新的密码哈希
            String newPassword = "Mall@2024";
            String newHash = passwordEncoder.encode(newPassword);

            log.info("重置admin密码: 新密码={}, 新哈希={}", newPassword, newHash);

            // 更新数据库中的密码哈希
            int updated = sysUserMapper.resetPassword("admin", newHash);
            if (updated > 0) {
                log.info("密码重置成功，影响行数: {}", updated);
            } else {
                log.error("密码重置失败，未找到用户");
            }
        } catch (Exception e) {
            log.error("密码重置异常", e);
        }
    }

    @Override
    public LoginResponse getUserInfo(String username) {
        try {
            // 查询用户基本信息
            SysUser user = sysUserMapper.selectUserByUsername(username);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }

            // 查询用户角色
            List<String> roles = sysUserMapper.selectRolesByUserId(user.getId());

            // 查询用户权限
            List<String> permissions = sysUserMapper.selectPermissionsByUserId(user.getId());

            // 构建响应对象
            LoginResponse response = new LoginResponse();
            response.setUserId(user.getId());
            response.setUsername(user.getUsername());
            response.setRealname(user.getRealname());
            response.setEmail(user.getEmail());
            response.setAvatar(user.getAvatar());
            response.setDeptId(user.getDeptId());
            response.setRoles(String.join(",", roles));
            response.setPermissions(String.join(",", permissions));

            // 设置组织信息
            response.setOrgId(user.getOrgId());
            response.setOrgName(user.getOrganization() != null ? user.getOrganization().getOrgName() : "");
            response.setOrgCode(user.getOrganization() != null ? user.getOrganization().getOrgCode() : "");
            response.setOrgLevel(user.getOrgLevel() != null ? user.getOrgLevel().toString() : "");
            response.setOrgPath(user.getOrgPath());

            log.info("获取用户信息成功 - 用户名: {}, 角色: {}, 权限数量: {}",
                    username, roles, permissions.size());

            return response;
        } catch (Exception e) {
            log.error("获取用户信息异常 - 用户名: {}", username, e);
            throw BusinessException.systemError("获取用户信息失败");
        }
    }
}