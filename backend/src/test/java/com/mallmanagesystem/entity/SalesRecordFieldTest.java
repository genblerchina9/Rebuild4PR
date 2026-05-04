package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SalesRecord 实体字段反射验证（Phase 0-B 验收）")
public class SalesRecordFieldTest {

    @Test
    @DisplayName("@TableName 应为 sales_record")
    void tableName_isSalesRecord() {
        TableName ann = SalesRecord.class.getAnnotation(TableName.class);
        assertNotNull(ann, "SalesRecord 必须有 @TableName 注解");
        assertEquals("sales_record", ann.value());
    }

    @Test
    @DisplayName("SalesRecord 必须包含 storeId 字段（Task 4 新增）")
    void hasStoreIdField() throws Exception {
        java.lang.reflect.Field f = SalesRecord.class.getDeclaredField("storeId");
        TableField ann = f.getAnnotation(TableField.class);
        assertNotNull(ann);
        assertEquals("store_id", ann.value());
    }

    @Test
    @DisplayName("SalesRecord 必须保留含税四字段（Plan 0-A 引入）")
    void hasTaxFields() throws Exception {
        assertNotNull(SalesRecord.class.getDeclaredField("taxRate"));
        assertNotNull(SalesRecord.class.getDeclaredField("grossAmount"));
        assertNotNull(SalesRecord.class.getDeclaredField("taxAmount"));
        assertNotNull(SalesRecord.class.getDeclaredField("netAmount"));
    }

    @Test
    @DisplayName("SalesItem.@TableName = sales_item")
    void salesItemTableName() {
        TableName ann = SalesItem.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("sales_item", ann.value());
    }

    @Test
    @DisplayName("SalesPayment.@TableName = sales_payment")
    void salesPaymentTableName() {
        TableName ann = SalesPayment.class.getAnnotation(TableName.class);
        assertNotNull(ann);
        assertEquals("sales_payment", ann.value());
    }
}
