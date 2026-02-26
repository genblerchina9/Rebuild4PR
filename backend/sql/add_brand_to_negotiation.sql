-- 洽谈记录增加品牌字段
ALTER TABLE merchant_negotiation ADD COLUMN brand_id BIGINT NULL COMMENT '品牌ID' AFTER merchant_id;
ALTER TABLE merchant_negotiation ADD COLUMN brand_name VARCHAR(100) NULL COMMENT '品牌名称' AFTER brand_id;
