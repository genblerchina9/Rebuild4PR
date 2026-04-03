-- 铺位表增加管理部门字段
ALTER TABLE `asset_shop` ADD COLUMN `dept_id` bigint DEFAULT NULL COMMENT '管理部门ID' AFTER `floor_id`;
ALTER TABLE `asset_shop` ADD KEY `idx_dept_id` (`dept_id`);
