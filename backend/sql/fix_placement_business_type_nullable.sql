-- 允许 business_type_id 为 NULL（意向可能没有业态信息）
ALTER TABLE merchant_placement MODIFY COLUMN business_type_id BIGINT NULL COMMENT '业态ID';
