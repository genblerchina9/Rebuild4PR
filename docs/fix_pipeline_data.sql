-- ================================================================
-- 【批量修复SQL】招商流程全量数据一致性修复
-- 执行环境: mall_manage_system_test
-- 日期: 2026-04-17
-- ================================================================
-- 修复内容:
--   类型A: 6个RENTED但无合同铺位 → 改回AVAILABLE
--   类型B: 16个有合同无意向铺位 → 补CONVERTED意向(INSERT...SELECT)
--   类型C: 21个有合同无正式落位 → 补PRIMARY正式落位(INSERT...SELECT)
--   类型D: 5个AVAILABLE有落位 → 清理落位
-- ================================================================

-- ========================================
-- 类型A: RENTED 但无合同/意向 → 改回 AVAILABLE
-- ========================================
UPDATE asset_shop SET status = 'AVAILABLE'
WHERE id IN (
  2043859058021556225,  -- BJ001BLD01F12SP0002
  2043859060085153793,  -- BJ001BLD01F12SP0003
  2043859074651971585,  -- BJ001BLD01F12SP0010
  2043862786015420417,  -- BJ001BLD01F13SP0001
  2043862805942558721,  -- BJ001BLD01F13SP0010
  2042516355225513986   -- SP1775808817807
);

-- ========================================
-- 类型B: 有合同但无意向 → 补 CONVERTED 意向
-- 使用 INSERT...SELECT 自动从合同拉取商户/品牌信息
-- ========================================
INSERT INTO merchant_intention (
  id, intention_no, asset_id, asset_name, asset_type, org_id,
  merchant_id, merchant_name, brand_id, brand_name,
  intention_status, intention_date,
  proposed_rent, proposed_area,
  proposed_start_date, proposed_end_date,
  rent_free_period, deposit_amount, payment_method,
  deleted, create_time, update_time
)
SELECT
  9200000000000000000 + ROW_NUMBER() OVER (ORDER BY mc.id),
  CONCAT('YG202604', LPAD(22 + ROW_NUMBER() OVER (ORDER BY mc.id) - 1, 4, '0')),
  mc.asset_id,
  COALESCE(s.shop_name, ''),
  'SHOP',
  1001,
  mc.merchant_id,
  COALESCE(mi.merchant_name, ''),
  mc.brand_id,
  COALESCE(mb.brand_name, ''),
  'CONVERTED',
  DATE_SUB(mc.contract_start, INTERVAL 15 DAY),
  mc.standard_rent,
  COALESCE(s.area, 80),
  mc.contract_start,
  mc.contract_end,
  30,
  mc.deposit_amount,
  COALESCE(mc.payment_method, 'MONTHLY'),
  0, NOW(), NOW()
FROM merchant_contract mc
LEFT JOIN asset_shop s ON mc.asset_id = s.id
LEFT JOIN merchant_info mi ON mc.merchant_id = mi.id
LEFT JOIN merchant_brand mb ON mc.brand_id = mb.id
WHERE mc.deleted = 0
  AND mc.contract_status IN ('ACTIVE','PENDING')
  AND NOT EXISTS (
    SELECT 1 FROM merchant_intention i
    WHERE i.asset_id = mc.asset_id
      AND i.deleted = 0
      AND i.intention_status IN ('ACTIVE','CONVERTED')
  )
ORDER BY mc.id;

-- ========================================
-- 类型C: 有合同但无正式落位 → 补 PRIMARY 正式落位
-- ========================================
INSERT INTO merchant_placement (
  id, shop_id, brand_id, merchant_id, business_type_id,
  placement_type, priority, proposed_rent,
  rent_calculation, status, is_formal, intention_id,
  deleted, create_time, update_time
)
SELECT
  2050000000000000000 + ROW_NUMBER() OVER (ORDER BY mc.id),
  mc.asset_id,
  mc.brand_id,
  mc.merchant_id,
  NULL,
  'PRIMARY',
  1,
  mc.standard_rent,
  COALESCE(mc.rent_calculation, 'FIXED'),
  'PLACED',
  1,
  (SELECT i.id FROM merchant_intention i
   WHERE i.asset_id = mc.asset_id AND i.deleted = 0
     AND i.intention_status = 'CONVERTED'
   LIMIT 1),
  0, NOW(), NOW()
FROM merchant_contract mc
WHERE mc.deleted = 0
  AND mc.contract_status IN ('ACTIVE','PENDING')
  AND NOT EXISTS (
    SELECT 1 FROM merchant_placement p
    WHERE p.shop_id = mc.asset_id
      AND p.deleted = 0
      AND p.is_formal = 1
      AND p.status != 'CANCELLED'
  )
ORDER BY mc.id;

-- ========================================
-- 类型D: AVAILABLE 但有落位 → 清理落位(软删除)
-- ========================================
UPDATE merchant_placement SET deleted = 1
WHERE id IN (
  2044292081737224193,  -- BJ001BLD01F11SP0009
  2044291929882447874,  -- BJ001BLD01F11SP0011
  2044273119569862658,  -- BJ001BLD01F11SP0013
  2044273277078560769,  -- BJ001BLD01F11SP0014
  2044273364429135873   -- BJ001BLD01F11SP0015
);
