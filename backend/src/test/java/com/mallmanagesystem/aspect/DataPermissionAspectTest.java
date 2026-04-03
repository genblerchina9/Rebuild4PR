package com.mallmanagesystem.aspect;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mallmanagesystem.annotation.DataPermission;
import com.mallmanagesystem.annotation.DataPermission.DataScope;
import com.mallmanagesystem.entity.SysRole;
import com.mallmanagesystem.mapper.SysDeptMapper;
import com.mallmanagesystem.mapper.SysRoleMapper;
import com.mallmanagesystem.util.DataScopeHelper;
import com.mallmanagesystem.util.DataScopeHelper.DataScopeContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * DataPermissionAspect 集成测试
 * 直接测试 DataScopeHelper + QueryWrapper 的组合效果，验证切面的实际行为。
 *
 * @author system
 * @version 1.0.0
 */
@DisplayName("数据权限切面集成测试")
public class DataPermissionAspectTest {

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

    @Test
    @DisplayName("分公司用户 + DEPT scope → org_id + dept_id双重过滤")
    void branchUser_DEPT_scope_doubleFilter() {
        // 模拟角色 dataScope=3(DEPT)
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("3");
        when(roleMapper.selectRolesByUserId(anyLong())).thenReturn(Collections.singletonList(role));

        DataScopeContext ctx = helper.resolveContext(1L, 10L, 200L, 2);
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createDefaultPermission();
        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("org_id"));
        assertTrue(sql.contains("dept_id"));
    }

    @Test
    @DisplayName("总部用户 + ALL scope → 无任何过滤")
    void hqUser_ALL_scope_noFilter() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("1");
        when(roleMapper.selectRolesByUserId(anyLong())).thenReturn(Collections.singletonList(role));

        DataScopeContext ctx = helper.resolveContext(1L, 10L, 100L, 1);
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createDefaultPermission();
        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertTrue(sql == null || sql.isEmpty());
    }

    @Test
    @DisplayName("分公司用户 + SELF scope → org_id + create_by双重过滤")
    void branchUser_SELF_scope_orgAndUserFilter() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("5");
        when(roleMapper.selectRolesByUserId(anyLong())).thenReturn(Collections.singletonList(role));

        DataScopeContext ctx = helper.resolveContext(42L, 10L, 200L, 2);
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = createDefaultPermission();
        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("org_id"));
        assertTrue(sql.contains("create_by"));
    }

    @Test
    @DisplayName("自定义字段名 → 注入正确的字段名")
    void customFieldNames_injectedCorrectly() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("3");
        when(roleMapper.selectRolesByUserId(anyLong())).thenReturn(Collections.singletonList(role));

        DataScopeContext ctx = helper.resolveContext(1L, 10L, 200L, 2);
        QueryWrapper<Object> wrapper = new QueryWrapper<>();
        DataPermission dp = new DataPermission() {
            @Override public DataScope scope() { return DataScope.ALL; }
            @Override public String orgFieldName() { return "primary_dept_id"; }
            @Override public String deptFieldName() { return "dept_id"; }
            @Override public String userFieldName() { return "creator_id"; }
            @Override public boolean enableOrgFilter() { return true; }
            @Override public boolean enableDeptFilter() { return true; }
            @Override public boolean useRoleScope() { return true; }
            @Override public Class<DataPermission> annotationType() { return DataPermission.class; }
        };
        helper.applyFilters(wrapper, dp, ctx);

        String sql = wrapper.getCustomSqlSegment();
        assertNotNull(sql);
        assertTrue(sql.contains("primary_dept_id"));
        assertTrue(sql.contains("dept_id"));
    }

    @Test
    @DisplayName("Map参数 → 注入org_id键值")
    void mapParameter_orgIdInjected() {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setDataScope("1"); // ALL
        when(roleMapper.selectRolesByUserId(anyLong())).thenReturn(Collections.singletonList(role));

        DataScopeContext ctx = helper.resolveContext(1L, 10L, 200L, 2);
        java.util.Map<String, Object> paramMap = new java.util.HashMap<>();
        DataPermission dp = createDefaultPermission();
        helper.applyToMap(paramMap, dp, ctx);

        assertEquals(200L, paramMap.get("org_id"));
    }

    // ==================== 辅助方法 ====================

    private DataPermission createDefaultPermission() {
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
}
