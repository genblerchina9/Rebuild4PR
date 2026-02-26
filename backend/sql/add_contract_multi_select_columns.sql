-- 合同多选数据持久化：新增品牌/签约公司/铺位的ID列表列
-- 保留原 brand_id, asset_id, sign_company 列用于 JOIN 查询和向后兼容

ALTER TABLE merchant_contract
  ADD COLUMN brand_ids VARCHAR(500) DEFAULT NULL COMMENT '品牌ID列表(逗号分隔)' AFTER brand_id,
  ADD COLUMN main_brand_id BIGINT DEFAULT NULL COMMENT '主品牌ID' AFTER brand_ids,
  ADD COLUMN sign_company_ids VARCHAR(500) DEFAULT NULL COMMENT '签约公司ID列表(逗号分隔)' AFTER sign_company,
  ADD COLUMN asset_ids VARCHAR(500) DEFAULT NULL COMMENT '铺位ID列表(逗号分隔)' AFTER asset_id;
