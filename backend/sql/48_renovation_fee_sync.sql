-- ============================================================
-- 48_renovation_fee_sync.sql
-- 装修费用自动同步到费用录入
-- 在 contract_monthly_fee 表新增 renovation_id 关联字段
-- ============================================================

ALTER TABLE contract_monthly_fee
  ADD COLUMN renovation_id BIGINT DEFAULT NULL
    COMMENT '关联装修筹备ID（费用来源为RENOVATION时）' AFTER contract_id;

ALTER TABLE contract_monthly_fee ADD INDEX idx_renovation_id (renovation_id);
