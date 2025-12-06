package com.mallmanagesystem.service;

import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.SysUser;

import java.util.List;

/**
 * 组织架构服务接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
public interface IOrganizationService {

    /**
     * 获取组织详情
     */
    SysOrganization getOrgById(Long orgId);

    /**
     * 获取组织列表
     */
    List<SysOrganization> listOrgs();

    /**
     * 获取组织树形结构
     */
    List<SysOrganization> listOrgTree();

    /**
     * 根据父组织ID获取子组织列表
     */
    List<SysOrganization> listChildrenByParentId(Long parentId);

    /**
     * 获取指定组织及其所有子组织ID列表
     */
    List<Long> getAllChildOrgIds(Long orgId);

    /**
     * 获取组织路径
     */
    String getOrgPath(Long orgId);

    /**
     * 创建组织
     */
    boolean createOrg(SysOrganization org);

    /**
     * 更新组织
     */
    boolean updateOrg(SysOrganization org);

    /**
     * 删除组织
     */
    boolean deleteOrgById(Long orgId);

    /**
     * 批量删除组织
     */
    int deleteOrgsByIds(List<Long> orgIds);

    /**
     * 更新组织状态
     */
    boolean updateOrgStatus(Long orgId, Integer status);

    /**
     * 检查组织编码唯一性
     */
    boolean checkOrgCodeUnique(String orgCode, Long orgId);

    /**
     * 检查组织名称唯一性（在同一父组织下）
     */
    boolean checkOrgNameUnique(String orgName, Long parentId, Long orgId);

    /**
     * 根据用户ID获取用户可登录的组织列表
     */
    List<SysOrganization> getUserAvailableOrgs(Long userId);

    /**
     * 获取用户在指定组织的权限
     */
    List<String> getUserPermissionsInOrg(Long userId, Long orgId);

    /**
     * 根据组织路径查询组织
     */
    List<SysOrganization> getOrgsByPath(String orgPath);

    /**
     * 根据组织层级查询组织
     */
    List<SysOrganization> getOrgsByLevel(Integer orgLevel);

    /**
     * 移动组织到新的父组织下
     */
    boolean moveOrg(Long orgId, Long newParentId);

    /**
     * 构建组织树形结构
     */
    List<SysOrganization> buildOrgTree(List<SysOrganization> orgList);

    /**
     * 检查用户是否有组织访问权限
     */
    boolean hasUserOrgPermission(Long userId, Long orgId);

    /**
     * 根据用户ID获取默认登录组织
     */
    SysOrganization getUserDefaultOrg(Long userId);

    /**
     * 设置用户默认登录组织
     */
    boolean setUserDefaultOrg(Long userId, Long orgId);

    /**
     * 为用户分配组织权限
     */
    boolean assignUserOrgPermission(Long userId, Long orgId, Boolean isDefault);

    /**
     * 移除用户组织权限
     */
    boolean removeUserOrgPermission(Long userId, Long orgId);

    /**
     * 检查组织是否有子组织
     */
    boolean hasChildOrgs(Long orgId);

    /**
     * 检查组织下是否有用户
     */
    boolean hasOrgUsers(Long orgId);

    /**
     * 根据条件查询组织
     */
    List<SysOrganization> listOrgs(SysOrganization org);

    /**
     * 获取组织层级统计
     */
    List<SysOrganization> getOrgLevelStatistics();

    /**
     * 根据ID列表获取组织列表
     */
    List<SysOrganization> listByIds(List<Long> orgIds);
}