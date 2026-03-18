-- 为 contract_payment_plan 表添加品牌名称字段
-- 用于在前端账单列表中显示品牌信息

-- 添加字段
ALTER TABLE contract_payment_plan
ADD COLUMN brand_name VARCHAR(100) DEFAULT NULL COMMENT '品牌名称(冗余)' AFTER merchant_name;

-- 从品牌表和合同表复制品牌名称到账单表（一次性数据回填）
UPDATE contract_payment_plan cpp
INNER JOIN merchant_contract mc ON cpp.contract_id = mc.id
INNER JOIN merchant_brand mb ON mc.brand_id = mb.id
SET cpp.brand_name = mb.brand_name
WHERE cpp.brand_name IS NULL AND mc.brand_id IS NOT NULL;
