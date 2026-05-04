-- =============================================================
-- Phase 0-A · Task 9（plan 偏离）
-- 现状：bill_invoice_record 已有 invoice_amount / ex_tax_amount / tax_amount，
-- 语义等价于 gross / net / tax；仅缺 tax_rate。
-- 决定：只补 tax_rate；gross/net/tax 沿用现有命名（业务层后期通过 VO 映射统一名称）
-- =============================================================

ALTER TABLE bill_invoice_record
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT '税率（0.13 表示 13%）'
        AFTER invoice_amount;
