USE mall_manage_system;

-- ----------------------------
-- 资产可视化相关更新
-- 为各资产表添加position字段支持可视化坐标
-- ----------------------------

-- 修改asset_shop表的position字段类型以支持JSON存储
-- position字段用于存储可视化坐标信息 {x, y, width, height}
ALTER TABLE `asset_shop` MODIFY COLUMN `position` TEXT DEFAULT NULL COMMENT '位置坐标信息(JSON格式：{x,y,width,height})';

-- 为asset_shared_space表添加position字段
ALTER TABLE `asset_shared_space` ADD COLUMN `position` TEXT DEFAULT NULL COMMENT '位置坐标信息(JSON格式：{x,y,width,height})' AFTER `usage_restrictions`;

-- 为asset_warehouse表添加position字段
ALTER TABLE `asset_warehouse` ADD COLUMN `position` TEXT DEFAULT NULL COMMENT '位置坐标信息(JSON格式：{x,y,width,height})' AFTER `monthly_fee_per_sqm`;

-- 修改asset_advertising表的position字段类型
ALTER TABLE `asset_advertising` MODIFY COLUMN `position` TEXT DEFAULT NULL COMMENT '位置坐标信息(JSON格式：{x,y,width,height})';

-- ----------------------------
-- 添加资产管理相关的权限数据
-- ----------------------------

-- 广告位权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(3010, '广告位管理', 3000, 2, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:advertising:list', '', 'admin', NOW(), '', NULL, '广告位管理权限', 0),
(3011, '广告位新增', 3010, 1, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:advertising:create', '', 'admin', NOW(), '', NULL, '广告位新增权限', 0),
(3012, '广告位修改', 3010, 2, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:advertising:update', '', 'admin', NOW(), '', NULL, '广告位修改权限', 0),
(3013, '广告位删除', 3010, 3, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:advertising:delete', '', 'admin', NOW(), '', NULL, '广告位删除权限', 0),
(3014, '广告位查询', 3010, 4, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:advertising:query', '', 'admin', NOW(), '', NULL, '广告位查询权限', 0)
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`);

-- 共享空间权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(3020, '共享空间管理', 3000, 3, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:sharedspace:list', '', 'admin', NOW(), '', NULL, '共享空间管理权限', 0),
(3021, '共享空间新增', 3020, 1, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:sharedspace:create', '', 'admin', NOW(), '', NULL, '共享空间新增权限', 0),
(3022, '共享空间修改', 3020, 2, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:sharedspace:update', '', 'admin', NOW(), '', NULL, '共享空间修改权限', 0),
(3023, '共享空间删除', 3020, 3, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:sharedspace:delete', '', 'admin', NOW(), '', NULL, '共享空间删除权限', 0),
(3024, '共享空间查询', 3020, 4, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:sharedspace:query', '', 'admin', NOW(), '', NULL, '共享空间查询权限', 0)
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`);

-- 仓库权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(3030, '仓库管理', 3000, 4, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:warehouse:list', '', 'admin', NOW(), '', NULL, '仓库管理权限', 0),
(3031, '仓库新增', 3030, 1, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:warehouse:create', '', 'admin', NOW(), '', NULL, '仓库新增权限', 0),
(3032, '仓库修改', 3030, 2, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:warehouse:update', '', 'admin', NOW(), '', NULL, '仓库修改权限', 0),
(3033, '仓库删除', 3030, 3, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:warehouse:delete', '', 'admin', NOW(), '', NULL, '仓库删除权限', 0),
(3034, '仓库查询', 3030, 4, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:warehouse:query', '', 'admin', NOW(), '', NULL, '仓库查询权限', 0)
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`);

-- 可视化权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(3040, '资产可视化', 3000, 5, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:visualization:list', '', 'admin', NOW(), '', NULL, '资产可视化权限', 0),
(3041, '可视化更新', 3040, 1, '', '', NULL, 1, 0, 'F', '0', '0', 'asset:visualization:update', '', 'admin', NOW(), '', NULL, '可视化更新权限', 0)
ON DUPLICATE KEY UPDATE `menu_name` = VALUES(`menu_name`);

-- 为管理员角色添加新权限
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, `id` FROM `sys_menu` WHERE `id` BETWEEN 3010 AND 3041
ON DUPLICATE KEY UPDATE `role_id` = VALUES(`role_id`);
