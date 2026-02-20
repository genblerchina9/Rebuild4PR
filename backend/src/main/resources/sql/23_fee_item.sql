-- =============================================
-- 费用项目基础配置表
-- 创建日期: 2026-02-16
-- =============================================

-- 1. 创建费用项目表
DROP TABLE IF EXISTS `base_fee_item`;
CREATE TABLE `base_fee_item` (
    `id` BIGINT NOT NULL COMMENT '费用项目ID',
    `item_code` VARCHAR(32) COMMENT '费用编码',
    `item_name` VARCHAR(50) NOT NULL COMMENT '费用名称',
    `item_category` VARCHAR(32) COMMENT '费用类别',
    `calc_type` VARCHAR(32) NOT NULL COMMENT '计费方式（FIXED-固定金额，PER_AREA-按面积，PERCENT-按比例）',
    `default_value` DECIMAL(12,2) COMMENT '默认值',
    `unit` VARCHAR(20) COMMENT '单位',
    `is_system` TINYINT DEFAULT 0 COMMENT '是否系统内置（0否 1是）',
    `auto_create` TINYINT DEFAULT 0 COMMENT '是否自动创建到合同（0否 1是）',
    `sort_order` INT DEFAULT 0 COMMENT '显示顺序',
    `status` TINYINT DEFAULT 1 COMMENT '状态（0停用 1正常）',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志（0未删除 1已删除）',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_item_code` (`item_code`),
    KEY `idx_item_category` (`item_category`),
    KEY `idx_status` (`status`),
    KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='费用项目基础配置表';

-- 2. 插入预置费用项目数据
INSERT INTO `base_fee_item` (`id`, `item_code`, `item_name`, `item_category`, `calc_type`, `default_value`, `unit`, `is_system`, `auto_create`, `sort_order`, `status`, `deleted`, `create_by`, `create_time`, `remark`) VALUES
(23001, 'RENT', '租金', 'RENTAL', 'PER_AREA', NULL, '元/㎡/月', 1, 1, 1, 1, 0, 'system', NOW(), '商铺租金，按面积计算'),
(23002, 'PROPERTY_FEE', '物业管理费', 'PROPERTY', 'PER_AREA', NULL, '元/㎡/月', 1, 1, 2, 1, 0, 'system', NOW(), '物业管理费用'),
(23003, 'PROMOTION_FEE', '推广费', 'MARKETING', 'PERCENT', 0.05, '%', 1, 0, 3, 1, 0, 'system', NOW(), '营销推广费用，按营业额比例'),
(23004, 'DEPOSIT', '履约保证金', 'DEPOSIT', 'FIXED', NULL, '元', 1, 0, 4, 1, 0, 'system', NOW(), '合同履约保证金'),
(23005, 'UTILITY_DEPOSIT', '水电押金', 'DEPOSIT', 'FIXED', NULL, '元', 1, 0, 5, 1, 0, 'system', NOW(), '水电费押金'),
(23006, 'DECORATION_DEPOSIT', '装修押金', 'DEPOSIT', 'FIXED', NULL, '元', 1, 0, 6, 1, 0, 'system', NOW(), '装修期间押金'),
(23007, 'AIRCON_FEE', '空调费', 'UTILITY', 'PER_AREA', NULL, '元/㎡/月', 1, 0, 7, 1, 0, 'system', NOW(), '中央空调使用费'),
(23008, 'WATER_FEE', '水费', 'UTILITY', 'FIXED', NULL, '元', 1, 0, 8, 1, 0, 'system', NOW(), '水费按实际用量计算'),
(23009, 'ELEC_FEE', '电费', 'UTILITY', 'FIXED', NULL, '元', 1, 0, 9, 1, 0, 'system', NOW(), '电费按实际用量计算'),
(23010, 'PARKING_FEE', '停车位费', 'OTHER', 'FIXED', NULL, '元/月', 1, 0, 10, 1, 0, 'system', NOW(), '停车位月租'),
(23011, 'AD_FEE', '广告位费', 'MARKETING', 'FIXED', NULL, '元/月', 0, 0, 11, 1, 0, 'system', NOW(), '广告位租赁费用'),
(23012, 'TEMP_STORE_FEE', '临时仓库费', 'OTHER', 'FIXED', NULL, '元/月', 0, 0, 12, 1, 0, 'system', NOW(), '临时仓库使用费');

-- 3. 添加菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES (2070, '费用项目管理', 1, 10, 'feeItem', 'system/feeItem/index', NULL, 1, 0, 'C', 1, 1, 'base:feeItem:list', 'currency', 'admin', NOW(), '', NULL, '费用项目基础配置菜单', 0);

-- 4. 添加按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2071, '费用项目查询', 2070, 1, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:feeItem:query', '#', 'admin', NOW(), '', NULL, '', 0),
(2072, '费用项目新增', 2070, 2, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:feeItem:add', '#', 'admin', NOW(), '', NULL, '', 0),
(2073, '费用项目修改', 2070, 3, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:feeItem:edit', '#', 'admin', NOW(), '', NULL, '', 0),
(2074, '费用项目删除', 2070, 4, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:feeItem:delete', '#', 'admin', NOW(), '', NULL, '', 0);
