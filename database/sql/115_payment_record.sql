-- 收款记录表（分段式审核流程）
CREATE TABLE IF NOT EXISTS `payment_record` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `merchant_name` VARCHAR(100) COMMENT '商户名称（冗余）',
    `payment_date` DATE NOT NULL COMMENT '收款日期',
    `payment_method` VARCHAR(20) COMMENT '付款方式：BANK/WECHAT/ALIPAY/CASH/CHECK',
    `bank_receipt_no` VARCHAR(50) COMMENT '银行回单号',
    `total_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '本次收款总金额',
    `total_offset_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '预收款冲抵金额',
    `total_late_fee` DECIMAL(12,2) DEFAULT 0 COMMENT '滞纳金合计',
    `remark` VARCHAR(500) COMMENT '备注',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING-待审核, CONFIRMED-已确认, REJECTED-已驳回',
    `submit_by` VARCHAR(50) COMMENT '提交人',
    `submit_time` DATETIME COMMENT '提交时间',
    `confirm_by` VARCHAR(50) COMMENT '审核人',
    `confirm_time` DATETIME COMMENT '审核时间',
    `reject_reason` VARCHAR(500) COMMENT '驳回原因',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_by` VARCHAR(50) COMMENT '创建人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` VARCHAR(50) COMMENT '更新人',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_payment_date` (`payment_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收款记录表';

-- 收款记录-账单关联表
CREATE TABLE IF NOT EXISTS `payment_record_bill` (
    `id` BIGINT NOT NULL COMMENT '主键ID',
    `payment_record_id` BIGINT NOT NULL COMMENT '收款记录ID',
    `plan_id` BIGINT NOT NULL COMMENT '账单ID（contract_payment_plan.id）',
    `bill_no` VARCHAR(30) COMMENT '账单编号（冗余）',
    `paid_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '本次收款金额',
    `late_fee_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '滞纳金',
    `offset_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '预收款冲抵金额',
    `plan_update_time` DATETIME COMMENT '账单更新时间（乐观锁）',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_payment_record_id` (`payment_record_id`),
    INDEX `idx_plan_id` (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收款记录-账单关联表';
