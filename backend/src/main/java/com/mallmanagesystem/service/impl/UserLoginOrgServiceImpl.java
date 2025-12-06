package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.dto.UserAvailableOrgsResponse;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.entity.SysUserLoginOrg;
import com.mallmanagesystem.mapper.SysUserLoginOrgMapper;
import com.mallmanagesystem.service.IOrganizationService;
import com.mallmanagesystem.service.IUserLoginOrgService;
import com.mallmanagesystem.service.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 用户登录组织权限服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserLoginOrgServiceImpl extends ServiceImpl<SysUserLoginOrgMapper, SysUserLoginOrg> implements IUserLoginOrgService {

    private final IOrganizationService organizationService;
    private final IUserService userService;

    @Override
    // @Cacheable(value = "user:available_orgs", key = "#userId")
    public UserAvailableOrgsResponse getUserAvailableOrgs(Long userId) {
        try {
            // 获取用户信息
            SysUser user = userService.getById(userId);
            if (user == null) {
                log.warn("用户不存在，用户ID: {}", userId);
                return new UserAvailableOrgsResponse();
            }

            // 获取用户组织权限
            List<SysUserLoginOrg> userLoginOrgs = baseMapper.selectList(
                new LambdaQueryWrapper<SysUserLoginOrg>()
                    .eq(SysUserLoginOrg::getUserId, userId)
                    .orderByDesc(SysUserLoginOrg::getIsDefault)
                    .orderByDesc(SysUserLoginOrg::getUpdateTime)
            );

            if (userLoginOrgs.isEmpty()) {
                log.warn("用户没有分配任何组织权限，用户ID: {}", userId);
                return new UserAvailableOrgsResponse();
            }

            // 获取组织信息
            List<Long> orgIds = userLoginOrgs.stream()
                .map(SysUserLoginOrg::getOrgId)
                .collect(Collectors.toList());

            Map<Long, SysOrganization> orgMap = organizationService.listByIds(orgIds)
                .stream()
                .collect(Collectors.toMap(SysOrganization::getId, org -> org));

            // 构建响应对象
            UserAvailableOrgsResponse response = new UserAvailableOrgsResponse();
            response.setUserId(userId);
            response.setUsername(user.getUsername());
            response.setRealname(user.getRealname());

            // 设置可登录的组织列表
            List<SysOrganization> availableOrgs = orgIds.stream()
                .map(orgMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

            response.setAvailableOrgs(availableOrgs);

            // 查找默认组织
            SysUserLoginOrg defaultLoginOrg = userLoginOrgs.stream()
                .filter(SysUserLoginOrg::isDefault)
                .findFirst()
                .orElse(userLoginOrgs.get(0));

            SysOrganization defaultOrg = orgMap.get(defaultLoginOrg.getOrgId());
            response.setDefaultOrgId(defaultOrg.getId());
            response.setDefaultOrg(defaultOrg);

            // 分类组织信息
            List<SysOrganization> headquarters = new ArrayList<>();
            List<SysOrganization> stores = new ArrayList<>();
            List<SysOrganization> departments = new ArrayList<>();

            for (SysOrganization org : availableOrgs) {
                if (org.isHeadquarters()) {
                    headquarters.add(org);
                } else if (org.isStore()) {
                    stores.add(org);
                } else if (org.isDepartment()) {
                    departments.add(org);
                }
            }

            response.setHeadquarters(headquarters.isEmpty() ? null : headquarters.get(0));
            response.setStores(stores);
            response.setDepartments(departments);

            // 构建组织权限信息
            List<UserAvailableOrgsResponse.OrgPermission> orgPermissions = new ArrayList<>();
            for (SysUserLoginOrg loginOrg : userLoginOrgs) {
                SysOrganization org = orgMap.get(loginOrg.getOrgId());
                if (org != null) {
                    UserAvailableOrgsResponse.OrgPermission permission = new UserAvailableOrgsResponse.OrgPermission();
                    permission.setOrgId(org.getId());
                    permission.setOrgName(org.getOrgName());
                    permission.setOrgLevel(org.getOrgLevel());
                    permission.setIsDefault(loginOrg.isDefault());
                    permission.setPermissionScope(getPermissionScopeByOrgLevel(org.getOrgLevel()));
                    permission.setPermissionScopeDesc(getPermissionScopeDescByOrgLevel(org.getOrgLevel()));
                    orgPermissions.add(permission);
                }
            }
            response.setOrgPermissions(orgPermissions);

            return response;
        } catch (Exception e) {
            log.error("获取用户可登录组织失败，用户ID: {}", userId, e);
            return new UserAvailableOrgsResponse();
        }
    }

    /**
     * 根据组织层级获取权限范围
     */
    private Integer getPermissionScopeByOrgLevel(Integer orgLevel) {
        switch (orgLevel) {
            case 1:
                return 1; // HQ_ALL
            case 2:
                return 10; // STORE_ALL
            case 3:
                return 20; // DEPT_ALL
            default:
                return 30; // SELF
        }
    }

    /**
     * 根据组织层级获取权限范围描述
     */
    private String getPermissionScopeDescByOrgLevel(Integer orgLevel) {
        switch (orgLevel) {
            case 1:
                return "总部全部数据权限";
            case 2:
                return "门店全部数据权限";
            case 3:
                return "部门全部数据权限";
            default:
                return "个人数据权限";
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean assignUserOrgPermission(Long userId, Long orgId, Boolean isDefault) {
        try {
            // 验证用户和组织存在
            SysUser user = userService.getById(userId);
            if (user == null) {
                throw new RuntimeException("用户不存在");
            }

            SysOrganization org = organizationService.getOrgById(orgId);
            if (org == null) {
                throw new RuntimeException("组织不存在");
            }

            // 检查是否已存在权限
            if (hasUserOrgPermission(userId, orgId)) {
                // 如果需要设置为默认，更新默认标记
                if (Boolean.TRUE.equals(isDefault)) {
                    return setUserDefaultOrg(userId, orgId);
                }
                return true;
            }

            // 创建用户组织权限
            SysUserLoginOrg userLoginOrg = new SysUserLoginOrg();
            userLoginOrg.setUserId(userId);
            userLoginOrg.setOrgId(orgId);
            userLoginOrg.setDefault(Boolean.TRUE.equals(isDefault));

            return save(userLoginOrg);
        } catch (Exception e) {
            log.error("分配用户组织权限失败，用户ID: {}, 组织ID: {}", userId, orgId, e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean assignUserOrgPermissions(Long userId, List<Long> orgIds, Long defaultOrgId) {
        try {
            if (CollectionUtils.isEmpty(orgIds)) {
                return false;
            }

            // 验证用户存在
            SysUser user = userService.getById(userId);
            if (user == null) {
                throw new RuntimeException("用户不存在");
            }

            // 验证所有组织存在
            for (Long orgId : orgIds) {
                SysOrganization org = organizationService.getOrgById(orgId);
                if (org == null) {
                    throw new RuntimeException("组织不存在，组织ID: " + orgId);
                }
            }

            // 验证默认组织是否在权限列表中
            if (defaultOrgId != null && !orgIds.contains(defaultOrgId)) {
                throw new RuntimeException("默认组织不在权限列表中");
            }

            // 清除所有默认标记
            clearDefaultFlagsByUserId(userId);

            // 批量插入权限
            List<SysUserLoginOrg> userLoginOrgs = new ArrayList<>();
            for (Long orgId : orgIds) {
                SysUserLoginOrg userLoginOrg = new SysUserLoginOrg();
                userLoginOrg.setUserId(userId);
                userLoginOrg.setOrgId(orgId);
                userLoginOrg.setDefault(orgId.equals(defaultOrgId));
                userLoginOrgs.add(userLoginOrg);
            }

            return saveBatch(userLoginOrgs);
        } catch (Exception e) {
            log.error("批量分配用户组织权限失败，用户ID: {}, 组织ID列表: {}", userId, orgIds, e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean removeUserOrgPermission(Long userId, Long orgId) {
        try {
            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId)
                   .eq(SysUserLoginOrg::getOrgId, orgId);

            return remove(wrapper);
        } catch (Exception e) {
            log.error("移除用户组织权限失败，用户ID: {}, 组织ID: {}", userId, orgId, e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean removeUserOrgPermissions(Long userId, List<Long> orgIds) {
        try {
            if (CollectionUtils.isEmpty(orgIds)) {
                return false;
            }

            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId)
                   .in(SysUserLoginOrg::getOrgId, orgIds);

            return remove(wrapper);
        } catch (Exception e) {
            log.error("批量移除用户组织权限失败，用户ID: {}, 组织ID列表: {}", userId, orgIds, e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean clearAllUserOrgPermissions(Long userId) {
        try {
            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId);

            return remove(wrapper);
        } catch (Exception e) {
            log.error("清除用户所有组织权限失败，用户ID: {}", userId, e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean setUserDefaultOrg(Long userId, Long orgId) {
        try {
            // 验证用户是否有该组织权限
            if (!hasUserOrgPermission(userId, orgId)) {
                throw new RuntimeException("用户没有该组织的访问权限");
            }

            // 清除所有默认标记
            clearDefaultFlagsByUserId(userId);

            // 设置新的默认组织
            SysUserLoginOrg updateWrapper = new SysUserLoginOrg();
            updateWrapper.setIsDefault(1);

            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId)
                   .eq(SysUserLoginOrg::getOrgId, orgId);

            return update(updateWrapper, wrapper);
        } catch (Exception e) {
            log.error("设置用户默认登录组织失败，用户ID: {}, 组织ID: {}", userId, orgId, e);
            throw e;
        }
    }

    /**
     * 清除用户的所有默认标记
     */
    private void clearDefaultFlagsByUserId(Long userId) {
        SysUserLoginOrg updateWrapper = new SysUserLoginOrg();
        updateWrapper.setIsDefault(0);

        LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserLoginOrg::getUserId, userId);

        update(updateWrapper, wrapper);
    }

    @Override
    // @Cacheable(value = "user:default_org", key = "#userId")
    public SysOrganization getUserDefaultOrg(Long userId) {
        try {
            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId)
                   .eq(SysUserLoginOrg::getIsDefault, 1)
                   .orderByDesc(SysUserLoginOrg::getUpdateTime)
                   .last("LIMIT 1");

            SysUserLoginOrg userLoginOrg = getOne(wrapper);
            if (userLoginOrg != null) {
                return organizationService.getOrgById(userLoginOrg.getOrgId());
            }

            // 如果没有默认组织，返回第一个可用组织
            List<SysUserLoginOrg> userLoginOrgs = list(
                new LambdaQueryWrapper<SysUserLoginOrg>()
                    .eq(SysUserLoginOrg::getUserId, userId)
                    .orderByDesc(SysUserLoginOrg::getUpdateTime)
                    .last("LIMIT 1")
            );

            if (!userLoginOrgs.isEmpty()) {
                return organizationService.getOrgById(userLoginOrgs.get(0).getOrgId());
            }

            return null;
        } catch (Exception e) {
            log.error("获取用户默认登录组织失败，用户ID: {}", userId, e);
            return null;
        }
    }

    @Override
    // @Cacheable(value = "user:org:permission", key = "#userId + '_' + #orgId")
    public boolean hasUserOrgPermission(Long userId, Long orgId) {
        if (userId == null || orgId == null) {
            return false;
        }

        LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserLoginOrg::getUserId, userId)
               .eq(SysUserLoginOrg::getOrgId, orgId);

        return count(wrapper) > 0;
    }

    @Override
    public List<Long> getUserIdsByOrgId(Long orgId) {
        if (orgId == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserLoginOrg::getOrgId, orgId)
               .select(SysUserLoginOrg::getUserId);

        return list(wrapper).stream()
            .map(SysUserLoginOrg::getUserId)
            .distinct()
            .collect(Collectors.toList());
    }

    @Override
    // @Cacheable(value = "user:org:permission_scopes", key = "#userId + '_' + #orgId")
    public List<String> getUserOrgPermissionScopes(Long userId, Long orgId) {
        // TODO: 实现获取用户在指定组织的权限范围
        // 这里需要结合角色权限和数据权限规则来确定
        return new ArrayList<>();
    }

    @Override
    public boolean validateUserOrgPermission(Long userId, Long orgId) {
        return hasUserOrgPermission(userId, orgId);
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userLoginOrg.userId")
    public boolean updateUserOrgPermission(SysUserLoginOrg userLoginOrg) {
        try {
            return updateById(userLoginOrg);
        } catch (Exception e) {
            log.error("更新用户组织权限信息失败", e);
            return false;
        }
    }

    @Override
    // @Cacheable(value = "user:orgs:by_level", key = "#userId + '_' + #orgLevel")
    public List<SysOrganization> getUserOrgsByLevel(Long userId, Integer orgLevel) {
        List<SysUserLoginOrg> userLoginOrgs = list(
            new LambdaQueryWrapper<SysUserLoginOrg>()
                .eq(SysUserLoginOrg::getUserId, userId)
        );

        if (userLoginOrgs.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> orgIds = userLoginOrgs.stream()
            .map(SysUserLoginOrg::getOrgId)
            .collect(Collectors.toList());

        return organizationService.listByIds(orgIds).stream()
            .filter(org -> orgLevel.equals(org.getOrgLevel()))
            .collect(Collectors.toList());
    }

    @Override
    public List<SysOrganization> getUserCrossLevelOrgs(Long userId) {
        // TODO: 实现获取用户跨组织权限的逻辑
        // 用户可能有跨层级的权限，比如总部用户可以查看所有门店和部门
        return new ArrayList<>();
    }

    @Override
    public boolean checkOrgPermissionInheritance(Long userId, Long parentOrgId, Long childOrgId) {
        // TODO: 实现检查组织权限继承关系的逻辑
        // 比如总部用户是否有权访问子组织
        return false;
    }

    @Override
    @Transactional
    // @CacheEvict(value = "user:available_orgs", key = "#userId")
    public boolean syncUserOrgPermissionChange(Long userId, Long oldOrgId, Long newOrgId) {
        try {
            // 移除旧组织权限
            if (oldOrgId != null) {
                removeUserOrgPermission(userId, oldOrgId);
            }

            // 添加新组织权限
            if (newOrgId != null) {
                return assignUserOrgPermission(userId, newOrgId, true);
            }

            return true;
        } catch (Exception e) {
            log.error("同步用户组织权限变更失败，用户ID: {}, 旧组织ID: {}, 新组织ID: {}", userId, oldOrgId, newOrgId, e);
            return false;
        }
    }

    @Override
    public List<SysUserLoginOrg> getUserOrgPermissionHistory(Long userId, int limit) {
        // TODO: 实现获取用户组织权限变更历史的逻辑
        // 可能需要创建变更日志表来记录权限变更历史
        return new ArrayList<>();
    }

    @Override
    @Transactional
    public boolean batchUpdateUserOrgPermissionStatus(List<Long> userIds, Long orgId, Integer status) {
        // TODO: 实现批量更新用户组织权限状态的逻辑
        // 可能需要在sys_user_login_org表中增加status字段
        return false;
    }
}