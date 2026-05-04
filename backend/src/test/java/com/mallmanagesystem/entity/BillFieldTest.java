package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Bill 实体字段反射验证（Phase 0-A 验收）")
public class BillFieldTest {

    @Test
    @DisplayName("@TableName 应为 bill")
    void tableName_isBill() {
        TableName ann = Bill.class.getAnnotation(TableName.class);
        assertNotNull(ann, "Bill 必须有 @TableName 注解");
        assertEquals("bill", ann.value());
    }

    @Test
    @DisplayName("Bill 必须包含业务方向字段（direction 映射 direction 列）")
    void hasDirectionField() throws Exception {
        Field f = Bill.class.getDeclaredField("direction");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("direction", ann.value());
    }

    @Test
    @DisplayName("Bill 必须包含来源/对手方/部门字段")
    void hasSourcePartnerDept() throws Exception {
        assertNotNull(Bill.class.getDeclaredField("billSource"));
        assertNotNull(Bill.class.getDeclaredField("partnerId"));
        assertNotNull(Bill.class.getDeclaredField("deptId"));
    }

    @Test
    @DisplayName("Bill 必须包含含税四字段")
    void hasTaxFields() throws Exception {
        assertNotNull(Bill.class.getDeclaredField("taxRate"));
        assertNotNull(Bill.class.getDeclaredField("grossAmount"));
        assertNotNull(Bill.class.getDeclaredField("taxAmount"));
        assertNotNull(Bill.class.getDeclaredField("netAmount"));
    }
}
