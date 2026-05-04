-- 174_self_stock_tables_ddl.sql

CREATE TABLE IF NOT EXISTS `self_stock` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `qty` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '库存数量(可为负)',
  `avg_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '加权平均成本',
  `total_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '库存金额 = qty * avg_cost',
  `safety_stock` int DEFAULT NULL COMMENT '安全库存',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=正常',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_wh_sku` (`org_id`, `warehouse_id`, `sku_id`),
  KEY `idx_warehouse_id` (`warehouse_id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存主表';

CREATE TABLE IF NOT EXISTS `self_stock_batch` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_no` varchar(50) NOT NULL COMMENT '批次号',
  `inbound_id` bigint DEFAULT NULL COMMENT '入库单ID',
  `inbound_item_id` bigint DEFAULT NULL COMMENT '入库明细ID',
  `inbound_date` date DEFAULT NULL COMMENT '入库日期',
  `original_qty` int NOT NULL DEFAULT 0 COMMENT '原始数量',
  `remaining_qty` int NOT NULL DEFAULT 0 COMMENT '剩余数量',
  `unit_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单位成本',
  `is_estimated` tinyint NOT NULL DEFAULT 0 COMMENT '是否暂估成本: 0=否, 1=是',
  `status` varchar(10) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE/EXHAUSTED',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_org_wh_sku` (`org_id`, `warehouse_id`, `sku_id`),
  KEY `idx_batch_no` (`batch_no`),
  KEY `idx_inbound_date` (`inbound_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存批次';
