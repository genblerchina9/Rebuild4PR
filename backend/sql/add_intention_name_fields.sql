-- 为 merchant_intention 表添加名称冗余字段
-- 用于在列表和详情中快速显示，避免关联查询

ALTER TABLE merchant_intention
ADD COLUMN merchant_name VARCHAR(128) NULL COMMENT '商户名称' AFTER merchant_id,
ADD COLUMN brand_name VARCHAR(128) NULL COMMENT '品牌名称' AFTER brand_id,
ADD COLUMN asset_name VARCHAR(128) NULL COMMENT '资产名称(铺位名)' AFTER asset_id;

-- 添加索引以提升查询性能
CREATE INDEX idx_merchant_intention_merchant_name ON merchant_intention(merchant_name);
CREATE INDEX idx_merchant_intention_brand_name ON merchant_intention(brand_name);
CREATE INDEX idx_merchant_intention_asset_name ON merchant_intention(asset_name);
