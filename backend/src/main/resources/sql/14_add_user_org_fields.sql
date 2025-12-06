-- ===================================
-- 为sys_user表添加组织相关字段
-- ===================================

-- 添加组织相关字段（如果不存在）
ALTER TABLE `sys_user`
ADD COLUMN IF NOT EXISTS `org_id` BIGINT COMMENT '所属组织ID' AFTER `dept_id`,
ADD COLUMN IF NOT EXISTS `org_path` VARCHAR(500) COMMENT '用户组织路径' AFTER `org_id`,
ADD COLUMN IF NOT EXISTS `org_level` INT COMMENT '用户组织层级' AFTER `org_path`;

-- 为现有用户设置默认组织信息
UPDATE `sys_user` SET
    `org_id` = 1,  -- 设置为总公司
    `org_path` = '/1/',
    `org_level` = 1
WHERE `org_id` IS NULL OR `org_id` = 0;

-- 为admin用户设置所有组织权限的默认值
UPDATE `sys_user` SET
    `org_id` = 1,
    `org_path` = '/1/',
    `org_level` = 1
WHERE `username` = 'admin';