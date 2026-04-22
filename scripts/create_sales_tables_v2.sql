-- ================================================================
-- 销售系统重构 V2 — 建表脚本
-- 1. merchant_sales_report 主表扩展字段
-- 2. merchant_sales_item（商品明细子表）
-- 3. merchant_sales_payment（支付明细子表）
-- 注意：支付方式复用现有 sys_pay_instrument 表，不新建
-- ================================================================

-- ================================================================
-- 1. merchant_sales_report 主表扩展
-- ================================================================
ALTER TABLE `merchant_sales_report`
  ADD COLUMN `transaction_no` varchar(50) DEFAULT NULL COMMENT '交易号（格式：SAL-yyyyMMdd-NNNN）' AFTER `id`,
  ADD UNIQUE KEY `uk_transaction_no` (`transaction_no`),
  ADD COLUMN `source` varchar(20) NOT NULL DEFAULT 'MANUAL' COMMENT '数据来源：MANUAL/POS_SYNC/IMPORT' AFTER `transaction_no`,
  ADD COLUMN `business_type` varchar(20) DEFAULT NULL COMMENT '业务类型：RENTAL/JOINT/SELF_OPERATED' AFTER `source`,
  ADD COLUMN `transaction_time` datetime DEFAULT NULL COMMENT '交易时间' AFTER `business_type`,
  ADD COLUMN `original_amount` decimal(12,2) DEFAULT NULL COMMENT '原价总额' AFTER `transaction_time`,
  ADD COLUMN `discount_amount` decimal(12,2) DEFAULT NULL COMMENT '折扣总额' AFTER `original_amount`,
  ADD COLUMN `total_amount` decimal(12,2) DEFAULT NULL COMMENT '实收总额 = original - discount' AFTER `discount_amount`,
  ADD COLUMN `total_quantity` int DEFAULT NULL COMMENT '总数量' AFTER `total_amount`;

-- 为已有数据回填：total_amount = sales_amount, business_type 根据合同类型判断
UPDATE `merchant_sales_report` SET
  `total_amount` = `sales_amount`,
  `original_amount` = `sales_amount`,
  `discount_amount` = 0,
  `total_quantity` = 1,
  `business_type` = 'RENTAL',
  `source` = 'MANUAL'
WHERE `total_amount` IS NULL;

-- ================================================================
-- 3. 商品明细子表（对齐 pos_app.order_items）
-- ================================================================
CREATE TABLE IF NOT EXISTS `merchant_sales_item` (
  `id` bigint NOT NULL COMMENT '雪花ID',
  `report_id` bigint NOT NULL COMMENT '关联 merchant_sales_report.id',
  `product_id` bigint DEFAULT NULL COMMENT '关联 merchant_product.id',
  `sku_id` bigint DEFAULT NULL COMMENT '关联 merchant_product_sku.id',
  `product_name` varchar(200) DEFAULT NULL COMMENT '商品名称（冗余快照）',
  `sku_code` varchar(50) DEFAULT NULL COMMENT 'SKU编码（冗余快照，对齐POS product_code）',
  `unit_price` decimal(12,2) DEFAULT NULL COMMENT '单价',
  `quantity` int NOT NULL DEFAULT 1 COMMENT '数量',
  `discount_rate` decimal(5,2) DEFAULT 100.00 COMMENT '折扣率（100=原价，85=85折）',
  `discount_amount` decimal(12,2) DEFAULT 0.00 COMMENT '折扣金额',
  `subtotal` decimal(12,2) DEFAULT NULL COMMENT '小计 = unit_price * quantity - discount_amount',
  `salesperson_id` bigint DEFAULT NULL COMMENT '营业员ID（预留）',
  `row_no` int NOT NULL DEFAULT 1 COMMENT '行号',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_report_id` (`report_id`),
  KEY `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售商品明细';

-- ================================================================
-- 4. 支付明细子表（对齐 pos_app.order_payments）
-- ================================================================
CREATE TABLE IF NOT EXISTS `merchant_sales_payment` (
  `id` bigint NOT NULL COMMENT '雪花ID',
  `report_id` bigint NOT NULL COMMENT '关联 merchant_sales_report.id',
  `payment_method_code` varchar(30) NOT NULL COMMENT '支付方式编码 → sys_pay_instrument.instrument_code',
  `payment_method_name` varchar(50) DEFAULT NULL COMMENT '支付方式名称（冗余快照）',
  `amount` decimal(12,2) NOT NULL COMMENT '金额',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_report_id` (`report_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售支付明细';
