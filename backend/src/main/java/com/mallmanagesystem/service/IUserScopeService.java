package com.mallmanagesystem.service;

import com.mallmanagesystem.entity.SysUserScope;

import java.util.List;

/**
 * 业务对象操作范围服务（spec §5.6 Tier 3）。
 * 类目 + 品牌精度，READ / WRITE 分开。
 */
public interface IUserScopeService {

    List<SysUserScope> getEffectiveScopes(Long userId, String scopeType, String permissionType);

    List<SysUserScope> getEffectiveScopesWithDeptFallback(Long userId, Long deptId, String scopeType, String permissionType);

    boolean isInScope(List<SysUserScope> scopes, String scopeType, Long scopeId);

    void assignScopes(String holderType, Long holderId, List<SysUserScope> scopes);
}
