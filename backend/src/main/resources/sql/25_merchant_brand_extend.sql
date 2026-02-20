-- =====================================================
-- 25_merchant_brand_extend.sql
-- 品牌字段扩展 - 增加面积需求、工程条件、品牌类型
-- MySQL 8.0 兼容（不使用 ADD COLUMN IF NOT EXISTS）
-- =====================================================

USE mall_manage_system;

-- 安全添加列的存储过程
DROP PROCEDURE IF EXISTS safe_add_column;
DELIMITER //
CREATE PROCEDURE safe_add_column(
    IN p_table VARCHAR(64),
    IN p_column VARCHAR(64),
    IN p_definition VARCHAR(500)
)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = p_table
          AND column_name = p_column
    ) THEN
        SET @sql = CONCAT('ALTER TABLE ', p_table, ' ADD COLUMN ', p_column, ' ', p_definition);
        PREPARE stmt FROM @sql;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

-- 品牌类型（主力店/次主力/散铺）
CALL safe_add_column('merchant_brand', 'brand_type',
    "VARCHAR(20) DEFAULT NULL COMMENT '品牌类型：ANCHOR主力店/SUB_ANCHOR次主力/STANDARD散铺'");

-- 面积需求
CALL safe_add_column('merchant_brand', 'min_area',
    "DECIMAL(10,2) DEFAULT NULL COMMENT '最小面积需求（㎡）'");

CALL safe_add_column('merchant_brand', 'max_area',
    "DECIMAL(10,2) DEFAULT NULL COMMENT '最大面积需求（㎡）'");

-- 工程条件
CALL safe_add_column('merchant_brand', 'need_exhaust',
    "TINYINT DEFAULT 0 COMMENT '是否需要排烟：0否 1是'");

CALL safe_add_column('merchant_brand', 'need_power',
    "TINYINT DEFAULT 0 COMMENT '是否需要独立电表：0否 1是'");

CALL safe_add_column('merchant_brand', 'power_demand',
    "VARCHAR(100) DEFAULT NULL COMMENT '电量需求说明'");

-- 租金承受力
CALL safe_add_column('merchant_brand', 'rent_tolerance',
    "DECIMAL(10,2) DEFAULT NULL COMMENT '租金承受力上限（元/㎡/月）'");

-- 清理存储过程
DROP PROCEDURE IF EXISTS safe_add_column;
