USE mall_manage_system;

-- 为sys_menu表添加缺失的deleted字段
ALTER TABLE `sys_menu`
ADD COLUMN `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除';

-- 确保所有现有菜单记录的deleted字段都设为0（未删除）
UPDATE `sys_menu` SET `deleted` = 0 WHERE `deleted` IS NULL;

-- 为deleted字段添加索引以提高查询性能
ALTER TABLE `sys_menu` ADD INDEX `idx_deleted` (`deleted`);

COMMIT;