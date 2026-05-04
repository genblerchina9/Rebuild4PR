-- =============================================================
-- Phase 0-A · Task 10
-- merchant_info 加供应商场景字段（仅补缺失的）
-- 已有：account_name / bank_account / bank_name / credit_rating
-- 新增：payment_term_days / credit_limit
-- 备注：商户/供应商共用此表（spec §2.3.1）
-- =============================================================

ALTER TABLE merchant_info
    ADD COLUMN payment_term_days INT NULL DEFAULT NULL
        COMMENT '付款账期（天，供应商场景）',
    ADD COLUMN credit_limit DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '信用额度金额（供应商场景；与 credit_rating 等级并存）';
