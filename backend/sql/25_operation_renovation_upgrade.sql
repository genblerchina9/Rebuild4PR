-- =====================================================
-- 25_operation_renovation_upgrade.sql
-- 开业筹备管理 - merchant_renovation 表改造
-- =====================================================

USE mall_manage_system;

-- 1. 新增字段（逐条ADD，忽略已存在的列报错）
-- 如果列已存在会报错，可逐条执行或使用存储过程

-- 添加 renovation_manager
SET @sql = (SELECT IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_renovation' AND COLUMN_NAME = 'renovation_manager'),
  'SELECT 1',
  'ALTER TABLE merchant_renovation ADD COLUMN renovation_manager VARCHAR(64) DEFAULT NULL COMMENT ''装修负责人'' AFTER renovation_description'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加 renovation_manager_phone
SET @sql = (SELECT IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_renovation' AND COLUMN_NAME = 'renovation_manager_phone'),
  'SELECT 1',
  'ALTER TABLE merchant_renovation ADD COLUMN renovation_manager_phone VARCHAR(32) DEFAULT NULL COMMENT ''装修负责人电话'' AFTER renovation_manager'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加 renovation_company
SET @sql = (SELECT IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_renovation' AND COLUMN_NAME = 'renovation_company'),
  'SELECT 1',
  'ALTER TABLE merchant_renovation ADD COLUMN renovation_company VARCHAR(128) DEFAULT NULL COMMENT ''装修公司名称'' AFTER renovation_manager_phone'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加 opening_date
SET @sql = (SELECT IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_renovation' AND COLUMN_NAME = 'opening_date'),
  'SELECT 1',
  'ALTER TABLE merchant_renovation ADD COLUMN opening_date DATE DEFAULT NULL COMMENT ''实际开业日期'' AFTER acceptance_remark'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加 opening_by
SET @sql = (SELECT IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_renovation' AND COLUMN_NAME = 'opening_by'),
  'SELECT 1',
  'ALTER TABLE merchant_renovation ADD COLUMN opening_by VARCHAR(64) DEFAULT NULL COMMENT ''开业确认人'' AFTER opening_date'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 添加 reject_reason
SET @sql = (SELECT IF(
  EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_renovation' AND COLUMN_NAME = 'reject_reason'),
  'SELECT 1',
  'ALTER TABLE merchant_renovation ADD COLUMN reject_reason TEXT COMMENT ''验收驳回原因'' AFTER opening_by'
));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 数据迁移：将现有 status 值映射为新的4步状态
--    APPLIED        → PENDING_ENTRY
--    PERMITTED      → RENOVATING
--    IN_PROGRESS    → RENOVATING
--    COMPLETED      → PENDING_OPENING
--    ACCEPTED       → PENDING_OPENING
--    REJECTED       → RENOVATING
UPDATE merchant_renovation SET status = 'PENDING_ENTRY' WHERE status = 'APPLIED' AND deleted = 0;
UPDATE merchant_renovation SET status = 'RENOVATING'    WHERE status = 'PERMITTED' AND deleted = 0;
UPDATE merchant_renovation SET status = 'RENOVATING'    WHERE status = 'IN_PROGRESS' AND deleted = 0;
UPDATE merchant_renovation SET status = 'PENDING_OPENING' WHERE status = 'COMPLETED' AND deleted = 0;
UPDATE merchant_renovation SET status = 'PENDING_OPENING' WHERE status = 'ACCEPTED' AND deleted = 0;
UPDATE merchant_renovation SET status = 'RENOVATING'    WHERE status = 'REJECTED' AND deleted = 0;

-- 3. 将 acceptance_remark 数据迁移到 reject_reason（针对验收驳回的记录）
UPDATE merchant_renovation SET reject_reason = acceptance_remark WHERE acceptance_result = 'FAILED' AND acceptance_remark IS NOT NULL AND acceptance_remark != '';
