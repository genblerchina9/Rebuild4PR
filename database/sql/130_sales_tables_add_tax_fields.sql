-- =============================================================
-- Phase 0-A · Task 13
-- merchant_sales_report / merchant_sales_item 加含税四字段
-- 老数据 NULL；Task 16 集中反算回填
-- =============================================================

ALTER TABLE merchant_sales_report
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '去税金额';

ALTER TABLE merchant_sales_item
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL DEFAULT NULL COMMENT '去税金额';
