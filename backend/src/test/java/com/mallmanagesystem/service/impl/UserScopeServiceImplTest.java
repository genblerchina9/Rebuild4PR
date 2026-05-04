package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.entity.SysUserScope;
import com.mallmanagesystem.mapper.SysUserScopeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("UserScopeServiceImpl 操作范围服务测试")
public class UserScopeServiceImplTest {

    private SysUserScopeMapper mapper;
    private UserScopeServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SysUserScopeMapper.class);
        service = new UserScopeServiceImpl(mapper);
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户无 scope 记录 → 返回空列表（= 全部可操作）")
    void getEffectiveScopes_noRecords_returnsEmpty() {
        when(mapper.selectByHolder(eq("USER"), eq(100L), eq("READ")))
                .thenReturn(Collections.emptyList());

        List<SysUserScope> result = service.getEffectiveScopes(100L, "CATEGORY", "READ");

        assertTrue(result.isEmpty());
        verify(mapper).selectByHolder("USER", 100L, "READ");
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户有 scope 记录 → 按类型过滤返回")
    void getEffectiveScopes_userHasRecords_returnsFiltered() {
        SysUserScope catScope = new SysUserScope();
        catScope.setScopeType("CATEGORY");
        catScope.setScopeId(1L);

        SysUserScope brandScope = new SysUserScope();
        brandScope.setScopeType("BRAND");
        brandScope.setScopeId(2L);

        when(mapper.selectByHolder("USER", 100L, "READ"))
                .thenReturn(Arrays.asList(catScope, brandScope));

        List<SysUserScope> result = service.getEffectiveScopes(100L, "CATEGORY", "READ");

        assertEquals(1, result.size());
        assertEquals("CATEGORY", result.get(0).getScopeType());
        assertEquals(Long.valueOf(1L), result.get(0).getScopeId());
    }

    @Test
    @DisplayName("getEffectiveScopes: 用户级覆盖优先于部门级")
    void getEffectiveScopes_userOverridesDept() {
        SysUserScope userScope = new SysUserScope();
        userScope.setScopeType("CATEGORY");
        userScope.setScopeId(10L);

        when(mapper.selectByHolder("USER", 100L, "READ"))
                .thenReturn(Collections.singletonList(userScope));

        List<SysUserScope> result = service.getEffectiveScopes(100L, "CATEGORY", "READ");

        assertEquals(1, result.size());
        assertEquals(Long.valueOf(10L), result.get(0).getScopeId());
    }

    @Test
    @DisplayName("getEffectiveScopesWithDeptFallback: 用户无记录 → 降级到部门级")
    void getEffectiveScopes_fallsBackToDept() {
        Long deptId = 5L;

        SysUserScope deptScope = new SysUserScope();
        deptScope.setScopeType("CATEGORY");
        deptScope.setScopeId(20L);

        when(mapper.selectByHolder("USER", 100L, "READ"))
                .thenReturn(Collections.emptyList());
        when(mapper.selectByHolder("DEPT", deptId, "READ"))
                .thenReturn(Collections.singletonList(deptScope));

        List<SysUserScope> result = service.getEffectiveScopesWithDeptFallback(100L, deptId, "CATEGORY", "READ");

        assertEquals(1, result.size());
        assertEquals(Long.valueOf(20L), result.get(0).getScopeId());
    }

    @Test
    @DisplayName("isInScope: scopeId 在有效范围内 → true")
    void isInScope_withinScope_returnsTrue() {
        SysUserScope scope = new SysUserScope();
        scope.setScopeType("CATEGORY");
        scope.setScopeId(1L);

        assertTrue(service.isInScope(Collections.singletonList(scope), "CATEGORY", 1L));
    }

    @Test
    @DisplayName("isInScope: scopeId 不在范围内 → false")
    void isInScope_outOfScope_returnsFalse() {
        SysUserScope scope = new SysUserScope();
        scope.setScopeType("CATEGORY");
        scope.setScopeId(1L);

        assertFalse(service.isInScope(Collections.singletonList(scope), "CATEGORY", 999L));
    }

    @Test
    @DisplayName("isInScope: 空范围列表（= 全部可操作）→ true")
    void isInScope_emptyScope_returnsTrue() {
        assertTrue(service.isInScope(Collections.emptyList(), "CATEGORY", 999L));
    }

    @Test
    @DisplayName("assignScopes: 先删后写，保证幂等")
    void assignScopes_deletesBeforeInserting() {
        when(mapper.deleteByHolder("USER", 100L)).thenReturn(3);

        SysUserScope newScope = new SysUserScope();
        newScope.setHolderType("USER");
        newScope.setHolderId(100L);
        newScope.setScopeType("CATEGORY");
        newScope.setScopeId(5L);
        newScope.setPermissionType("WRITE");

        service.assignScopes("USER", 100L, Collections.singletonList(newScope));

        verify(mapper).deleteByHolder("USER", 100L);
        verify(mapper).insert(any(SysUserScope.class));
    }
}
