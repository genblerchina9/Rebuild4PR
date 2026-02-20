-- 创建 safe_add_column 存储过程（如不存在）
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

-- 为 sys_organization 添加面积字段（业态规划基准）
CALL safe_add_column('sys_organization', 'total_area', "DECIMAL(12,2) DEFAULT NULL COMMENT '项目总建筑面积（m²）'");
CALL safe_add_column('sys_organization', 'rentable_area', "DECIMAL(12,2) DEFAULT NULL COMMENT '可租赁面积（m²），业态规划基准'");
