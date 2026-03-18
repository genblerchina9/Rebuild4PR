-- 税收分类编码表
CREATE TABLE IF NOT EXISTS `tax_classify_code` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `code` varchar(30) NOT NULL COMMENT '税收分类编码（19位）',
  `name` varchar(100) NOT NULL COMMENT '税收分类名称',
  `parent_code` varchar(30) DEFAULT NULL COMMENT '父级编码',
  `level` tinyint DEFAULT '1' COMMENT '层级（1=一级，2=二级，3=三级等）',
  `is_leaf` tinyint DEFAULT '1' COMMENT '是否末级（1=是，0=否）',
  `tax_rate` decimal(5,4) DEFAULT NULL COMMENT '默认税率',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` tinyint DEFAULT '1' COMMENT '状态（1=启用，0=停用）',
  `deleted` tinyint DEFAULT '0' COMMENT '删除标记',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_parent_code` (`parent_code`),
  KEY `idx_is_leaf` (`is_leaf`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='税收分类编码表';

-- 导入常用的末级税收分类编码（不动产租赁服务相关）
INSERT INTO `tax_classify_code` (`id`, `code`, `name`, `parent_code`, `level`, `is_leaf`, `tax_rate`, `sort_order`) VALUES
-- 不动产租赁服务
(1001, '3040409000000000000', '不动产租赁服务', '3040400000000000000', 3, 1, 0.0900, 1),
(1002, '3040502020000000000', '经营租赁服务', '3040500000000000000', 3, 1, 0.0900, 2),
(1003, '3040901000000000000', '仓储服务', '3040900000000000000', 2, 1, 0.0900, 3),
(1004, '3040902000000000000', '租赁服务', '3040900000000000000', 2, 1, 0.0900, 4),

-- 物业管理服务
(2001, '3040601050000000000', '物业管理服务', '3040600000000000000', 3, 1, 0.0600, 11),
(2002, '3040602030000000000', '停车场管理', '3040600000000000000', 3, 1, 0.0600, 12),
(2003, '3040602040000000000', '安保服务', '3040600000000000000', 3, 1, 0.0600, 13),

-- 保洁服务
(3001, '3040603020000000000', '清洁服务', '3040600000000000000', 3, 1, 0.0600, 21),
(3002, '3040603030000000000', '绿化服务', '3040600000000000000', 3, 1, 0.0600, 22),

-- 水电费
(4001, '1010402000000000000', '水费', '1010400000000000000', 2, 1, 0.0900, 31),
(4002, '1010403000000000000', '电费', '1010400000000000000', 2, 1, 0.1300, 32),
(4003, '1010404000000000000', '燃气费', '1010400000000000000', 2, 1, 0.0900, 33),

-- 修缮服务
(5001, '3040401000000000000', '修缮服务', '3040400000000000000', 2, 1, 0.0900, 41),

-- 其他服务
(6001, '3040909000000000000', '其他不动产服务', '3040900000000000000', 2, 1, 0.0900, 51);

-- 修改 base_fee_item 表，添加税收分类编码外键
ALTER TABLE `base_fee_item`
ADD COLUMN `tax_code_id` bigint DEFAULT NULL COMMENT '税收分类编码ID（外键）' AFTER `tax_classify_code`,
ADD KEY `idx_tax_code_id` (`tax_code_id`);
