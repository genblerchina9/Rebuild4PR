package com.mallmanagesystem.dto;

import com.mallmanagesystem.entity.SysOrganization;
import lombok.Data;

import java.util.List;

/**
 * 用户可登录组织响应DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-28
 */
@Data
public class UserAvailableOrgsResponse {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realname;

    /**
     * 默认登录组织ID
     */
    private Long defaultOrgId;

    /**
     * 默认登录组织信息
     */
    private SysOrganization defaultOrg;

    /**
     * 可登录的组织列表
     */
    private List<SysOrganization> availableOrgs;

    /**
     * 总部组织信息（如果有权限）
     */
    private SysOrganization headquarters;

    /**
     * 用户拥有的门店列表
     */
    private List<SysOrganization> stores;

    /**
     * 用户拥有的部门列表
     */
    private List<SysOrganization> departments;

    /**
     * 组织权限类型标识
     */
    private List<OrgPermission> orgPermissions;

    /**
     * 组织权限信息
     */
    @Data
    public static class OrgPermission {
        /**
         * 组织ID
         */
        private Long orgId;

        /**
         * 组织名称
         */
        private String orgName;

        /**
         * 组织层级
         */
        private Integer orgLevel;

        /**
         * 是否为默认登录组织
         */
        private Boolean isDefault;

        /**
         * 权限范围类型
         */
        private Integer permissionScope;

        /**
         * 权限范围描述
         */
        private String permissionScopeDesc;
    }

    /**
     * 获取第一个可登录的组织（如果没有默认组织）
     */
    public SysOrganization getFirstAvailableOrg() {
        if (defaultOrg != null) {
            return defaultOrg;
        }
        return availableOrgs != null && !availableOrgs.isEmpty() ? availableOrgs.get(0) : null;
    }

    /**
     * 检查用户是否有总部权限
     */
    public boolean hasHeadquartersPermission() {
        return headquarters != null;
    }

    /**
     * 检查用户是否有门店权限
     */
    public boolean hasStorePermission() {
        return stores != null && !stores.isEmpty();
    }

    /**
     * 检查用户是否有部门权限
     */
    public boolean hasDepartmentPermission() {
        return departments != null && !departments.isEmpty();
    }

    /**
     * 获取用户的最高组织层级
     */
    public Integer getHighestOrgLevel() {
        Integer highestLevel = Integer.MAX_VALUE;

        if (headquarters != null) {
            highestLevel = 1;
        } else if (stores != null && !stores.isEmpty()) {
            highestLevel = 2;
        } else if (departments != null && !departments.isEmpty()) {
            highestLevel = 3;
        }

        return highestLevel == Integer.MAX_VALUE ? null : highestLevel;
    }
}