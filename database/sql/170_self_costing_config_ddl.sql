-- 170_self_costing_config_ddl.sql
CREATE TABLE IF NOT EXISTS `self_costing_config` (
  `id` bigint NOT NULL COMMENT '配置ID',
  `config_type` varchar(20) NOT NULL COMMENT '配置类型: GLOBAL=全局, CATEGORY=类目级, SKU=SKU级',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID: NULL(全局) / category_id / sku_id',
  `costing_method` varchar(10) NOT NULL DEFAULT 'FIFO' COMMENT '核算方式: FIFO=先进先出, WA=加权平均',
  `effective_date` date DEFAULT NULL COMMENT '生效日期',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 0=停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_type_target` (`config_type`, `target_id`),
  KEY `idx_config_type` (`config_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核算方式配置';

-- 插入全局默认 FIFO 配置
INSERT INTO `self_costing_config` (`id`, `config_type`, `target_id`, `costing_method`, `effective_date`, `status`, `create_by`, `create_time`)
VALUES (2047680000000000001, 'GLOBAL', NULL, 'FIFO', '2026-05-04', 1, 'system', NOW());
