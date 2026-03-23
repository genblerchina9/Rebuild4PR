-- ============================================================
-- 收款登记 - 预收款冲抵相关表
-- 执行时间: 2026-03-23
-- 功能: 新建商户预收款表和冲抵记录表
-- ============================================================

CREATE TABLE IF NOT EXISTS `merchant_prepayment` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `merchant_id` BIGINT NOT NULL COMMENT '商户ID（merchant_info.id）',
  `prepayment_type` VARCHAR(30) NOT NULL COMMENT '预收款类型：INTENTION_DEPOSIT/RENOVATION_DEPOSIT/UTILITY_DEPOSIT/OVERPAYMENT/OTHER',
  `total_amount` DECIMAL(12,2) NOT NULL COMMENT '原始金额',
  `used_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已冲抵金额',
  `balance` DECIMAL(12,2) NOT NULL COMMENT '可用余额',
  `source_no` VARCHAR(64) DEFAULT NULL COMMENT '来源单号',
  `receive_date` DATE DEFAULT NULL COMMENT '收款日期',
  `status` VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：AVAILABLE/EXHAUSTED/REFUNDED',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除 0否 1是',
  `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
  `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户预收款表';

CREATE TABLE IF NOT EXISTS `prepayment_offset_record` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `prepayment_id` BIGINT NOT NULL COMMENT '预收款ID',
  `plan_id` BIGINT NOT NULL COMMENT '账单ID（contract_payment_plan.id）',
  `bill_no` VARCHAR(32) DEFAULT NULL COMMENT '账单编号',
  `offset_amount` DECIMAL(12,2) NOT NULL COMMENT '冲抵金额',
  `offset_date` DATE NOT NULL COMMENT '冲抵日期',
  `batch_no` VARCHAR(64) DEFAULT NULL COMMENT '批次号',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除 0否 1是',
  `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_prepayment_id` (`prepayment_id`),
  KEY `idx_plan_id` (`plan_id`),
  KEY `idx_batch_no` (`batch_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预收款冲抵记录表';
