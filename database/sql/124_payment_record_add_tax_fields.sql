-- =============================================================
-- Phase 0-A · Task 7
-- payment_record 加含税四字段
-- 老数据 NULL，Task 16 集中反算
-- =============================================================

ALTER TABLE payment_record
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT '税率'
        AFTER total_amount,
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '含税金额'
        AFTER tax_rate,
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '税额'
        AFTER gross_amount,
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '去税金额'
        AFTER tax_amount;
