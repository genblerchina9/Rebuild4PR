-- 车位表结构升级（支持可视化画布）
-- 添加 floor_id 列（关联楼层，与其他资产类型保持一致）
ALTER TABLE asset_parking ADD COLUMN floor_id bigint DEFAULT NULL COMMENT '楼层ID' AFTER building_id;

-- 添加 parking_name 列（名称字段）
ALTER TABLE asset_parking ADD COLUMN parking_name varchar(100) DEFAULT NULL COMMENT '车位名称' AFTER parking_code;

-- 扩大 position 字段长度（存储JSON坐标数据）
ALTER TABLE asset_parking MODIFY COLUMN position varchar(500) DEFAULT NULL COMMENT '位置描述（JSON格式，包含坐标信息）';

-- 删除旧的唯一索引（不兼容逻辑删除）
ALTER TABLE asset_parking DROP INDEX uk_parking_code;

-- 添加兼容逻辑删除的唯一索引
ALTER TABLE asset_parking ADD UNIQUE INDEX uk_parking_code_deleted (parking_code, deleted);

-- 添加楼层ID索引
ALTER TABLE asset_parking ADD INDEX idx_floor_id (floor_id);
