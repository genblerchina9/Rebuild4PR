-- ================================================================
-- 补充联营商品的关联数据：品牌 + SKU + 修正商品类型 + EAN-13条码
-- ================================================================

-- 1. 修正 product_type: JOINT → CATEGORY (联营商品都是品类管理)
UPDATE merchant_product SET product_type = 'CATEGORY' WHERE product_type = 'JOINT';

-- 2. 补充品牌ID
UPDATE merchant_product SET brand_id = 1895000000000000001 WHERE id = 4000000000000000001;
UPDATE merchant_product SET brand_id = 1895000000000000002 WHERE id IN (4000000000000000002, 4000000000000000003);
UPDATE merchant_product SET brand_id = 1895000000000000003 WHERE id IN (4000000000000000004, 4000000000000000005);
UPDATE merchant_product SET brand_id = 1895000000000000004 WHERE id = 4000000000000000006;

-- 3. 补充EAN-13条码 (690开头，13位国标码)
-- EAN-13校验位算法: 奇数位之和 + 偶数位之和×3，取个位后用10减
-- 6901234000001 => 校验位: (6+0+2+4+0+0+1) + (9+1+3+0+0+0)×3 = 13+39=52 => 10-2=8 => 69012340000018
-- 6901234000002 => 校验位: (6+0+2+4+0+0+2) + (9+1+3+0+0+0)×3 = 14+39=53 => 10-3=7 => 69012340000027
-- 6901234000003 => 校验位: (6+0+2+4+0+0+3) + (9+1+3+0+0+0)×3 = 15+39=54 => 10-4=6 => 69012340000036
-- 6901234000004 => 校验位: (6+0+2+4+0+0+4) + (9+1+3+0+0+0)×3 = 16+39=55 => 10-5=5 => 69012340000045
-- 6901234000005 => 校验位: (6+0+2+4+0+0+5) + (9+1+3+0+0+0)×3 = 17+39=56 => 10-6=4 => 69012340000054
-- 6901234000006 => 校验位: (6+0+2+4+0+0+6) + (9+1+3+0+0+0)×3 = 18+39=57 => 10-7=3 => 69012340000063
UPDATE merchant_product SET barcode = '69012340000018', barcode_type = 'EAN13' WHERE id = 4000000000000000001;
UPDATE merchant_product SET barcode = '69012340000027', barcode_type = 'EAN13' WHERE id = 4000000000000000002;
UPDATE merchant_product SET barcode = '69012340000036', barcode_type = 'EAN13' WHERE id = 4000000000000000003;
UPDATE merchant_product SET barcode = '69012340000045', barcode_type = 'EAN13' WHERE id = 4000000000000000004;
UPDATE merchant_product SET barcode = '69012340000054', barcode_type = 'EAN13' WHERE id = 4000000000000000005;
UPDATE merchant_product SET barcode = '69012340000063', barcode_type = 'EAN13' WHERE id = 4000000000000000006;

-- 4. 修复SKU: 编码为商品编码+3位序号, 品类商品is_inventory_manage=0
DELETE FROM merchant_product_sku WHERE product_id IN (SELECT id FROM merchant_product);

INSERT INTO merchant_product_sku (id, product_id, sku_code, sku_name, sku_barcode, is_default, is_inventory_manage, status, create_by, create_time, update_time) VALUES
(4200000000000000001, 4000000000000000001, '000001001', 'UNIQLO全品类', '69012340000018', 1, 0, 1, 'admin', NOW(), NOW()),
(4200000000000000002, 4000000000000000002, '000002001', 'SEPHORA美妆', '69012340000027', 1, 0, 1, 'admin', NOW(), NOW()),
(4200000000000000003, 4000000000000000003, '000003001', 'SEPHORA护肤', '69012340000036', 1, 0, 1, 'admin', NOW(), NOW()),
(4200000000000000004, 4000000000000000004, '000004001', '华为数码产品', '69012340000045', 1, 0, 1, 'admin', NOW(), NOW()),
(4200000000000000005, 4000000000000000005, '000005001', '华为配件', '69012340000054', 1, 0, 1, 'admin', NOW(), NOW()),
(4200000000000000006, 4000000000000000006, '000006001', '呷哺呷哺餐饮', '69012340000063', 1, 0, 1, 'admin', NOW(), NOW());
