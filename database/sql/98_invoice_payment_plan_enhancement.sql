-- database/sql/98_invoice_payment_plan_enhancement.sql
-- =============================================
-- 账单表开票字段扩展
-- 创建日期: 2026-03-12
-- Phase: 数电票开票系统
-- =============================================

-- 为账单表新增开票相关字段
ALTER TABLE contract_payment_plan
  ADD COLUMN merchant_confirmed_time DATETIME COMMENT '商户确认时间',
  ADD COLUMN invoice_status VARCHAR(20) DEFAULT 'NONE' COMMENT '开票状态: NONE/APPLIED/INVOICING/INVOICED/FAILED/RED_FLUSHED';

-- 状态枚举说明
-- status 新增枚举值: REVIEWING-审核中, MERCHANT_CONFIRMED-商户已确认
-- invoice_status 枚举值: NONE-未申请, APPLIED-已申请, INVOICING-开票中, INVOICED-已开票, FAILED-开票失败, RED_FLUSHED-已红冲

-- 添加索引
ALTER TABLE contract_payment_plan
  ADD INDEX idx_invoice_status (invoice_status);