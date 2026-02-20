-- =====================================================
-- 30_brand_status_fields.sql
-- 品牌状态双维度：审核状态 + 合作状态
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

-- 审核状态：PENDING待审核 / APPROVED已通过 / REJECTED已驳回
CALL safe_add_column('merchant_brand', 'approval_status',
    "VARCHAR(20) NOT NULL DEFAULT 'APPROVED' COMMENT '审核状态：PENDING待审核/APPROVED已通过/REJECTED已驳回'");

-- 合作状态：AVAILABLE可合作 / INTENTION意向中 / COOPERATING合作中 / SUSPENDED暂停合作 / BLACKLISTED黑名单
CALL safe_add_column('merchant_brand', 'cooperation_status',
    "VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '合作状态：AVAILABLE可合作/INTENTION意向中/COOPERATING合作中/SUSPENDED暂停合作/BLACKLISTED黑名单'");

-- 存量数据迁移：status=1(正常) → APPROVED+AVAILABLE，status=0(停用) → APPROVED+SUSPENDED
UPDATE merchant_brand SET approval_status = 'APPROVED', cooperation_status = 'AVAILABLE'
WHERE status = 1 AND deleted = 0;

UPDATE merchant_brand SET approval_status = 'APPROVED', cooperation_status = 'SUSPENDED'
WHERE status = 0 AND deleted = 0;

-- 清理存储过程
DROP PROCEDURE IF EXISTS safe_add_column;
