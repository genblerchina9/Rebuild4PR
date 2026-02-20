-- =====================================================
-- 26_contract_attachments.sql
-- 合同附件字段 + 审批状态字段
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

-- 合同附件（JSON格式存储文件列表）
CALL safe_add_column('merchant_contract', 'attachments',
    "TEXT DEFAULT NULL COMMENT '合同附件JSON：[{name,url,size,uploadTime}]'");

-- 合同审批状态
CALL safe_add_column('merchant_contract', 'approval_status',
    "VARCHAR(20) DEFAULT NULL COMMENT '审批状态：PENDING审批中/APPROVED已通过/REJECTED已驳回，NULL=未提交审批'");

CALL safe_add_column('merchant_contract', 'approval_instance_id',
    "BIGINT DEFAULT NULL COMMENT '关联的审批流程实例ID'");

-- 清理存储过程
DROP PROCEDURE IF EXISTS safe_add_column;
