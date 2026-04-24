package com.mallmanagesystem.service.impl;

import cn.binarywang.wx.miniapp.api.WxMaService;
import cn.binarywang.wx.miniapp.bean.WxMaJscode2SessionResult;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.dto.LoginResponse;
import com.mallmanagesystem.dto.WxBindRequest;
import com.mallmanagesystem.dto.WxLoginResponse;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.ILoginService;
import com.mallmanagesystem.service.IUserLoginOrgService;
import com.mallmanagesystem.service.IWxAuthService;
import com.mallmanagesystem.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.error.WxErrorException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信小程序认证服务实现
 *
 * @author system
 * @since 2026-03-04
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WxAuthServiceImpl implements IWxAuthService {

    private final WxMaService wxMaService;
    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final ILoginService loginService;
    private final IUserLoginOrgService userLoginOrgService;

    /**
     * 移动端访问权限标识
     */
    private static final String MOBILE_ACCESS_PERMISSION = "mobile:access";

    /**
     * 临时令牌有效期：10分钟（秒）
     */
    private static final long TEMP_TOKEN_EXPIRATION = 600L;

    @Override
    public WxLoginResponse wxLogin(String code) {
        // 1. 调用微信 code2session
        String openid;
        try {
            WxMaJscode2SessionResult session = wxMaService.getUserService()
                    .getSessionInfo(code);
            openid = session.getOpenid();
        } catch (WxErrorException e) {
            log.error("微信code2session调用失败: {}", e.getMessage(), e);
            throw new BusinessException("微信登录失败: " + e.getMessage());
        }

        if (openid == null || openid.isEmpty()) {
            throw new BusinessException("获取微信openid失败");
        }

        log.info("微信登录 code2session 成功, openid: {}***",
                openid.substring(0, Math.min(6, openid.length())));

        // 2. 查询是否已绑定系统用户
        SysUser user = sysUserMapper.selectUserByWxOpenid(openid);

        WxLoginResponse response = new WxLoginResponse();

        if (user != null) {
            // 已绑定 -> 检查状态
            if (user.getStatus() == null || user.getStatus() != 1) {
                throw new BusinessException("账号已被禁用，请联系管理员");
            }

            // 检查移动端访问权限
            checkMobileAccessPermission(user);

            // 构建登录响应
            buildLoginResponse(response, user);

            log.info("微信登录成功（已绑定）, userId: {}, username: {}",
                    user.getId(), user.getUsername());
        } else {
            // 未绑定 -> 生成临时令牌
            Map<String, Object> claims = new HashMap<>();
            claims.put("openid", openid);
            claims.put("tokenType", "wx_temp");
            String tempToken = jwtUtil.generateToken(claims, TEMP_TOKEN_EXPIRATION);

            response.setNeedBind(true);
            response.setTempToken(tempToken);

            log.info("微信登录需要绑定, openid: {}***",
                    openid.substring(0, Math.min(6, openid.length())));
        }

        return response;
    }

    @Override
    public WxLoginResponse wxBind(WxBindRequest request) {
        // 1. 解析临时令牌获取 openid
        String openid;
        try {
            Claims claims = jwtUtil.getClaimsFromToken(request.getTempToken());
            String tokenType = claims.get("tokenType", String.class);
            if (!"wx_temp".equals(tokenType)) {
                throw new BusinessException("无效的临时令牌");
            }
            openid = claims.get("openid", String.class);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析临时令牌失败: {}", e.getMessage());
            throw new BusinessException("临时令牌无效或已过期");
        }

        if (openid == null || openid.isEmpty()) {
            throw new BusinessException("临时令牌中未包含openid");
        }

        // 2. 检查 openid 是否已被其他账号绑定
        SysUser existingBound = sysUserMapper.selectUserByWxOpenid(openid);
        if (existingBound != null) {
            throw new BusinessException("该微信已绑定其他账号");
        }

        // 3. 验证系统账号密码
        SysUser user = sysUserMapper.selectUserByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }

        // 4. 检查移动端访问权限
        checkMobileAccessPermission(user);

        // 5. 检查该账号是否已绑定其他微信
        if (user.getWxOpenid() != null && !user.getWxOpenid().isEmpty()) {
            throw new BusinessException("该账号已绑定其他微信，请先解绑");
        }

        // 6. 绑定 openid、昵称和头像
        user.setWxOpenid(openid);
        user.setWxNickname(request.getWxNickname());
        user.setWxAvatar(request.getWxAvatar());
        sysUserMapper.updateById(user);

        log.info("微信绑定成功, userId: {}, username: {}, wxNickname: {}",
                user.getId(), user.getUsername(), request.getWxNickname());

        // 7. 构建登录响应
        WxLoginResponse response = new WxLoginResponse();
        buildLoginResponse(response, user);

        return response;
    }

    @Override
    public void wxUnbind(Long userId) {
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (user.getWxOpenid() == null || user.getWxOpenid().isEmpty()) {
            throw new BusinessException("当前账号未绑定微信");
        }

        // 使用 UpdateWrapper 显式将微信相关字段设为 NULL（updateById 不会更新 null 值）
        com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<SysUser> uw =
                new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
        uw.eq("id", userId)
          .set("wx_openid", null)
          .set("wx_nickname", null)
          .set("wx_avatar", null);
        sysUserMapper.update(null, uw);

        log.info("微信解绑成功, userId: {}", userId);
    }

    /**
     * 解析用户所有角色中最宽松的dataScope
     */
    private String resolveDataScope(Long userId) {
        String minScope = "5";
        try {
            List<SysRole> roles = sysRoleMapper.selectRolesByUserId(userId);
            if (roles != null) {
                for (SysRole role : roles) {
                    if (role.getDataScope() != null && role.getDataScope().compareTo(minScope) < 0) {
                        minScope = role.getDataScope();
                    }
                }
            }
        } catch (Exception e) {
            log.error("解析用户{}的dataScope失败", userId, e);
        }
        return minScope;
    }

    /**
     * 检查用户是否有移动端访问权限
     * admin 角色、MERCHANT 类型用户自动拥有移动端权限
     * 其他角色需要分配 mobile:access 权限
     */
    private void checkMobileAccessPermission(SysUser user) {
        // MERCHANT 类型用户默认拥有移动端权限
        if ("MERCHANT".equals(user.getUserType())) {
            return;
        }
        List<String> roles = sysUserMapper.selectRolesByUserId(user.getId());
        // admin 角色拥有所有权限
        if (roles != null && roles.contains("admin")) {
            return;
        }

        List<String> permissions = sysUserMapper.selectPermissionsByUserId(user.getId());
        if (permissions == null || !permissions.contains(MOBILE_ACCESS_PERMISSION)) {
            throw new BusinessException("您没有移动端访问权限，请联系管理员开通");
        }
    }

    /**
     * 构建登录成功响应（复用代码）
     */
    private void buildLoginResponse(WxLoginResponse response, SysUser user) {
        LoginResponse userInfo = loginService.getUserInfo(user.getUsername());

        // 获取用户默认登录组织，生成包含组织信息的JWT
        SysOrganization loginOrg = userLoginOrgService.getUserDefaultOrg(user.getId());
        String accessToken;
        if (loginOrg != null) {
            // 解析dataScope
            String dataScope = resolveDataScope(user.getId());
            accessToken = jwtUtil.generateTokenWithOrgAndScope(user, loginOrg, dataScope);
        } else {
            log.warn("微信登录用户{}无默认组织，使用基础Token", user.getUsername());
            accessToken = jwtUtil.generateAccessToken(user.getUsername(), user.getId());
        }
        String refreshToken = jwtUtil.generateRefreshToken(user.getUsername(), user.getId());

        response.setNeedBind(false);
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setAccessTokenExpireTime(jwtUtil.getAccessTokenExpirationTimestamp());
        response.setRefreshTokenExpireTime(jwtUtil.getRefreshTokenExpirationTimestamp());
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setRealname(user.getRealname());
        response.setAvatar(user.getAvatar());
        response.setRoles(userInfo.getRoles());
        response.setPermissions(userInfo.getPermissions());

        // 身份信息（关键：小程序需要这些字段来显示身份切换）
        response.setUserType(userInfo.getUserType());
        response.setMerchantId(userInfo.getMerchantId());
        response.setMerchantName(userInfo.getMerchantName());
        response.setAvailableIdentities(userInfo.getAvailableIdentities());
        response.setMerchantList(userInfo.getMerchantList());
        response.setDeptName(userInfo.getDeptName());
        response.setOrgName(userInfo.getOrgName());

        log.info("微信登录构建响应 - userId: {}, userType: {}, merchantId: {}, availableIdentities: {}",
                user.getId(), userInfo.getUserType(), userInfo.getMerchantId(), userInfo.getAvailableIdentities());
    }
}
