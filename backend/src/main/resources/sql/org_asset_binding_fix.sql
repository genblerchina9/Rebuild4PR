-- ============================================================
-- 组织-资产绑定关系修复：历史数据补填 primary_dept_id
-- 执行前请备份相关表数据
-- ============================================================

-- 1. 楼层：通过 building_id 关联建筑物继承组织
UPDATE asset_floor f
  JOIN asset_building b ON f.building_id = b.id
  SET f.primary_dept_id = b.primary_dept_id
  WHERE f.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 2. 铺位：通过 floor -> building 关联链继承组织
UPDATE asset_shop s
  JOIN asset_floor f ON s.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET s.primary_dept_id = b.primary_dept_id
  WHERE s.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 3. 广告位：通过 floor -> building 关联链继承组织
UPDATE asset_advertising a
  JOIN asset_floor f ON a.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET a.primary_dept_id = b.primary_dept_id
  WHERE a.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 4. 共享空间：通过 floor -> building 关联链继承组织
UPDATE asset_shared_space ss
  JOIN asset_floor f ON ss.floor_id = f.id
  JOIN asset_building b ON f.building_id = b.id
  SET ss.primary_dept_id = b.primary_dept_id
  WHERE ss.primary_dept_id IS NULL
    AND b.primary_dept_id IS NOT NULL;

-- 验证查询：检查是否还有未绑定组织的子资产
SELECT 'asset_floor' AS table_name, COUNT(*) AS unbound_count
  FROM asset_floor WHERE primary_dept_id IS NULL
UNION ALL
SELECT 'asset_shop', COUNT(*)
  FROM asset_shop WHERE primary_dept_id IS NULL
UNION ALL
SELECT 'asset_advertising', COUNT(*)
  FROM asset_advertising WHERE primary_dept_id IS NULL
UNION ALL
SELECT 'asset_shared_space', COUNT(*)
  FROM asset_shared_space WHERE primary_dept_id IS NULL;
