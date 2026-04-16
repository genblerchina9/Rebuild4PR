package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.exception.BusinessException;
import com.mallmanagesystem.dto.LoginRequest;
import com.mallmanagesystem.dto.LoginResponse;
import com.mallmanagesystem.dto.MerchantLoginInfo;
import com.mallmanagesystem.dto.UserAvailableOrgsResponse;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantInfo;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.MerchantInfoMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.mapper.SysUserMapper;
import com.mallmanagesystem.service.ILoginService;
import com.mallmanagesystem.service.IMerchantContractService;
import com.mallmanagesystem.service.IOrganizationService;
import com.mallmanagesystem.service.IRefreshTokenService;
import com.mallmanagesystem.service.IRedisService;
import com.mallmanagesystem.service.IUserLoginOrgService;
import com.mallmanagesystem.util.JwtUtil;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.LocalDateTime;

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
    private final MerchantInfoMapper merchantInfoMapper;
    private final JwtUtil jwtUtil;
    private final IOrganizationService organizationService;
    private final IUserLoginOrgService userLoginOrgService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Autowired
    private IRefreshTokenService refreshTokenService;

    @Autowired
    private IRedisService redisService;

    @Autowired
    private IMerchantContractService merchantContractService;

    @Autowired
    private AssetShopMapper assetShopMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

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

            // 3.1 校验账号有效期
            if (user.getExpireTime() != null && LocalDateTime.now().isAfter(user.getExpireTime())) {
                // 自动禁用过期账号
                SysUser update = new SysUser();
                update.setId(user.getId());
                update.setStatus(0);
                sysUserMapper.updateById(update);
                throw new BusinessException("账号已过期，请联系管理员");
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

            // admin角色拥有所有权限
            if (roles.contains("admin")) {
                if (!permissions.contains("*:*:*")) {
                    permissions.add("*:*:*");
                }
            }

            // 9. 查询用户在当前组织的权限
            List<String> currentOrgPermissions = userLoginOrgService.getUserOrgPermissionScopes(user.getId(), orgId);

            // 10. 查询用户可登录的组织列表
            UserAvailableOrgsResponse userAvailableOrgsResponse = userLoginOrgService.getUserAvailableOrgs(user.getId());
            List<SysOrganization> availableOrgs = userAvailableOrgsResponse.getAvailableOrgs();
            SysOrganization defaultOrg = userAvailableOrgsResponse.getDefaultOrg();

            // 11. 解析用户角色的数据范围
            String dataScope = "5";
            try {
                List<com.mallmanagesystem.entity.SysRole> roleObjects = sysRoleMapper.selectRolesByUserId(user.getId());
                if (roleObjects != null) {
                    for (com.mallmanagesystem.entity.SysRole role : roleObjects) {
                        if (role.getDataScope() != null && role.getDataScope().compareTo(dataScope) < 0) {
                            dataScope = role.getDataScope();
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("解析用户数据范围失败，使用默认值SELF: {}", e.getMessage());
            }

            // 12. 生成双Token（包含dataScope）
            String accessToken = jwtUtil.generateTokenWithOrgAndScope(user, loginOrg, dataScope);
            String deviceInfo = getDeviceInfo();
            String loginIp = getClientIpAddress();
            String refreshToken = refreshTokenService.generateRefreshToken(
                user.getId(), user.getUsername(), deviceInfo, loginIp
            );

            // 13. 更新用户最后登录信息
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

            // 设置Token（双Token）
            response.setAccessToken(accessToken);
            response.setRefreshToken(refreshToken);
            response.setToken(accessToken); // 兼容旧版本

            // 设置Token过期时间
            response.setAccessTokenExpireTime(jwtUtil.getAccessTokenExpirationTimestamp());
            response.setRefreshTokenExpireTime(jwtUtil.getRefreshTokenExpirationTimestamp());
            response.setExpiresIn(jwtUtil.getAccessTokenExpiration()); // 兼容旧版本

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

            response.setTokenType("Bearer");

            log.info("用户多组织登录成功（双Token）: username={}, userId={}, orgId={}, orgName={}",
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
        try {
            // 1. 获取当前请求的Token
            HttpServletRequest request = getCurrentRequest();
            if (request != null) {
                String authHeader = request.getHeader(jwtUtil.getHeader());
                String accessToken = jwtUtil.getTokenFromHeader(authHeader);

                if (accessToken != null) {
                    Long userId = null;

                    // 2. 尝试获取用户ID（Token可能已过期）
                    try {
                        userId = jwtUtil.getUserIdFromToken(accessToken);
                    } catch (Exception e) {
                        log.debug("登出时获取用户ID失败（Token可能已过期）: {}", e.getMessage());
                    }

                    // 3. 尝试将AccessToken加入黑名单（即使Token过期也尝试）
                    try {
                        Long remainingExpiration = jwtUtil.getRemainingExpiration(accessToken);
                        if (remainingExpiration != null && remainingExpiration > 0) {
                            redisService.addToBlacklist(accessToken, Duration.ofSeconds(remainingExpiration));
                        }
                    } catch (Exception e) {
                        log.debug("登出时加入黑名单失败: {}", e.getMessage());
                    }

                    // 4. 撤销用户的RefreshToken（如果能获取到userId）
                    if (userId != null) {
                        try {
                            refreshTokenService.revokeUserAllRefreshTokens(userId);
                        } catch (Exception e) {
                            log.debug("登出时撤销RefreshToken失败: {}", e.getMessage());
                        }
                    }

                    log.info("用户登出成功, userId: {}", userId != null ? userId : "unknown");
                } else {
                    log.warn("登出时未找到Token");
                }
            }
        } catch (Exception e) {
            log.error("用户登出异常", e);
        }
    }

    @Override
    public String refreshToken(String refreshToken) {
        try {
            // 1. 验证RefreshToken有效性
            if (!refreshTokenService.validateRefreshToken(refreshToken)) {
                throw new BusinessException("RefreshToken无效或已过期");
            }

            // 2. 从RefreshToken中获取用户信息
            String username = jwtUtil.getUsernameFromToken(refreshToken);
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);

            if (username == null || userId == null) {
                throw new BusinessException("RefreshToken解析失败");
            }

            // 3. 查询用户信息
            SysUser user = sysUserMapper.selectUserByUsername(username);
            if (user == null || user.getStatus() != 1) {
                throw new BusinessException("用户不存在或已被禁用");
            }

            // 4. 生成新的AccessToken
            String newAccessToken = jwtUtil.generateAccessToken(username, userId);

            log.info("Token刷新成功: username={}, userId={}", username, userId);
            return newAccessToken;

        } catch (BusinessException e) {
            log.warn("Token刷新失败: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Token刷新异常", e);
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
        try {
            HttpServletRequest request = getCurrentRequest();
            if (request == null) {
                return "127.0.0.1";
            }

            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("Proxy-Client-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getHeader("WL-Proxy-Client-IP");
            }
            if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            }
            // 多个代理的情况，第一个IP为客户端真实IP
            if (ip != null && ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            return ip != null ? ip : "127.0.0.1";
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    /**
     * 获取设备信息
     */
    private String getDeviceInfo() {
        try {
            HttpServletRequest request = getCurrentRequest();
            if (request == null) {
                return "Unknown";
            }
            String userAgent = request.getHeader("User-Agent");
            return userAgent != null ? userAgent : "Unknown";
        } catch (Exception e) {
            return "Unknown";
        }
    }

    /**
     * 获取当前HTTP请求
     */
    private HttpServletRequest getCurrentRequest() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attributes != null ? attributes.getRequest() : null;
        } catch (Exception e) {
            return null;
        }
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
            // 查询用户基本信息（使用 MyBatis-Plus selectOne 确保所有字段都能映射）
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser> userQw =
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            userQw.eq(SysUser::getUsername, username).eq(SysUser::getDeleted, 0).last("LIMIT 1");
            SysUser user = sysUserMapper.selectOne(userQw);
            if (user == null) {
                throw BusinessException.notFound("用户不存在");
            }

            // 查询用户角色
            List<String> roles = sysUserMapper.selectRolesByUserId(user.getId());

            // 查询用户权限
            List<String> permissions = sysUserMapper.selectPermissionsByUserId(user.getId());

            // admin角色拥有所有权限
            if (roles.contains("admin")) {
                if (!permissions.contains("*:*:*")) {
                    permissions.add("*:*:*");
                }
            }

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

            // 设置组织信息：优先使用JWT上下文（登录时选择的组织），降级使用数据库记录
            Long jwtOrgId = SecurityUtils.getCurrentOrgId();
            if (jwtOrgId != null) {
                response.setOrgId(jwtOrgId);
                response.setOrgName(SecurityUtils.getCurrentOrgName() != null ? SecurityUtils.getCurrentOrgName() : "");
                response.setOrgCode(SecurityUtils.getCurrentOrgCode() != null ? SecurityUtils.getCurrentOrgCode() : "");
                Integer jwtOrgLevel = SecurityUtils.getCurrentOrgLevel();
                response.setOrgLevel(jwtOrgLevel != null ? jwtOrgLevel.toString() : "");
                response.setOrgPath(SecurityUtils.getCurrentOrgPath() != null ? SecurityUtils.getCurrentOrgPath() : "");
            } else {
                response.setOrgId(user.getOrgId());
                response.setOrgName(user.getOrganization() != null ? user.getOrganization().getOrgName() : "");
                response.setOrgCode(user.getOrganization() != null ? user.getOrganization().getOrgCode() : "");
                response.setOrgLevel(user.getOrgLevel() != null ? user.getOrgLevel().toString() : "");
                response.setOrgPath(user.getOrgPath());
            }

            // 设置用户类型和商户信息
            String userType = user.getUserType() != null ? user.getUserType() : "STAFF";
            response.setUserType(userType);
            if (user.getMerchantId() != null) {
                response.setMerchantId(user.getMerchantId());
                try {
                    MerchantInfo mi = merchantInfoMapper.selectById(user.getMerchantId());
                    if (mi != null) {
                        response.setMerchantName(mi.getMerchantName());
                    }
                } catch (Exception ex) {
                    log.warn("查询商户名称失败, merchantId={}", user.getMerchantId());
                }
            }

            // 计算可用身份列表
            java.util.List<String> identities = new java.util.ArrayList<String>();
            if ("STAFF".equals(userType) && user.getMerchantId() != null) {
                // 商管员工 + 绑定了商户 → 双身份
                identities.add("STAFF");
                identities.add("MERCHANT");
            } else if ("MERCHANT".equals(userType)) {
                identities.add("MERCHANT");
            } else {
                identities.add("STAFF");
            }
            response.setAvailableIdentities(identities);

            // 构建商户列表（仅商户身份需要返回）
            if (user.getMerchantId() != null) {
                List<MerchantLoginInfo> merchantList = buildMerchantList(user.getMerchantId());
                response.setMerchantList(merchantList);
            }

            log.info("获取用户信息成功 - 用户名: {}, 角色: {}, 权限数量: {}, userType: {}",
                    username, roles, permissions.size(), response.getUserType());

            return response;
        } catch (Exception e) {
            log.error("获取用户信息异常 - 用户名: {}", username, e);
            throw new BusinessException("获取用户信息失败");
        }
    }

    /**
     * 构建商户列表（含合同信息）
     */
    private List<MerchantLoginInfo> buildMerchantList(Long merchantId) {
        List<MerchantLoginInfo> merchantList = new ArrayList<>();
        try {
            MerchantInfo merchant = merchantInfoMapper.selectById(merchantId);
            if (merchant == null) {
                return merchantList;
            }

            MerchantLoginInfo info = new MerchantLoginInfo();
            info.setMerchantId(merchant.getId());
            info.setMerchantName(merchant.getMerchantName());

            // 查询该商户的所有合同
            List<MerchantContract> contracts = merchantContractService.getActiveContractsByMerchantId(merchantId);
            List<MerchantLoginInfo.ContractInfo> contractInfos = new ArrayList<>();
            for (MerchantContract contract : contracts) {
                MerchantLoginInfo.ContractInfo ci = new MerchantLoginInfo.ContractInfo();
                ci.setContractId(contract.getId());
                ci.setContractNo(contract.getContractNo());
                ci.setAssetId(contract.getAssetId());
                // 铺位信息：优先使用 assetId 查询 AssetShop 获取商铺名称
                String shopName = null;
                if (contract.getAssetId() != null) {
                    AssetShop shop = assetShopMapper.selectById(contract.getAssetId());
                    if (shop != null) {
                        shopName = shop.getShopName();
                    }
                }
                // 备用：使用 contract 中的 assetName
                if (shopName == null || shopName.isEmpty()) {
                    shopName = contract.getAssetName();
                }
                ci.setShops(shopName);
                ci.setArea(contract.getLeaseArea() != null ? contract.getLeaseArea().toString() : null);
                ci.setStatus(contract.getContractStatus());
                contractInfos.add(ci);
            }
            info.setContracts(contractInfos);
            merchantList.add(info);
        } catch (Exception e) {
            log.warn("构建商户列表失败, merchantId={}", merchantId, e);
        }
        return merchantList;
    }
}