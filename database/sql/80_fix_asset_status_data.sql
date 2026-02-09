-- ============================================================
-- 80_fix_asset_status_data.sql
-- 修复资源状态数据：无 CONVERTED 意向的铺位不应为 RENTED
-- ============================================================

-- 1. 将 status='RENTED' 但无 CONVERTED 意向的铺位改为 AVAILABLE
UPDATE asset_shop
SET status = 'AVAILABLE',
    update_time = NOW()
WHERE status = 'RENTED'
  AND id NOT IN (
    SELECT DISTINCT asset_id
    FROM merchant_intention
    WHERE intention_status = 'CONVERTED'
      AND deleted = 0
  );

-- 2. 回填 policy_id：对于 merchant_policy 中有 asset_id 匹配的记录，回填到 asset_shop
UPDATE asset_shop a
INNER JOIN merchant_policy p ON p.asset_id = a.id AND p.deleted = 0
SET a.policy_id = p.id,
    a.update_time = NOW()
WHERE a.policy_id IS NULL;

-- 验证查询
-- SELECT status, COUNT(*) AS cnt FROM asset_shop WHERE deleted = 0 GROUP BY status;
