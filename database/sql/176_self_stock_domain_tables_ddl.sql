-- 176_self_stock_domain_tables_ddl.sql
-- Phase 2-C: 库存域 6 张新表

-- ========== 库存调拨单 ==========
CREATE TABLE IF NOT EXISTS `self_transfer` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `transfer_no` varchar(50) NOT NULL COMMENT '调拨单号: TRF+yyyyMMdd+4seq',
  `source_warehouse_id` bigint NOT NULL COMMENT '源仓库ID(出库仓)',
  `target_warehouse_id` bigint NOT NULL COMMENT '目标仓库ID(入库仓)',
  `transfer_date` date DEFAULT NULL COMMENT '调拨日期',
  `transfer_fee` decimal(14,4) DEFAULT 0 COMMENT '调拨费用(运费等)',
  `total_qty` int DEFAULT 0 COMMENT '调拨总数量',
  `total_amount` decimal(14,4) DEFAULT 0 COMMENT '调拨总金额(按成本)',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/CONFIRMED/IN_TRANSIT/COMPLETED/CANCELLED',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_transfer_no` (`transfer_no`),
  KEY `idx_org_id` (`org_id`),
  KEY `idx_source_warehouse` (`source_warehouse_id`),
  KEY `idx_target_warehouse` (`target_warehouse_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存调拨单';

-- ========== 库存调拨明细 ==========
CREATE TABLE IF NOT EXISTS `self_transfer_item` (
  `id` bigint NOT NULL,
  `transfer_id` bigint NOT NULL COMMENT '调拨单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL COMMENT 'SKU编码',
  `sku_name` varchar(200) DEFAULT NULL COMMENT 'SKU名称',
  `spec_values` varchar(500) DEFAULT NULL COMMENT '规格描述',
  `qty` int NOT NULL DEFAULT 0 COMMENT '调拨数量',
  `unit_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单位成本(调拨时均价快照)',
  `amount` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '金额=qty*unit_cost',
  `batch_no` varchar(50) DEFAULT NULL COMMENT '指定批次号(可选)',
  PRIMARY KEY (`id`),
  KEY `idx_transfer_id` (`transfer_id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存调拨明细';

-- ========== 库存盘点单 ==========
CREATE TABLE IF NOT EXISTS `self_stocktaking` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `stocktaking_no` varchar(50) NOT NULL COMMENT '盘点单号: STK+yyyyMMdd+4seq',
  `warehouse_id` bigint NOT NULL COMMENT '盘点仓库ID',
  `stocktaking_date` date DEFAULT NULL COMMENT '盘点日期',
  `total_system_qty` int DEFAULT 0 COMMENT '系统总数量',
  `total_actual_qty` int DEFAULT 0 COMMENT '实盘总数量',
  `total_diff_qty` int DEFAULT 0 COMMENT '差异数量',
  `total_diff_amount` decimal(14,4) DEFAULT 0 COMMENT '差异金额',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/PENDING_APPROVAL/APPROVED/ADJUSTED/CANCELLED',
  `workflow_instance_id` bigint DEFAULT NULL COMMENT '工作流实例ID',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_stocktaking_no` (`stocktaking_no`),
  KEY `idx_org_id` (`org_id`),
  KEY `idx_warehouse_id` (`warehouse_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存盘点单';

-- ========== 库存盘点明细 ==========
CREATE TABLE IF NOT EXISTS `self_stocktaking_item` (
  `id` bigint NOT NULL,
  `stocktaking_id` bigint NOT NULL COMMENT '盘点单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL COMMENT 'SKU编码',
  `sku_name` varchar(200) DEFAULT NULL COMMENT 'SKU名称',
  `spec_values` varchar(500) DEFAULT NULL COMMENT '规格描述',
  `system_qty` int NOT NULL DEFAULT 0 COMMENT '系统数量(冻结快照)',
  `actual_qty` int DEFAULT NULL COMMENT '实盘数量(录入)',
  `diff_qty` int DEFAULT 0 COMMENT '差异数量=actual_qty-system_qty',
  `unit_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单位成本(快照)',
  `diff_amount` decimal(14,4) DEFAULT 0 COMMENT '差异金额=diff_qty*unit_cost',
  PRIMARY KEY (`id`),
  KEY `idx_stocktaking_id` (`stocktaking_id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存盘点明细';

-- ========== 库存损溢记录 ==========
CREATE TABLE IF NOT EXISTS `self_inventory_loss` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `loss_no` varchar(50) NOT NULL COMMENT '损溢单号: LOS+yyyyMMdd+4seq',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL COMMENT 'SKU编码',
  `sku_name` varchar(200) DEFAULT NULL COMMENT 'SKU名称',
  `spec_values` varchar(500) DEFAULT NULL COMMENT '规格描述',
  `loss_type` varchar(20) NOT NULL COMMENT '类型: STOCKTAKING=盘点损溢, DAMAGE=报损, OTHER=其他',
  `source_id` bigint DEFAULT NULL COMMENT '来源ID(盘点单ID等)',
  `loss_date` date DEFAULT NULL COMMENT '损溢日期',
  `qty` int NOT NULL DEFAULT 0 COMMENT '损溢数量(正=盘盈, 负=盘亏)',
  `unit_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单位成本',
  `amount` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '损溢金额=qty*unit_cost',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/CONFIRMED',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_loss_no` (`loss_no`),
  KEY `idx_org_wh_sku` (`org_id`, `warehouse_id`, `sku_id`),
  KEY `idx_status` (`status`),
  KEY `idx_source_id` (`source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存损溢记录';

-- ========== 暂估成本调整 ==========
CREATE TABLE IF NOT EXISTS `self_cost_adjustment` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `adjustment_no` varchar(50) NOT NULL COMMENT '调整单号: CAD+yyyyMMdd+4seq',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL COMMENT 'SKU编码',
  `sku_name` varchar(200) DEFAULT NULL COMMENT 'SKU名称',
  `spec_values` varchar(500) DEFAULT NULL COMMENT '规格描述',
  `source_type` varchar(30) NOT NULL COMMENT '来源: NEGATIVE_STOCK_INBOUND/RETURN_PRICE_DIFF/TRANSFER_SHIPPING',
  `source_id` bigint DEFAULT NULL COMMENT '来源ID(入库单ID/退货单ID/调拨单ID)',
  `original_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '原暂估成本',
  `actual_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '实际成本',
  `diff_amount` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '差额=actual_cost-original_cost',
  `qty` int NOT NULL DEFAULT 0 COMMENT '影响数量',
  `total_adjustment` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '总调整额=diff_amount*qty',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/CONFIRMED',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_adjustment_no` (`adjustment_no`),
  KEY `idx_org_wh_sku` (`org_id`, `warehouse_id`, `sku_id`),
  KEY `idx_status` (`status`),
  KEY `idx_source` (`source_type`, `source_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='暂估成本调整';
