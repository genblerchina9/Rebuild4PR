-- 添加 merchant_id 列到 contract_payment_plan 表
-- 用于支持商户维度查询账单
ALTER TABLE contract_payment_plan ADD COLUMN merchant_id BIGINT DEFAULT NULL COMMENT '商户ID(冗余)' AFTER merchant_name;

-- 可选：添加索引以提高查询性能
ALTER TABLE contract_payment_plan ADD INDEX idx_merchant_id (merchant_id);
