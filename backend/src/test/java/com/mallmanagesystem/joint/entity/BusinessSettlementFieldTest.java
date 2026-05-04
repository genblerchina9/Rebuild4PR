package com.mallmanagesystem.joint.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("BusinessSettlement 实体字段反射验证")
public class BusinessSettlementFieldTest {

    @Test
    @DisplayName("@TableName 应为 business_settlement")
    void tableName() {
        TableName ann = BusinessSettlement.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("business_settlement", ann.value());
    }

    @Test
    @DisplayName("BusinessSettlement 必须包含 businessMode 字段")
    void hasBusinessModeField() throws Exception {
        java.lang.reflect.Field f = BusinessSettlement.class.getDeclaredField("businessMode");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("business_mode", ann.value());
    }
}
