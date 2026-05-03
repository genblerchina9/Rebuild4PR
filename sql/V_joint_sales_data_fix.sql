-- ============================================================
-- 修复联营销售数据：business_type + 商品明细行
-- 日期: 2026-05-02
-- ============================================================

-- T1: 修正联营合同销售报告的 business_type
UPDATE merchant_sales_report
SET business_type = 'JOINT'
WHERE contract_id IN (SELECT id FROM joint_contract)
  AND (business_type IS NULL OR business_type = 'RENTAL');

-- T2: 为已有销售报告生成商品明细行
-- ID 使用 8开头 + RAND(12位)，确保在 BIGINT 范围内

-- ========== 合同1 (UNIQLO全品类, 1个商品, 100%) ==========
INSERT INTO merchant_sales_item (id, org_id, report_id, product_id, product_name, sku_code, unit_price, quantity, discount_rate, discount_amount, subtotal, row_no, sales_type, create_time)
SELECT
  FLOOR(8000000000000000000 + RAND() * 999999999999),
  (SELECT org_id FROM merchant_sales_report r2 WHERE r2.id = r.id),
  r.id,
  4000000000000000001,
  'UNIQLO全品类',
  '000001',
  r.total_amount,
  1,
  100.00,
  0.00,
  r.total_amount,
  1,
  'OFFLINE',
  NOW()
FROM merchant_sales_report r
WHERE r.contract_id = 3000000000000000001
  AND NOT EXISTS (
    SELECT 1 FROM merchant_sales_item msi WHERE msi.report_id = r.id
  );

-- ========== 合同2 (SEPHORA, 2个商品, 60%/40%) ==========

-- 商品1: SEPHORA彩妆 60%
INSERT INTO merchant_sales_item (id, org_id, report_id, product_id, product_name, sku_code, unit_price, quantity, discount_rate, discount_amount, subtotal, row_no, sales_type, create_time)
SELECT
  FLOOR(8001000000000000000 + RAND() * 999999999999),
  (SELECT org_id FROM merchant_sales_report r2 WHERE r2.id = r.id),
  r.id,
  4000000000000000002,
  'SEPHORA彩妆',
  '000002',
  ROUND(r.total_amount * 0.6, 2),
  1,
  100.00,
  0.00,
  ROUND(r.total_amount * 0.6, 2),
  1,
  'OFFLINE',
  NOW()
FROM merchant_sales_report r
WHERE r.contract_id = 3000000000000000002
  AND NOT EXISTS (
    SELECT 1 FROM merchant_sales_item msi WHERE msi.report_id = r.id AND msi.product_id = 4000000000000000002
  );

-- 商品2: SEPHORA护肤 40%
INSERT INTO merchant_sales_item (id, org_id, report_id, product_id, product_name, sku_code, unit_price, quantity, discount_rate, discount_amount, subtotal, row_no, sales_type, create_time)
SELECT
  FLOOR(8002000000000000000 + RAND() * 999999999999),
  (SELECT org_id FROM merchant_sales_report r2 WHERE r2.id = r.id),
  r.id,
  4000000000000000003,
  'SEPHORA护肤',
  '000003',
  ROUND(r.total_amount * 0.4, 2),
  1,
  100.00,
  0.00,
  ROUND(r.total_amount * 0.4, 2),
  2,
  'OFFLINE',
  NOW()
FROM merchant_sales_report r
WHERE r.contract_id = 3000000000000000002
  AND NOT EXISTS (
    SELECT 1 FROM merchant_sales_item msi WHERE msi.report_id = r.id AND msi.product_id = 4000000000000000003
  );

-- ========== 合同3 (华为, 2个商品, 55%/45%) ==========

-- 商品1: 华为数码产品 55%
INSERT INTO merchant_sales_item (id, org_id, report_id, product_id, product_name, sku_code, unit_price, quantity, discount_rate, discount_amount, subtotal, row_no, sales_type, create_time)
SELECT
  FLOOR(8003000000000000000 + RAND() * 999999999999),
  (SELECT org_id FROM merchant_sales_report r2 WHERE r2.id = r.id),
  r.id,
  4000000000000000004,
  '华为数码产品',
  '000004',
  ROUND(r.total_amount * 0.55, 2),
  1,
  100.00,
  0.00,
  ROUND(r.total_amount * 0.55, 2),
  1,
  'OFFLINE',
  NOW()
FROM merchant_sales_report r
WHERE r.contract_id = 3000000000000000003
  AND NOT EXISTS (
    SELECT 1 FROM merchant_sales_item msi WHERE msi.report_id = r.id AND msi.product_id = 4000000000000000004
  );

-- 商品2: 华为穿戴 45%
INSERT INTO merchant_sales_item (id, org_id, report_id, product_id, product_name, sku_code, unit_price, quantity, discount_rate, discount_amount, subtotal, row_no, sales_type, create_time)
SELECT
  FLOOR(8004000000000000000 + RAND() * 999999999999),
  (SELECT org_id FROM merchant_sales_report r2 WHERE r2.id = r.id),
  r.id,
  4000000000000000005,
  '华为穿戴',
  '000005',
  ROUND(r.total_amount * 0.45, 2),
  1,
  100.00,
  0.00,
  ROUND(r.total_amount * 0.45, 2),
  2,
  'OFFLINE',
  NOW()
FROM merchant_sales_report r
WHERE r.contract_id = 3000000000000000003
  AND NOT EXISTS (
    SELECT 1 FROM merchant_sales_item msi WHERE msi.report_id = r.id AND msi.product_id = 4000000000000000005
  );

-- T3: 清除旧的结算单及其明细，以便重新生成
DELETE FROM joint_settlement_fee WHERE settlement_id IN (SELECT id FROM joint_settlement);
DELETE FROM joint_settlement_item WHERE settlement_id IN (SELECT id FROM joint_settlement);
DELETE FROM joint_settlement;
