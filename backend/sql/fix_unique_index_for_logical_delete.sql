-- =====================================================
-- 修复唯一索引以兼容逻辑删除
-- 问题：原唯一索引只包含 code 列，逻辑删除后的记录仍然占用编码
-- 方案：将唯一索引改为 (code, deleted) 联合唯一索引
-- 执行时间：2026-02-10
-- =====================================================

-- 1. asset_floor: 楼层编码唯一索引
ALTER TABLE asset_floor DROP INDEX uk_floor_code;
ALTER TABLE asset_floor ADD UNIQUE INDEX uk_floor_code_deleted (floor_code, deleted);

-- 2. asset_shop: 铺位编码唯一索引
ALTER TABLE asset_shop DROP INDEX uk_shop_code;
ALTER TABLE asset_shop ADD UNIQUE INDEX uk_shop_code_deleted (shop_code, deleted);

-- 3. asset_building: 建筑物编码唯一索引
ALTER TABLE asset_building DROP INDEX uk_building_code;
ALTER TABLE asset_building ADD UNIQUE INDEX uk_building_code_deleted (building_code, deleted);

-- 4. asset_advertising: 广告位编码唯一索引
ALTER TABLE asset_advertising DROP INDEX uk_advertising_code;
ALTER TABLE asset_advertising ADD UNIQUE INDEX uk_advertising_code_deleted (advertising_code, deleted);

-- 5. asset_shared_space: 共享空间编码唯一索引
ALTER TABLE asset_shared_space DROP INDEX uk_space_code;
ALTER TABLE asset_shared_space ADD UNIQUE INDEX uk_space_code_deleted (space_code, deleted);

-- 6. asset_warehouse: 仓库编码唯一索引
ALTER TABLE asset_warehouse DROP INDEX uk_warehouse_code;
ALTER TABLE asset_warehouse ADD UNIQUE INDEX uk_warehouse_code_deleted (warehouse_code, deleted);
