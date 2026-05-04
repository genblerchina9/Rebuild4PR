package com.mallmanagesystem.util;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.annotation.DataPermission.DataScope;
import com.mallmanagesystem.entity.SysDept;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DataScopeHelper 单元测试
 *
 * @author system
 * @version 1.0.0
 */
@DisplayName("DataScopeHelper 数据权限工具测试")
public class DataScopeHelperTest {

    private SysRoleMapper roleMapper;
    private SysDeptMapper deptMapper;
    private DataScopeHelper helper;

    @BeforeEach
    void setUp() {
        roleMapper = mock(SysRoleMapper.class);
        deptMapper = mock(SysDeptMapper.class);
        helper = new DataScopeHelper(roleMapper, deptMapper);
    }

    @AfterEach
    void tearDown() {
        DataScopeHelper.clearRequestCache();
    }

    // ==================== resolveDataScope ====================

    @Test
    @DisplayName("null userId → 返回SELF")
    void resolveDataScope_nullUserId_returnsSELF() {
        DataScope result = helper.resolveDataScope(null);
        assertEquals(DataScope.SELF, result);
    }

    @Test
    @DisplayName("无角色 → 返回SELF")
    void resolveDataScope_noRoles_returnsSELF() {
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.<SysRole>emptyList());
        DataScope result = helper.resolveDataScope(1L);
        assertEquals(DataScope.SELF, result);
    }

    @Test
    @DisplayName("单角色 ALL → 返回ALL")
    void resolveDataScope_singleRoleALL() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("1");
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.singletonList(role));

        DataScope result = helper.resolveDataScope(1L);
        assertEquals(DataScope.ALL, result);
    }

    @Test
    @DisplayName("单角色 SELF → 返回SELF")
    void resolveDataScope_singleRoleSELF() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("5");
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.singletonList(role));

        DataScope result = helper.resolveDataScope(1L);
        assertEquals(DataScope.SELF, result);
    }

    @Test
    @DisplayName("多角色 → 取最宽松值")
    void resolveDataScope_multipleRoles_takesMostPermissive() {
        SysRole role1 = new SysRole();
        role1.setId(1L);
        role1.setDataScope("5"); // SELF

        SysRole role2 = new SysRole();
        role2.setId(2L);
        role2.setDataScope("3"); // DEPT

        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Arrays.asList(role1, role2));

        DataScope result = helper.resolveDataScope(1L);
        assertEquals(DataScope.DEPT, result);
    }

    @Test
    @DisplayName("多角色含ALL → 返回ALL")
    void resolveDataScope_multipleRoles_withALL() {
        SysRole role1 = new SysRole();
        role1.setId(1L);
        role1.setDataScope("1"); // ALL

        SysRole role2 = new SysRole();
        role2.setId(2L);
        role2.setDataScope("5"); // SELF

        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Arrays.asList(role1, role2));

        DataScope result = helper.resolveDataScope(1L);
        assertEquals(DataScope.ALL, result);
    }

    @Test
    @DisplayName("角色dataScope为null → 等同SELF")
    void resolveDataScope_nullDataScope_treatedAsSELF() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope(null);
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.singletonList(role));

        DataScope result = helper.resolveDataScope(1L);
        assertEquals(DataScope.SELF, result);
    }

    // ==================== resolveDeptIds ====================

    @Test
    @DisplayName("ALL scope → 不过滤部门(null)")
    void resolveDeptIds_ALL_returnsNull() {
        List<Long> result = helper.resolveDeptIds(1L, 100L, DataScope.ALL);
        assertNull(result);
    }

    @Test
    @DisplayName("DEPT scope → 返回单个部门ID")
    void resolveDeptIds_DEPT_returnsSingleton() {
        List<Long> result = helper.resolveDeptIds(1L, 100L, DataScope.DEPT);
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(Long.valueOf(100L), result.get(0));
    }

    @Test
    @DisplayName("DEPT scope + null deptId → 空列表")
    void resolveDeptIds_DEPT_nullDeptId_returnsEmpty() {
        List<Long> result = helper.resolveDeptIds(1L, null, DataScope.DEPT);
        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("SELF scope → 不按部门过滤(null)")
    void resolveDeptIds_SELF_returnsNull() {
        List<Long> result = helper.resolveDeptIds(1L, 100L, DataScope.SELF);
        assertNull(result);
    }

    @Test
    @DisplayName("DEPT_AND_CHILD → 递归收集部门树")
    void resolveDeptIds_DEPT_AND_CHILD_collectsTree() {
        SysDept child1 = new SysDept();
        child1.setId(201L);
        SysDept child2 = new SysDept();
        child2.setId(202L);

        when(deptMapper.selectChildrenByParentId(100L)).thenReturn(Arrays.asList(child1, child2));
        when(deptMapper.selectChildrenByParentId(201L)).thenReturn(Collections.<SysDept>emptyList());
        when(deptMapper.selectChildrenByParentId(202L)).thenReturn(Collections.<SysDept>emptyList());

        List<Long> result = helper.resolveDeptIds(1L, 100L, DataScope.DEPT_AND_CHILD);
        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.contains(100L));
        assertTrue(result.contains(201L));
        assertTrue(result.contains(202L));
    }

    @Test
    @DisplayName("CUSTOM → 从sys_role_dept读取部门")
    void resolveDeptIds_CUSTOM_resolvesFromRoleDept() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("2");

        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.singletonList(role));
        when(roleMapper.selectRoleDeptIds(1L)).thenReturn(Arrays.asList(300L, 301L));

        List<Long> result = helper.resolveDeptIds(1L, 100L, DataScope.CUSTOM);
        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains(300L));
        assertTrue(result.contains(301L));
    }

    // ==================== resolveContext (ThreadLocal cache) ====================

    @Test
    @DisplayName("同一userId → 缓存命中，只查一次DB")
    void resolveContext_cachesResult() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("1");
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.singletonList(role));

        DataScopeHelper.DataScopeContext ctx1 = helper.resolveContext(1L, 10L, 100L, 1);
        DataScopeHelper.DataScopeContext ctx2 = helper.resolveContext(1L, 10L, 100L, 1);

        assertSame(ctx1, ctx2);
        verify(roleMapper, times(1)).selectRolesByUserId(1L);
    }

    @Test
    @DisplayName("不同userId → 重新解析")
    void resolveContext_differentUserId_resolvesAgain() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("5");
        when(roleMapper.selectRolesByUserId(anyLong())).thenReturn(Collections.singletonList(role));

        helper.resolveContext(1L, 10L, 100L, 1);
        helper.resolveContext(2L, 20L, 200L, 2);

        verify(roleMapper, times(2)).selectRolesByUserId(anyLong());
    }

    // ==================== applyFilters ====================

    @Test
    @DisplayName("总部用户 + ALL → 无过滤条件")
    void applyFilters_HQuser_noFilter() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(1L, 10L, 100L, 1, DataScope.ALL, null);

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertTrue(sql == null || sql.isEmpty());
    }

    @Test
    @DisplayName("分公司用户 → 注入org_id条件")
    void applyFilters_branchUser_orgFilter() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(1L, 10L, 200L, 2, DataScope.ALL, null);

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("org_id"), "SQL应包含org_id");
    }

    @Test
    @DisplayName("SELF scope → 注入create_by条件")
    void applyFilters_SELF_createByFilter() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(42L, 10L, 100L, 1, DataScope.SELF, null);

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("create_by"), "SQL应包含create_by");
    }

    @Test
    @DisplayName("DEPT scope → 注入dept_id条件")
    void applyFilters_DEPT_deptFilter() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(1L, 10L, 100L, 1, DataScope.DEPT,
                Collections.singletonList(10L));

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("dept_id"));
    }

    @Test
    @DisplayName("DEPT_AND_CHILD → 注入IN条件")
    void applyFilters_DEPT_AND_CHILD_inClause() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(1L, 10L, 100L, 1, DataScope.DEPT_AND_CHILD,
                Arrays.asList(10L, 11L, 12L));

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("dept_id"));
        assertTrue(sql.contains("IN"));
    }

    @Test
    @DisplayName("分公司 + SELF → 同时有org_id和create_by")
    void applyFilters_branchAndSelf_bothFilters() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(42L, 10L, 200L, 2, DataScope.SELF, null);

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("org_id"));
        assertTrue(sql.contains("create_by"));
    }

    @Test
    @DisplayName("enableOrgFilter=false → 跳过org过滤")
    void applyFilters_noOrgFilter() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestNoOrgPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(42L, 10L, 200L, 2, DataScope.SELF, null);

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertFalse(sql.contains("org_id"));
        assertTrue(sql.contains("create_by"));
    }

    @Test
    @DisplayName("无可见部门 → 应用 dept_id = -1 空结果过滤（绕开 Druid SQL 防火墙）")
    void applyFilters_noVisibleDepts_emptyResult() {
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createTestDataPermission();
        DataScopeHelper.DataScopeContext ctx = createContext(1L, null, 100L, 1, DataScope.DEPT,
                Collections.<Long>emptyList());

        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        // 实现位于 DataScopeHelper.java:366 — wrapper.apply(deptFieldName + " = -1")
        // 用 "= -1" 而非 "1 = 0" 是为了避开 Druid SQL 防火墙的恒假断言拦截
        assertTrue(sql.contains("= -1"),
                "expected SQL to contain '= -1' (empty result filter); got: " + sql);
    }

    // ==================== clearRequestCache ====================

    @Test
    @DisplayName("清理缓存后重新创建上下文")
    void clearRequestCache_invalidatesCache() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("1");
        when(roleMapper.selectRolesByUserId(1L)).thenReturn(Collections.singletonList(role));

        DataScopeHelper.DataScopeContext ctx1 = helper.resolveContext(1L, 10L, 100L, 1);
        assertNotNull(ctx1);

        DataScopeHelper.clearRequestCache();

        DataScopeHelper.DataScopeContext ctx2 = helper.resolveContext(1L, 10L, 100L, 1);
        assertNotSame(ctx1, ctx2);
    }

    // ==================== DataScope enum ====================

    @Test
    @DisplayName("DataScope code映射完整")
    void dataScope_codeMapping() {
        assertEquals(DataScope.ALL, DataScope.fromCode("1"));
        assertEquals(DataScope.CUSTOM, DataScope.fromCode("2"));
        assertEquals(DataScope.DEPT, DataScope.fromCode("3"));
        assertEquals(DataScope.DEPT_AND_CHILD, DataScope.fromCode("4"));
        assertEquals(DataScope.SELF, DataScope.fromCode("5"));
    }

    @Test
    @DisplayName("DataScope 未知code → SELF")
    void dataScope_unknownCode_returnsSELF() {
        assertEquals(DataScope.SELF, DataScope.fromCode("99"));
        assertEquals(DataScope.SELF, DataScope.fromCode(null));
        assertEquals(DataScope.SELF, DataScope.fromCode("abc"));
    }

    // ==================== 辅助方法 ====================

    private DataScopeHelper.DataScopeContext createContext(Long userId, Long deptId, Long orgId,
                                                           Integer orgLevel, DataScope scope,
                                                           List<Long> deptIds) {
        DataScopeHelper.DataScopeContext ctx = new DataScopeHelper.DataScopeContext();
        ctx.setUserId(userId);
        ctx.setDeptId(deptId);
        ctx.setOrgId(orgId);
        ctx.setOrgLevel(orgLevel);
        ctx.setScope(scope);
        ctx.setDeptIds(deptIds);
        return ctx;
    }

    private DataPermission createTestDataPermission() {
        return new DataPermission() {
            @Override public DataScope scope() { return DataScope.ALL; }
            @Override public String orgFieldName() { return "org_id"; }
            @Override public String deptFieldName() { return "dept_id"; }
            @Override public String userFieldName() { return "create_by"; }
            @Override public boolean enableOrgFilter() { return true; }
            @Override public boolean enableDeptFilter() { return true; }
            @Override public boolean useRoleScope() { return true; }
            @Override public Class<DataPermission> annotationType() { return DataPermission.class; }
        };
    }

    private DataPermission createTestNoOrgPermission() {
        return new DataPermission() {
            @Override public DataScope scope() { return DataScope.ALL; }
            @Override public String orgFieldName() { return "org_id"; }
            @Override public String deptFieldName() { return "dept_id"; }
            @Override public String userFieldName() { return "create_by"; }
            @Override public boolean enableOrgFilter() { return false; }
            @Override public boolean enableDeptFilter() { return true; }
            @Override public boolean useRoleScope() { return true; }
            @Override public Class<DataPermission> annotationType() { return DataPermission.class; }
        };
    }
}
