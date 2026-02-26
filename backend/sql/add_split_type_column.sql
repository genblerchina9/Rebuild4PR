-- 合同表新增分解方式字段
ALTER TABLE merchant_contract
  ADD COLUMN split_type VARCHAR(20) DEFAULT 'NATURAL_YEAR' COMMENT '分解方式(NATURAL_YEAR/CONTRACT_YEAR)' AFTER payment_collection_type;
