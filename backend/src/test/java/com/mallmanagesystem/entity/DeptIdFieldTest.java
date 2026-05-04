package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.mallmanagesystem.joint.entity.BusinessSettlement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("dept_id 字段反射验收（Phase 0-C）")
public class DeptIdFieldTest {

    @Test
    @DisplayName("SalesRecord 必须包含 deptId 字段")
    void salesRecord_hasDeptId() throws Exception {
        java.lang.reflect.Field f = SalesRecord.class.getDeclaredField("deptId");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("dept_id", ann.value());
    }

    @Test
    @DisplayName("BusinessSettlement 必须包含 deptId 字段")
    void businessSettlement_hasDeptId() throws Exception {
        java.lang.reflect.Field f = BusinessSettlement.class.getDeclaredField("deptId");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("dept_id", ann.value());
    }

    @Test
    @DisplayName("SysUserScope 必须有正确的 @TableName")
    void sysUserScope_tableName() {
        TableName ann = SysUserScope.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("sys_user_scope", ann.value());
    }

    @Test
    @DisplayName("SysUserScope 必须包含 holderType/holderId/scopeType/scopeId/permissionType 字段")
    void sysUserScope_hasAllFields() throws Exception {
        assertNotNull(SysUserScope.class.getDeclaredField("holderType"));
        assertNotNull(SysUserScope.class.getDeclaredField("holderId"));
        assertNotNull(SysUserScope.class.getDeclaredField("scopeType"));
        assertNotNull(SysUserScope.class.getDeclaredField("scopeId"));
        assertNotNull(SysUserScope.class.getDeclaredField("permissionType"));
    }
}
