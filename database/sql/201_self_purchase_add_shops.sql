-- 采购合同新增铺位字段
ALTER TABLE self_purchase_contract
  ADD COLUMN shop_ids text DEFAULT NULL COMMENT '铺位IDs(JSON数组)',
  ADD COLUMN shop_names text DEFAULT NULL COMMENT '铺位名称(JSON数组)',
  ADD COLUMN total_area decimal(14,2) DEFAULT NULL COMMENT '总面积(㎡)';
