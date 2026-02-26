-- 合同表补充 payment_collection_type 字段
ALTER TABLE merchant_contract
ADD COLUMN payment_collection_type varchar(32) DEFAULT NULL COMMENT '收款方式：UNIFIED-统一收款 SELF-自行收款'
AFTER opening_date;
