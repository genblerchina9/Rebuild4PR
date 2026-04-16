USE mall_manage_system;

-- 为洽谈记录表增加带看人和带看次数字段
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

CALL safe_add_column('merchant_negotiation', 'viewing_person',
    "VARCHAR(64) DEFAULT NULL COMMENT '带看人'");

CALL safe_add_column('merchant_negotiation', 'viewing_count',
    "INT DEFAULT 1 COMMENT '带看次数'");

DROP PROCEDURE IF EXISTS safe_add_column;
