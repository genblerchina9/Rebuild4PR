-- ============================================
-- 付款凭证系统 - 数据库迁移脚本
-- 版本: v1.0
-- 日期: 2026-03-16
-- 说明: 支持商户提交付款凭证，后台在登记收款时审核
-- ============================================

-- 1. 创建付款凭证表
CREATE TABLE IF NOT EXISTS `payment_voucher` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `plan_id` BIGINT NOT NULL COMMENT '账单ID（关联contract_payment_plan.id）',
  `bill_no` VARCHAR(32) COMMENT '账单编号',
  `voucher_type` VARCHAR(20) NOT NULL DEFAULT 'IMAGE' COMMENT '凭证类型：IMAGE-图片, PDF-PDF文件',
  `file_url` VARCHAR(500) NOT NULL COMMENT '凭证文件URL',
  `file_name` VARCHAR(200) COMMENT '原始文件名',
  `file_size` BIGINT COMMENT '文件大小（字节）',
  `paid_amount` DECIMAL(12,2) NOT NULL COMMENT '付款金额',
  `paid_date` DATE COMMENT '付款日期',
  `payment_method` VARCHAR(50) COMMENT '付款方式：WECHAT-微信, ALIPAY-支付宝, BANK-银行转账, CASH-现金',
  `payment_channel` VARCHAR(50) DEFAULT 'MANUAL' COMMENT '支付通道：MANUAL-手动, WECHAT-微信支付, ALIPAY-支付宝, UNION-银联（预留扩展）',
  `transaction_no` VARCHAR(100) COMMENT '第三方交易流水号（预留扩展）',
  `remark` VARCHAR(500) COMMENT '备注说明',
  `submit_by` VARCHAR(64) COMMENT '提交人用户名',
  `submit_time` DATETIME COMMENT '提交时间',
  `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态：PENDING-待处理, PROCESSED-已处理, REJECTED-已驳回',
  `process_by` VARCHAR(64) COMMENT '处理人用户名',
  `process_time` DATETIME COMMENT '处理时间',
  `process_remark` VARCHAR(500) COMMENT '处理意见',
  `deleted` TINYINT DEFAULT 0 COMMENT '删除标记：0-未删除, 1-已删除',
  `create_by` VARCHAR(64) COMMENT '创建人',
  `create_time` DATETIME COMMENT '创建时间',
  `update_by` VARCHAR(64) COMMENT '更新人',
  `update_time` DATETIME COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_plan_id` (`plan_id`),
  KEY `idx_bill_no` (`bill_no`),
  KEY `idx_status` (`status`),
  KEY `idx_payment_channel` (`payment_channel`),
  KEY `idx_submit_by` (`submit_by`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='付款凭证表';

-- 2. 扩展账单表字段
ALTER TABLE `contract_payment_plan`
ADD COLUMN IF NOT EXISTS `voucher_count` INT DEFAULT 0 COMMENT '付款凭证数量' AFTER `paid_time`,
ADD COLUMN IF NOT EXISTS `last_voucher_time` DATETIME COMMENT '最后凭证提交时间' AFTER `voucher_count`,
ADD COLUMN IF NOT EXISTS `payment_channel` VARCHAR(50) COMMENT '最后收款通道：MANUAL/WECHAT/ALIPAY/UNION' AFTER `last_voucher_time`;

-- 3. 创建索引（如果不存在）
CREATE INDEX IF NOT EXISTS `idx_voucher_count` ON `contract_payment_plan` (`voucher_count`);
CREATE INDEX IF NOT EXISTS `idx_payment_channel` ON `contract_payment_plan` (`payment_channel`);

-- 4. 插入测试数据（可选，用于开发测试）
-- INSERT INTO `payment_voucher` (
--   `id`, `plan_id`, `bill_no`, `voucher_type`, `file_url`, `file_name`, `file_size`,
--   `paid_amount`, `paid_date`, `payment_method`, `payment_channel`, `remark`,
--   `submit_by`, `submit_time`, `status`, `create_by`, `create_time`
-- ) VALUES (
--   2030565757562597378, 2030565757562597377, 'BILL-202603-0003', 'IMAGE',
--   '/uploads/2026/03/16/test_voucher.jpg', '付款凭证.jpg', 102400,
--   65935.00, '2026-03-15', 'BANK', 'MANUAL', '银行转账付款',
--   'merchant_user', NOW(), 'PENDING', 'merchant_user', NOW()
-- );

-- ============================================
-- 迁移完成
-- ============================================
