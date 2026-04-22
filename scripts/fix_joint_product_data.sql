-- ================================================================
-- 修复联营商品数据
-- 问题: 1.product_type=NORMAL → 应为 JOINT
--       2.商品名是单品(T恤/精华液) → 应为品牌+品类维度
--       3.category_id 为空 → 需关联 base_business_type
--       4.联营品类不需要 barcode/specification/origin/sku 等进销存字段
--
-- 混合方案:
--   合同1 迅销(UNIQLO)   → 1个商品 "UNIQLO全品类"   (单扣率15%)
--   合同2 丝芙兰(Sephora) → 2个商品 "SEPHORA美妆""SEPHORA护肤" (不同扣率)
--   合同3 华为            → 2个商品 "华为数码产品""华为配件" (不同扣率)
--   合同4 呷哺呷哺        → 1个商品 "呷哺呷哺餐饮"   (单扣率20%)
-- ================================================================

-- ========== 1. 先清理关联数据: SKU + 商品合同关联 ==========
DELETE FROM merchant_product_sku WHERE product_id IN (
  SELECT id FROM merchant_product WHERE contract_id IN (
    SELECT id FROM joint_contract
  )
);

DELETE FROM merchant_product_contract WHERE contract_id IN (
  SELECT id FROM joint_contract
);

-- ========== 2. 删除旧商品 ==========
DELETE FROM merchant_product WHERE contract_id IN (
  SELECT id FROM joint_contract
);

-- ========== 3. 重新插入正确的联营商品 ==========

-- 合同1 迅销(UNIQLO): 1个商品, 单扣率15%, 服装品类
INSERT INTO merchant_product
  (id, product_code, product_name, full_name, pinyin_code, merchant_id, contract_id,
   commission_rate, category_id, product_type, is_default, status, create_by, create_time, update_time, deleted)
VALUES
(4000000000000000001, '000001', 'UNIQLO全品类', 'UNIQLO全品类',
 'UNIQLOQPL', 1895100001000000001, 3000000000000000001,
 0.1500, 101, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0);

-- 合同2 丝芙兰(Sephora): 2个商品, 不同扣率, 美妆品类
INSERT INTO merchant_product
  (id, product_code, product_name, full_name, pinyin_code, merchant_id, contract_id,
   commission_rate, category_id, product_type, is_default, status, create_by, create_time, update_time, deleted)
VALUES
(4000000000000000002, '000002', 'SEPHORA美妆', 'SEPHORA美妆',
 'SEPHORAMZ', 1895100001000000002, 3000000000000000002,
 0.1800, 102, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0),
(4000000000000000003, '000003', 'SEPHORA护肤', 'SEPHORA护肤',
 'SEPHORAHF', 1895100001000000002, 3000000000000000002,
 0.1500, 102, 'JOINT', 0, 1, 'admin', NOW(), NOW(), 0);

-- 合同3 华为: 2个商品, 不同扣率, 数码品类
INSERT INTO merchant_product
  (id, product_code, product_name, full_name, pinyin_code, merchant_id, contract_id,
   commission_rate, category_id, product_type, is_default, status, create_by, create_time, update_time, deleted)
VALUES
(4000000000000000004, '000004', '华为数码产品', '华为数码产品',
 'HWSMCP', 1895100001000000003, 3000000000000000003,
 0.1200, 104, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0),
(4000000000000000005, '000005', '华为配件', '华为配件',
 'HWPJ', 1895100001000000003, 3000000000000000003,
 0.1500, 104, 'JOINT', 0, 1, 'admin', NOW(), NOW(), 0);

-- 合同4 呷哺呷哺: 1个商品, 单扣率20%, 中餐品类
INSERT INTO merchant_product
  (id, product_code, product_name, full_name, pinyin_code, merchant_id, contract_id,
   commission_rate, category_id, product_type, is_default, status, create_by, create_time, update_time, deleted)
VALUES
(4000000000000000006, '000006', '呷哺呷哺餐饮', '呷哺呷哺餐饮',
 'XPXPCY', 1895100001000000004, 3000000000000000004,
 0.2000, 201, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0);

-- ========== 4. 重新插入商品-合同关联 ==========
INSERT INTO merchant_product_contract
  (id, product_id, contract_id, merchant_id, commission_rate, settlement_method, is_default, status, create_by, create_time, update_time, deleted)
VALUES
-- 合同1 迅销: 1个商品
(4100000000000000001, 4000000000000000001, 3000000000000000001, 1895100001000000001, 0.1500, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0),
-- 合同2 丝芙兰: 2个商品
(4100000000000000002, 4000000000000000002, 3000000000000000002, 1895100001000000002, 0.1800, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0),
(4100000000000000003, 4000000000000000003, 3000000000000000002, 1895100001000000002, 0.1500, 'JOINT', 0, 1, 'admin', NOW(), NOW(), 0),
-- 合同3 华为: 2个商品
(4100000000000000004, 4000000000000000004, 3000000000000000003, 1895100001000000003, 0.1200, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0),
(4100000000000000005, 4000000000000000005, 3000000000000000003, 1895100001000000003, 0.1500, 'JOINT', 0, 1, 'admin', NOW(), NOW(), 0),
-- 合同4 呷哺呷哺: 1个商品
(4100000000000000006, 4000000000000000006, 3000000000000000004, 1895100001000000004, 0.2000, 'JOINT', 1, 1, 'admin', NOW(), NOW(), 0);

-- ========== 5. 更新编码序列计数器 ==========
INSERT INTO sys_code_sequence (rule_id, sequence_key, current_val, create_time, update_time)
VALUES (2, 'PRODUCT', 6, NOW(), NOW())
ON DUPLICATE KEY UPDATE current_val = 6, update_time = NOW();
