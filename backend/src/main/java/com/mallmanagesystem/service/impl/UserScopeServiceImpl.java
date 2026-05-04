package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysUserScope;
import com.mallmanagesystem.mapper.SysUserScopeMapper;
import com.mallmanagesystem.service.IUserScopeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserScopeServiceImpl implements IUserScopeService {

    private final SysUserScopeMapper mapper;

    @Override
    public List<SysUserScope> getEffectiveScopes(Long userId, String scopeType, String permissionType) {
        List<SysUserScope> scopes = mapper.selectByHolder(SysUserScope.HOLDER_TYPE_USER, userId, permissionType);
        return filterByType(scopes, scopeType);
    }

    @Override
    public List<SysUserScope> getEffectiveScopesWithDeptFallback(Long userId, Long deptId, String scopeType, String permissionType) {
        List<SysUserScope> userScopes = mapper.selectByHolder(SysUserScope.HOLDER_TYPE_USER, userId, permissionType);
        if (!userScopes.isEmpty()) {
            return filterByType(userScopes, scopeType);
        }
        if (deptId != null) {
            List<SysUserScope> deptScopes = mapper.selectByHolder(SysUserScope.HOLDER_TYPE_DEPT, deptId, permissionType);
            return filterByType(deptScopes, scopeType);
        }
        return Collections.emptyList();
    }

    @Override
    public boolean isInScope(List<SysUserScope> scopes, String scopeType, Long scopeId) {
        if (scopes == null || scopes.isEmpty()) {
            return true;
        }
        return scopes.stream()
                .anyMatch(s -> scopeType.equals(s.getScopeType()) && scopeId.equals(s.getScopeId()));
    }

    @Override
    @Transactional
    public void assignScopes(String holderType, Long holderId, List<SysUserScope> scopes) {
        mapper.deleteByHolder(holderType, holderId);
        if (scopes != null) {
            for (SysUserScope scope : scopes) {
                scope.setHolderType(holderType);
                scope.setHolderId(holderId);
                mapper.insert(scope);
            }
        }
        log.info("Assigned {} scopes for {} {}", scopes != null ? scopes.size() : 0, holderType, holderId);
    }

    private List<SysUserScope> filterByType(List<SysUserScope> scopes, String scopeType) {
        if (scopeType == null || scopeType.isEmpty()) {
            return scopes;
        }
        return scopes.stream()
                .filter(s -> scopeType.equals(s.getScopeType()))
                .collect(Collectors.toList());
    }
}
