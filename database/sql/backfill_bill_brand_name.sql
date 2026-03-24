-- 回填账单品牌名称
-- 将合同关联的品牌名称更新到账单记录

UPDATE contract_payment_plan cpp
INNER JOIN merchant_contract mc ON cpp.contract_id = mc.id
INNER JOIN merchant_brand mb ON mc.brand_id = mb.id
SET cpp.brand_name = mb.brand_name
WHERE cpp.brand_name IS NULL OR cpp.brand_name = ''
  AND cpp.deleted = 0
  AND mc.brand_id IS NOT NULL
  AND mb.deleted = 0;

-- 查看更新结果
SELECT
    cpp.id,
    cpp.bill_no,
    cpp.contract_no,
    cpp.merchant_name,
    cpp.brand_name,
    mb.brand_name as brand_name_from_master
FROM contract_payment_plan cpp
LEFT JOIN merchant_contract mc ON cpp.contract_id = mc.id
LEFT JOIN merchant_brand mb ON mc.brand_id = mb.id
WHERE cpp.deleted = 0
LIMIT 10;
