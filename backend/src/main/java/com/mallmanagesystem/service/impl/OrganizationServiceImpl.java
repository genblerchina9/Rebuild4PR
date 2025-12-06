package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUser;
import com.mallmanagesystem.entity.SysUserLoginOrg;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.mapper.SysUserLoginOrgMapper;
import com.mallmanagesystem.service.IUserService;
import com.mallmanagesystem.service.IOrganizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 组织架构服务实现类
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl extends ServiceImpl<SysOrganizationMapper, SysOrganization> implements IOrganizationService {

    private final SysUserLoginOrgMapper userLoginOrgMapper;
    private final IUserService userService;

    @Override
    // // @Cacheable(value = "organization", key = "#orgId")
    public SysOrganization getOrgById(Long orgId) {
        if (orgId == null) {
            return null;
        }
        return getById(orgId);
    }

    @Override
    // // @Cacheable(value = "organization:list", key = "'all'")
    public List<SysOrganization> listOrgs() {
        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOrganization::getStatus, 1)
               .orderByAsc(SysOrganization::getOrgLevel)
               .orderByAsc(SysOrganization::getSortOrder);
        return list(wrapper);
    }

    @Override
    // @Cacheable(value = "organization:tree", key = "'all'")
    public List<SysOrganization> listOrgTree() {
        List<SysOrganization> allOrgs = listOrgs();
        return buildOrgTree(allOrgs);
    }

    @Override
    // @Cacheable(value = "organization:children", key = "#parentId")
    public List<SysOrganization> listChildrenByParentId(Long parentId) {
        if (parentId == null) {
            parentId = 0L;
        }
        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOrganization::getParentId, parentId)
               .eq(SysOrganization::getStatus, 1)
               .orderByAsc(SysOrganization::getSortOrder);
        return list(wrapper);
    }

    @Override
    // @Cacheable(value = "organization:children_ids", key = "#orgId")
    public List<Long> getAllChildOrgIds(Long orgId) {
        List<Long> childIds = new ArrayList<>();
        collectChildOrgIds(orgId, childIds);
        return childIds;
    }

    /**
     * 递归收集子组织ID
     */
    private void collectChildOrgIds(Long parentOrgId, List<Long> childIds) {
        List<SysOrganization> children = listChildrenByParentId(parentOrgId);
        for (SysOrganization child : children) {
            childIds.add(child.getId());
            collectChildOrgIds(child.getId(), childIds);
        }
    }

    @Override
    public String getOrgPath(Long orgId) {
        SysOrganization org = getOrgById(orgId);
        return org != null ? org.getOrgPath() : null;
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"organization", "organization:list", "organization:tree", "organization:children"}, allEntries = true)
    public boolean createOrg(SysOrganization org) {
        try {
            // 验证组织编码唯一性
            if (!checkOrgCodeUnique(org.getOrgCode(), null)) {
                throw new RuntimeException("组织编码已存在");
            }

            // 验证组织名称唯一性
            if (!checkOrgNameUnique(org.getOrgName(), org.getParentId(), null)) {
                throw new RuntimeException("同级组织下已存在相同名称");
            }

            // 设置组织路径
            if (org.getParentId() != null && org.getParentId() > 0) {
                SysOrganization parentOrg = getOrgById(org.getParentId());
                if (parentOrg == null) {
                    throw new RuntimeException("父组织不存在");
                }
                org.setOrgPath(parentOrg.getOrgPath() + "/" + org.getId());
            } else {
                org.setParentId(0L);
                org.setOrgPath("1");
            }

            return save(org);
        } catch (Exception e) {
            log.error("创建组织失败", e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"organization", "organization:list", "organization:tree", "organization:children"}, allEntries = true)
    public boolean updateOrg(SysOrganization org) {
        try {
            // 验证组织存在
            SysOrganization existingOrg = getOrgById(org.getId());
            if (existingOrg == null) {
                throw new RuntimeException("组织不存在");
            }

            // 验证组织编码唯一性
            if (!checkOrgCodeUnique(org.getOrgCode(), org.getId())) {
                throw new RuntimeException("组织编码已存在");
            }

            // 验证组织名称唯一性（如果不修改父组织）
            Long parentId = org.getParentId() != null ? org.getParentId() : existingOrg.getParentId();
            if (!checkOrgNameUnique(org.getOrgName(), parentId, org.getId())) {
                throw new RuntimeException("同级组织下已存在相同名称");
            }

            return updateById(org);
        } catch (Exception e) {
            log.error("更新组织失败", e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"organization", "organization:list", "organization:tree", "organization:children"}, allEntries = true)
    public boolean deleteOrgById(Long orgId) {
        try {
            SysOrganization org = getOrgById(orgId);
            if (org == null) {
                return false;
            }

            // 检查是否有子组织
            if (hasChildOrgs(orgId)) {
                throw new RuntimeException("存在子组织，无法删除");
            }

            // 检查是否有用户
            if (hasOrgUsers(orgId)) {
                throw new RuntimeException("组织中存在用户，无法删除");
            }

            return removeById(orgId);
        } catch (Exception e) {
            log.error("删除组织失败", e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"organization", "organization:list", "organization:tree", "organization:children"}, allEntries = true)
    public int deleteOrgsByIds(List<Long> orgIds) {
        int count = 0;
        for (Long orgId : orgIds) {
            if (deleteOrgById(orgId)) {
                count++;
            }
        }
        return count;
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"organization", "organization:list", "organization:tree", "organization:children"}, allEntries = true)
    public boolean updateOrgStatus(Long orgId, Integer status) {
        SysOrganization org = new SysOrganization();
        org.setId(orgId);
        org.setStatus(status);
        return updateById(org);
    }

    @Override
    public boolean checkOrgCodeUnique(String orgCode, Long orgId) {
        if (!StringUtils.hasText(orgCode)) {
            return false;
        }

        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOrganization::getOrgCode, orgCode);
        if (orgId != null) {
            wrapper.ne(SysOrganization::getId, orgId);
        }

        return count(wrapper) == 0;
    }

    @Override
    public boolean checkOrgNameUnique(String orgName, Long parentId, Long orgId) {
        if (!StringUtils.hasText(orgName)) {
            return false;
        }

        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOrganization::getOrgName, orgName)
               .eq(SysOrganization::getParentId, parentId != null ? parentId : 0);
        if (orgId != null) {
            wrapper.ne(SysOrganization::getId, orgId);
        }

        return count(wrapper) == 0;
    }

    @Override
    // @Cacheable(value = "user:available_orgs", key = "#userId")
    public List<SysOrganization> getUserAvailableOrgs(Long userId) {
        if (userId == null) {
            return new ArrayList<>();
        }

        // 查询用户可登录的组织
        List<SysUserLoginOrg> userLoginOrgs = userLoginOrgMapper.selectList(
            new LambdaQueryWrapper<SysUserLoginOrg>()
                .eq(SysUserLoginOrg::getUserId, userId)
        );

        if (userLoginOrgs.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> orgIds = userLoginOrgs.stream()
            .map(SysUserLoginOrg::getOrgId)
            .collect(Collectors.toList());

        return listByIds(orgIds);
    }

    @Override
    // @Cacheable(value = "user:org:permissions", key = "#userId + '_' + #orgId")
    public List<String> getUserPermissionsInOrg(Long userId, Long orgId) {
        // TODO: 实现用户在指定组织的权限查询逻辑
        // 这里需要结合角色权限和组织权限来确定用户在特定组织的权限
        return new ArrayList<>();
    }

    @Override
    // @Cacheable(value = "organization:by_path", key = "#orgPath")
    public List<SysOrganization> getOrgsByPath(String orgPath) {
        if (!StringUtils.hasText(orgPath)) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SysOrganization::getOrgPath, orgPath)
               .eq(SysOrganization::getStatus, 1)
               .orderByAsc(SysOrganization::getOrgLevel)
               .orderByAsc(SysOrganization::getSortOrder);

        return list(wrapper);
    }

    @Override
    // @Cacheable(value = "organization:by_level", key = "#orgLevel")
    public List<SysOrganization> getOrgsByLevel(Integer orgLevel) {
        if (orgLevel == null) {
            return new ArrayList<>();
        }

        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOrganization::getOrgLevel, orgLevel)
               .eq(SysOrganization::getStatus, 1)
               .orderByAsc(SysOrganization::getSortOrder);

        return list(wrapper);
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"organization", "organization:list", "organization:tree", "organization:children"}, allEntries = true)
    public boolean moveOrg(Long orgId, Long newParentId) {
        try {
            SysOrganization org = getOrgById(orgId);
            if (org == null) {
                throw new RuntimeException("组织不存在");
            }

            // 检查是否会形成循环引用
            if (newParentId != null && isCircularReference(orgId, newParentId)) {
                throw new RuntimeException("不能将组织移动到其子组织下");
            }

            // 更新父组织
            SysOrganization updateOrg = new SysOrganization();
            updateOrg.setId(orgId);
            updateOrg.setParentId(newParentId);

            if (newParentId != null && newParentId > 0) {
                SysOrganization newParent = getOrgById(newParentId);
                if (newParent == null) {
                    throw new RuntimeException("新的父组织不存在");
                }
                updateOrg.setOrgPath(newParent.getOrgPath() + "/" + orgId);
            } else {
                updateOrg.setParentId(0L);
                updateOrg.setOrgPath("1");
            }

            return updateById(updateOrg);
        } catch (Exception e) {
            log.error("移动组织失败", e);
            throw e;
        }
    }

    /**
     * 检查是否为循环引用
     */
    private boolean isCircularReference(Long orgId, Long parentId) {
        Long currentId = parentId;
        while (currentId != null && currentId > 0) {
            if (currentId.equals(orgId)) {
                return true;
            }
            SysOrganization org = getOrgById(currentId);
            currentId = org != null ? org.getParentId() : null;
        }
        return false;
    }

    @Override
    public List<SysOrganization> buildOrgTree(List<SysOrganization> orgList) {
        if (orgList == null || orgList.isEmpty()) {
            return new ArrayList<>();
        }

        List<SysOrganization> rootOrgs = new ArrayList<>();
        Map<Long, SysOrganization> orgMap = orgList.stream()
            .collect(Collectors.toMap(SysOrganization::getId, org -> org));

        for (SysOrganization org : orgList) {
            if (org.getParentId() == null || org.getParentId() == 0) {
                rootOrgs.add(org);
            } else {
                SysOrganization parent = orgMap.get(org.getParentId());
                if (parent != null) {
                    if (parent.getChildren() == null) {
                        parent.setChildren(new ArrayList<>());
                    }
                    parent.getChildren().add(org);
                }
            }
        }

        return rootOrgs;
    }

    @Override
    // @Cacheable(value = "user:org:permission", key = "#userId + '_' + #orgId")
    public boolean hasUserOrgPermission(Long userId, Long orgId) {
        if (userId == null || orgId == null) {
            return false;
        }

        // 检查用户是否有该组织的登录权限
        LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserLoginOrg::getUserId, userId)
               .eq(SysUserLoginOrg::getOrgId, orgId);

        return userLoginOrgMapper.selectCount(wrapper) > 0;
    }

    @Override
    // @Cacheable(value = "user:default_org", key = "#userId")
    public SysOrganization getUserDefaultOrg(Long userId) {
        if (userId == null) {
            return null;
        }

        LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUserLoginOrg::getUserId, userId)
               .eq(SysUserLoginOrg::getIsDefault, 1)
               .orderByDesc(SysUserLoginOrg::getUpdateTime)
               .last("LIMIT 1");

        SysUserLoginOrg userLoginOrg = userLoginOrgMapper.selectOne(wrapper);
        if (userLoginOrg != null) {
            return getOrgById(userLoginOrg.getOrgId());
        }

        // 如果没有默认组织，返回第一个可用组织
        List<SysOrganization> availableOrgs = getUserAvailableOrgs(userId);
        return availableOrgs.isEmpty() ? null : availableOrgs.get(0);
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"user:available_orgs", "user:default_org"}, key = "#userId")
    public boolean setUserDefaultOrg(Long userId, Long orgId) {
        try {
            // 检查用户是否有该组织权限
            if (!hasUserOrgPermission(userId, orgId)) {
                throw new RuntimeException("用户没有该组织的访问权限");
            }

            // 清除所有默认标记
            SysUserLoginOrg updateWrapper = new SysUserLoginOrg();
            updateWrapper.setIsDefault(0);

            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId);
            userLoginOrgMapper.update(updateWrapper, wrapper);

            // 设置新的默认组织
            SysUserLoginOrg defaultLoginOrg = new SysUserLoginOrg();
            defaultLoginOrg.setIsDefault(1);

            wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId)
                   .eq(SysUserLoginOrg::getOrgId, orgId);

            return userLoginOrgMapper.update(defaultLoginOrg, wrapper) > 0;
        } catch (Exception e) {
            log.error("设置用户默认组织失败", e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"user:available_orgs", "user:default_org"}, key = "#userId")
    public boolean assignUserOrgPermission(Long userId, Long orgId, Boolean isDefault) {
        try {
            // 检查组织是否存在
            SysOrganization org = getOrgById(orgId);
            if (org == null) {
                throw new RuntimeException("组织不存在");
            }

            // 检查是否已存在
            if (hasUserOrgPermission(userId, orgId)) {
                // 如果需要设置为默认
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

            return userLoginOrgMapper.insert(userLoginOrg) > 0;
        } catch (Exception e) {
            log.error("分配用户组织权限失败", e);
            throw e;
        }
    }

    @Override
    @Transactional
    // @CacheEvict(value = {"user:available_orgs", "user:default_org"}, key = "#userId")
    public boolean removeUserOrgPermission(Long userId, Long orgId) {
        try {
            LambdaQueryWrapper<SysUserLoginOrg> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysUserLoginOrg::getUserId, userId)
                   .eq(SysUserLoginOrg::getOrgId, orgId);

            return userLoginOrgMapper.delete(wrapper) > 0;
        } catch (Exception e) {
            log.error("移除用户组织权限失败", e);
            throw e;
        }
    }

    @Override
    // @Cacheable(value = "organization:has_children", key = "#orgId")
    public boolean hasChildOrgs(Long orgId) {
        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysOrganization::getParentId, orgId)
               .eq(SysOrganization::getStatus, 1);

        return count(wrapper) > 0;
    }

    @Override
    // @Cacheable(value = "organization:has_users", key = "#orgId")
    public boolean hasOrgUsers(Long orgId) {
        // TODO: 实现检查组织下是否有用户的逻辑
        // 需要在用户表中查询org_id为指定orgId的用户数量
        return false;
    }

    @Override
    // @Cacheable(value = "organization:query", key = "#org.hashCode()")
    public List<SysOrganization> listOrgs(SysOrganization org) {
        LambdaQueryWrapper<SysOrganization> wrapper = new LambdaQueryWrapper<>();

        if (org != null) {
            if (StringUtils.hasText(org.getOrgName())) {
                wrapper.like(SysOrganization::getOrgName, org.getOrgName());
            }
            if (StringUtils.hasText(org.getOrgCode())) {
                wrapper.like(SysOrganization::getOrgCode, org.getOrgCode());
            }
            if (org.getOrgLevel() != null) {
                wrapper.eq(SysOrganization::getOrgLevel, org.getOrgLevel());
            }
            if (org.getParentId() != null) {
                wrapper.eq(SysOrganization::getParentId, org.getParentId());
            }
            if (org.getStatus() != null) {
                wrapper.eq(SysOrganization::getStatus, org.getStatus());
            }
            if (StringUtils.hasText(org.getLeader())) {
                wrapper.like(SysOrganization::getLeader, org.getLeader());
            }
        }

        wrapper.orderByAsc(SysOrganization::getOrgLevel)
               .orderByAsc(SysOrganization::getSortOrder);

        return list(wrapper);
    }

    @Override
    // @Cacheable(value = "organization:statistics", key = "'level_stats'")
    public List<SysOrganization> getOrgLevelStatistics() {
        // TODO: 实现组织层级统计逻辑
        // 查询各层级的组织数量
        return new ArrayList<>();
    }

    @Override
    // @Cacheable(value = "organization:list_by_ids", key = "#orgIds")
    public List<SysOrganization> listByIds(List<Long> orgIds) {
        if (orgIds == null || orgIds.isEmpty()) {
            return new ArrayList<>();
        }
        return super.listByIds(orgIds);
    }
}