-- 洽谈记录增加铺位关联字段
ALTER TABLE merchant_negotiation
  ADD COLUMN asset_id BIGINT DEFAULT NULL COMMENT '关联铺位ID' AFTER merchant_id;

CREATE INDEX idx_negotiation_asset ON merchant_negotiation(asset_id);
