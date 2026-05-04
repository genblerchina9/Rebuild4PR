-- =============================================================
-- Phase 0-A · Task 5
-- bill 加含税/去税四字段
-- 老数据：tax_rate=NULL；gross/net=NULL（Task 16 集中反算回填）
-- 锚点：bill 没有 `amount` 字段，使用 actual_amount 作为定位
-- =============================================================

ALTER TABLE bill
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT '税率（0.13 表示 13%）'
        AFTER actual_amount,
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '含税金额'
        AFTER tax_rate,
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '税额'
        AFTER gross_amount,
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '去税金额'
        AFTER tax_amount;
