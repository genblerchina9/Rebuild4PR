-- 招商意向 org_id 字段补齐
-- 从 asset_shop 继承所属组织ID（通过 intention 的 asset_id 关联 shop 的 id）

-- 1. 添加字段（如果尚未执行）
-- ALTER TABLE merchant_intention ADD COLUMN org_id BIGINT COMMENT '所属组织ID' AFTER asset_id;

-- 2. 通过铺位资产回填 org_id
UPDATE merchant_intention mi
INNER JOIN asset_shop s ON mi.asset_id = s.id AND mi.asset_type = 'SHOP'
SET mi.org_id = s.primary_dept_id
WHERE mi.org_id IS NULL AND s.primary_dept_id IS NOT NULL;

-- 3. 通过楼层间接回填（针对非SHOP类型资产）
UPDATE merchant_intention mi
INNER JOIN asset_floor f ON mi.asset_id = f.id AND mi.asset_type = 'FLOOR'
INNER JOIN asset_building b ON f.building_id = b.id
SET mi.org_id = b.primary_dept_id
WHERE mi.org_id IS NULL AND b.primary_dept_id IS NOT NULL;

-- 4. 通过建筑物回填（针对 BUILDING 类型资产）
UPDATE merchant_intention mi
INNER JOIN asset_building b ON mi.asset_id = b.id AND mi.asset_type = 'BUILDING'
SET mi.org_id = b.primary_dept_id
WHERE mi.org_id IS NULL AND b.primary_dept_id IS NOT NULL;
