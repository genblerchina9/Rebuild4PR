-- ============================================================
-- 添加账单管理相关字段
-- 版本: 1.0.0
-- 日期: 2026-03-12
-- 说明: 为 contract_payment_plan 表添加缺失的字段
-- ============================================================

-- 添加商户确认时间字段
ALTER TABLE contract_payment_plan
ADD COLUMN merchant_confirmed_time DATETIME DEFAULT NULL COMMENT '商户确认时间'
AFTER paid_time;

-- 添加开票状态字段
ALTER TABLE contract_payment_plan
ADD COLUMN invoice_status VARCHAR(20) DEFAULT 'NONE' COMMENT '开票状态: NONE-未开票, APPLIED-已申请, INVOICING-开票中, INVOICED-已开票, FAILED-开票失败, RED_FLUSHED-已红冲'
AFTER merchant_confirmed_time;

-- 验证结果
SELECT '✓ 添加字段完成' AS status;
SHOW COLUMNS FROM contract_payment_plan WHERE Field IN ('merchant_confirmed_time', 'invoice_status');
