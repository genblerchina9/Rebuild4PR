USE mall_manage_system;

-- ----------------------------
-- 资产管理相关表
-- ----------------------------

-- 建筑物表
DROP TABLE IF EXISTS `asset_building`;
CREATE TABLE `asset_building` (
    `id` bigint NOT NULL COMMENT '建筑物ID',
    `building_name` varchar(100) NOT NULL COMMENT '建筑物名称',
    `building_code` varchar(20) NOT NULL COMMENT '建筑物编码',
    `building_type` varchar(20) DEFAULT 'MALL' COMMENT '建筑物类型（MALL购物中心 OFFICE办公楼 OTHER其他）',
    `total_area` decimal(10,2) DEFAULT 0.00 COMMENT '总面积',
    `floor_count` int DEFAULT 0 COMMENT '楼层数',
    `address` varchar(200) DEFAULT NULL COMMENT '地址',
    `construction_year` int DEFAULT NULL COMMENT '建成年份',
    `structure_type` varchar(50) DEFAULT NULL COMMENT '建筑结构',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_building_code` (`building_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='建筑物表';

-- 楼层表
DROP TABLE IF EXISTS `asset_floor`;
CREATE TABLE `asset_floor` (
    `id` bigint NOT NULL COMMENT '楼层ID',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_name` varchar(50) NOT NULL COMMENT '楼层名称',
    `floor_code` varchar(20) NOT NULL COMMENT '楼层编码',
    `floor_number` int NOT NULL COMMENT '楼层号',
    `total_area` decimal(10,2) DEFAULT 0.00 COMMENT '楼层总面积',
    `rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '可租面积',
    `main_business_type` varchar(50) DEFAULT NULL COMMENT '主要业态',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_floor_code` (`floor_code`),
    KEY `idx_building_id` (`building_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='楼层表';

-- 铺位表
DROP TABLE IF EXISTS `asset_shop`;
CREATE TABLE `asset_shop` (
    `id` bigint NOT NULL COMMENT '铺位ID',
    `shop_code` varchar(30) NOT NULL COMMENT '铺位编码',
    `shop_name` varchar(100) DEFAULT NULL COMMENT '铺位名称',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `shop_type` varchar(20) DEFAULT 'RETAIL' COMMENT '铺位类型（RETAIL零售 FOOD餐饮 ENTERTAINMENT娱乐 SERVICE服务）',
    `area` decimal(10,2) DEFAULT 0.00 COMMENT '面积',
    `rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '可租面积',
    `position` varchar(100) DEFAULT NULL COMMENT '位置描述',
    `business_type_id` bigint DEFAULT NULL COMMENT '业态ID',
    `planned_business` varchar(100) DEFAULT NULL COMMENT '规划业态',
    `min_rent` decimal(10,2) DEFAULT 0.00 COMMENT '最低租金',
    `standard_rent` decimal(10,2) DEFAULT 0.00 COMMENT '标准租金',
    `management_fee` decimal(10,2) DEFAULT 0.00 COMMENT '物业费',
    `status` varchar(20) DEFAULT 'AVAILABLE' COMMENT '状态（AVAILABLE可租 RENTED已租 MAINTENANCE维护中 RESERVED预留）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_shop_code` (`shop_code`),
    KEY `idx_building_id` (`building_id`),
    KEY `idx_floor_id` (`floor_id`),
    KEY `idx_business_type_id` (`business_type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='铺位表';

-- 广告位表
DROP TABLE IF EXISTS `asset_advertising`;
CREATE TABLE `asset_advertising` (
    `id` bigint NOT NULL COMMENT '广告位ID',
    `advertising_code` varchar(30) NOT NULL COMMENT '广告位编码',
    `advertising_name` varchar(100) DEFAULT NULL COMMENT '广告位名称',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_id` bigint DEFAULT NULL COMMENT '楼层ID',
    `position` varchar(200) DEFAULT NULL COMMENT '位置描述',
    `advertising_type` varchar(20) DEFAULT 'INDOOR' COMMENT '广告位类型（INDOOR室内 OUTDOOR室外 ELEVATOR电梯 COMMON_AREA公共区域）',
    `display_type` varchar(20) DEFAULT 'STATIC' COMMENT '展示形式（STATIC动态 DIGITAL数字 LED屏）',
    `width` decimal(8,2) DEFAULT 0.00 COMMENT '宽度（米）',
    `height` decimal(8,2) DEFAULT 0.00 COMMENT '高度（米）',
    `area` decimal(10,2) DEFAULT 0.00 COMMENT '面积',
    `monthly_fee` decimal(10,2) DEFAULT 0.00 COMMENT '月费用',
    `status` varchar(20) DEFAULT 'AVAILABLE' COMMENT '状态（AVAILABLE可租 RENTED已租 MAINTENANCE维护中 RESERVED预留）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_advertising_code` (`advertising_code`),
    KEY `idx_building_id` (`building_id`),
    KEY `idx_floor_id` (`floor_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='广告位表';

-- 共享空间表
DROP TABLE IF EXISTS `asset_shared_space`;
CREATE TABLE `asset_shared_space` (
    `id` bigint NOT NULL COMMENT '共享空间ID',
    `space_code` varchar(30) NOT NULL COMMENT '空间编码',
    `space_name` varchar(100) DEFAULT NULL COMMENT '空间名称',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_id` bigint DEFAULT NULL COMMENT '楼层ID',
    `space_type` varchar(20) DEFAULT 'ACTIVITY' COMMENT '空间类型（ACTIVITY活动区 EXHIBITION展示区 CORRIDOR连廊 OTHER其他）',
    `area` decimal(10,2) DEFAULT 0.00 COMMENT '面积',
    `capacity` int DEFAULT 0 COMMENT '容量（人数）',
    `available_time` varchar(200) DEFAULT NULL COMMENT '可使用时段',
    `usage_restrictions` varchar(500) DEFAULT NULL COMMENT '使用限制',
    `daily_fee` decimal(10,2) DEFAULT 0.00 COMMENT '日费用',
    `status` varchar(20) DEFAULT 'AVAILABLE' COMMENT '状态（AVAILABLE可用 RESERVED已预留 MAINTENANCE维护中）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_space_code` (`space_code`),
    KEY `idx_building_id` (`building_id`),
    KEY `idx_floor_id` (`floor_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='共享空间表';

-- 车位表
DROP TABLE IF EXISTS `asset_parking`;
CREATE TABLE `asset_parking` (
    `id` bigint NOT NULL COMMENT '车位ID',
    `parking_code` varchar(30) NOT NULL COMMENT '车位编码',
    `building_id` bigint DEFAULT NULL COMMENT '建筑物ID',
    `parking_area` varchar(50) DEFAULT NULL COMMENT '停车区域',
    `parking_type` varchar(20) DEFAULT 'NORMAL' COMMENT '车位类型（NORMAL普通 DISABLED无障碍 VIP贵宾 ELECTRIC充电）',
    `floor_number` varchar(10) DEFAULT NULL COMMENT '楼层号',
    `section` varchar(20) DEFAULT NULL COMMENT '区域编号',
    `position` varchar(50) DEFAULT NULL COMMENT '位置描述',
    `monthly_fee` decimal(8,2) DEFAULT 0.00 COMMENT '月租金',
    `status` varchar(20) DEFAULT 'AVAILABLE' COMMENT '状态（AVAILABLE可用 RENTED已租 MAINTENANCE维护中）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_parking_code` (`parking_code`),
    KEY `idx_building_id` (`building_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='车位表';

-- 仓库表
DROP TABLE IF EXISTS `asset_warehouse`;
CREATE TABLE `asset_warehouse` (
    `id` bigint NOT NULL COMMENT '仓库ID',
    `warehouse_code` varchar(30) NOT NULL COMMENT '仓库编码',
    `warehouse_name` varchar(100) DEFAULT NULL COMMENT '仓库名称',
    `building_id` bigint NOT NULL COMMENT '建筑物ID',
    `floor_id` bigint DEFAULT NULL COMMENT '楼层ID',
    `storage_type` varchar(20) DEFAULT 'NORMAL' COMMENT '存储类型（NORMAL常温 REFRIGERATED冷藏 FROZEN冷冻）',
    `total_area` decimal(10,2) DEFAULT 0.00 COMMENT '总面积',
    `rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '可租面积',
    `height` decimal(5,2) DEFAULT 0.00 COMMENT '层高',
    `load_capacity` decimal(10,2) DEFAULT 0.00 COMMENT '载重（吨）',
    `has_ventilation` tinyint DEFAULT 0 COMMENT '是否有通风（0否 1是）',
    `has_fire_protection` tinyint DEFAULT 1 COMMENT '是否有消防设施（0否 1是）',
    `monthly_fee_per_sqm` decimal(8,2) DEFAULT 0.00 COMMENT '每平米月租金',
    `status` varchar(20) DEFAULT 'AVAILABLE' COMMENT '状态（AVAILABLE可用 RENTED已租 MAINTENANCE维护中）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_warehouse_code` (`warehouse_code`),
    KEY `idx_building_id` (`building_id`),
    KEY `idx_floor_id` (`floor_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='仓库表';

-- 资产可视化配置表
DROP TABLE IF EXISTS `asset_visualization_config`;
CREATE TABLE `asset_visualization_config` (
    `id` bigint NOT NULL COMMENT '配置ID',
    `asset_type` varchar(20) NOT NULL COMMENT '资产类型（SHOP铺位 ADVERTISING广告位 SHARED_SPACE共享空间 PARKING车位 WAREHOUSE仓库）',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `map_file_path` varchar(200) DEFAULT NULL COMMENT '图纸文件路径',
    `coordinate_x` decimal(10,2) DEFAULT 0.00 COMMENT 'X坐标',
    `coordinate_y` decimal(10,2) DEFAULT 0.00 COMMENT 'Y坐标',
    `width` decimal(8,2) DEFAULT 0.00 COMMENT '显示宽度',
    `height` decimal(8,2) DEFAULT 0.00 COMMENT '显示高度',
    `asset_id` bigint NOT NULL COMMENT '资产ID',
    `display_color` varchar(20) DEFAULT '#00FF00' COMMENT '显示颜色',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_asset_type` (`asset_type`),
    KEY `idx_floor_id` (`floor_id`),
    KEY `idx_asset_id` (`asset_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产可视化配置表';