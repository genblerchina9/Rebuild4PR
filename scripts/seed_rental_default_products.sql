-- ================================================================
-- 补全租赁商品的 品类 + 品牌 + 条码 + SKU + 绑定结算方式
-- ================================================================

-- 品类映射（按行业）：
-- industry_id=1（餐饮）→ category_id=201
-- industry_id=2（零售）→ 按商户匹配：迅销→101, 卓欧→102, 华为→104
-- industry_id=3（科技/影城）→ category_id=104
-- industry_id=4（文化）→ category_id=104
-- industry_id=5（教育）→ category_id=104

-- Step 1a: 按商户设置正确的 category_id
UPDATE merchant_product SET category_id = 101
WHERE merchant_id = 1895100001000000001 AND product_code IN ('000011','000017','000020') AND category_id = 999;

UPDATE merchant_product SET category_id = 102
WHERE merchant_id = 1895100001000000002 AND product_code IN ('000012') AND category_id = 999;

UPDATE merchant_product SET category_id = 104
WHERE merchant_id = 1895100001000000003 AND product_code IN ('000013','000014','000022') AND category_id = 999;

UPDATE merchant_product SET category_id = 201
WHERE merchant_id = 1895100001000000004 AND product_code IN ('000007','000018','000021') AND category_id = 999;

UPDATE merchant_product SET category_id = 201
WHERE merchant_id = 1895100001000000005 AND product_code IN ('000015','000023') AND category_id = 999;

UPDATE merchant_product SET category_id = 201
WHERE merchant_id = 1895100001000000006 AND product_code IN ('000008','000016','000019') AND category_id = 999;

UPDATE merchant_product SET category_id = 104
WHERE merchant_id = 1895100001000000007 AND product_code IN ('000026') AND category_id = 999;

UPDATE merchant_product SET category_id = 104
WHERE merchant_id = 1895100001000000008 AND product_code IN ('000009','000025') AND category_id = 999;

UPDATE merchant_product SET category_id = 104
WHERE merchant_id = 1895100001000000009 AND product_code IN ('000010') AND category_id = 999;

UPDATE merchant_product SET category_id = 104
WHERE merchant_id = 1895100001000000010 AND product_code IN ('000024','000027','000028') AND category_id = 999;

-- Step 1b: 补 barcode
UPDATE merchant_product
SET barcode = CONCAT('29900000', LPAD(CAST(SUBSTRING(product_code, 4, 3) AS UNSIGNED), 5, '0'))
WHERE product_code IN (
  '000007','000008','000009','000010','000011','000012',
  '000013','000014','000015','000016','000017','000018',
  '000019','000020','000021','000022','000023','000024',
  '000025','000026','000027','000028'
) AND (barcode IS NULL OR barcode = '');

-- Step 1c: 补 brand_id — 按商户匹配已有品牌
UPDATE merchant_product SET brand_id = 1895000000000000001 WHERE merchant_id = 1895100001000000001 AND product_code IN ('000011','000017','000020') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000002 WHERE merchant_id = 1895100001000000002 AND product_code IN ('000012') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000003 WHERE merchant_id = 1895100001000000003 AND product_code IN ('000013','000014','000022') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000004 WHERE merchant_id = 1895100001000000004 AND product_code IN ('000007','000018','000021') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000005 WHERE merchant_id = 1895100001000000005 AND product_code IN ('000015','000023') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000006 WHERE merchant_id = 1895100001000000006 AND product_code IN ('000008','000016','000019') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000007 WHERE merchant_id = 1895100001000000007 AND product_code IN ('000026') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000008 WHERE merchant_id = 1895100001000000008 AND product_code IN ('000009','000025') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000009 WHERE merchant_id = 1895100001000000009 AND product_code IN ('000010') AND brand_id IS NULL;
UPDATE merchant_product SET brand_id = 1895000000000000010 WHERE merchant_id = 1895100001000000010 AND product_code IN ('000024','000027','000028') AND brand_id IS NULL;

-- Step 2: 修正 SKU 的 is_inventory_manage = 0（品类管理商品不需要库存管理）
UPDATE merchant_product_sku s
JOIN merchant_product p ON p.id = s.product_id
SET s.is_inventory_manage = 0
WHERE p.product_code IN (
  '000007','000008','000009','000010','000011','000012',
  '000013','000014','000015','000016','000017','000018',
  '000019','000020','000021','000022','000023','000024',
  '000025','000026','000027','000028'
) AND s.is_inventory_manage = 1;

-- Step 3: 补全绑定关系的结算方式
UPDATE merchant_product_contract mpc
JOIN merchant_product mp ON mpc.product_id = mp.id
SET mpc.settlement_method = 'RENT'
WHERE mp.product_code IN (
  '000007','000008','000009','000010','000011','000012',
  '000013','000014','000015','000016','000017','000018',
  '000019','000020','000021','000022','000023','000024',
  '000025','000026','000027','000028'
)
AND (mpc.settlement_method IS NULL OR mpc.settlement_method = '');
