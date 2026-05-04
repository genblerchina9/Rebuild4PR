-- 169_self_warehouse_ddl.sql
-- 自营仓库表
CREATE TABLE IF NOT EXISTS `self_warehouse` (
  `id` bigint NOT NULL COMMENT '仓库ID',
  `org_id` bigint DEFAULT NULL COMMENT '所属门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门ID',
  `warehouse_code` varchar(50) NOT NULL COMMENT '仓库编码',
  `warehouse_name` varchar(100) NOT NULL COMMENT '仓库名称',
  `warehouse_type` varchar(20) NOT NULL DEFAULT 'CENTRAL' COMMENT '仓库类型: CENTRAL=中央仓, FLOOR=楼层仓, RETURN=退货仓',
  `manager_id` bigint DEFAULT NULL COMMENT '负责人ID',
  `manager_name` varchar(50) DEFAULT NULL COMMENT '负责人姓名',
  `address` varchar(255) DEFAULT NULL COMMENT '地址',
  `area` decimal(10,2) DEFAULT NULL COMMENT '面积(㎡)',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 0=停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_warehouse_code` (`warehouse_code`),
  KEY `idx_org_id` (`org_id`),
  KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自营仓库';

-- 自营库位表
CREATE TABLE IF NOT EXISTS `self_warehouse_location` (
  `id` bigint NOT NULL COMMENT '库位ID',
  `warehouse_id` bigint NOT NULL COMMENT '所属仓库ID',
  `location_code` varchar(50) NOT NULL COMMENT '库位编码',
  `location_name` varchar(100) DEFAULT NULL COMMENT '库位名称',
  `capacity` int DEFAULT NULL COMMENT '容量(件)',
  `current_stock_qty` int NOT NULL DEFAULT 0 COMMENT '当前库存数量',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 0=停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_location_code` (`location_code`),
  KEY `idx_warehouse_id` (`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自营库位';
