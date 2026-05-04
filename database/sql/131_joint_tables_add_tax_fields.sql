-- =============================================================
-- Phase 0-A · Task 14
-- joint_payment_fee / joint_settlement_fee 加含税四字段
-- joint_settlement_item 已有等价字段（tax_rate/tax_amount/taxed_settlement/untaxed_settlement），跳过
-- =============================================================

ALTER TABLE joint_payment_fee
    ADD COLUMN tax_rate DECIMAL(6,4) NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL COMMENT '去税金额';

ALTER TABLE joint_settlement_fee
    ADD COLUMN tax_rate DECIMAL(6,4) NULL COMMENT '税率',
    ADD COLUMN gross_amount DECIMAL(18,4) NULL COMMENT '含税金额',
    ADD COLUMN tax_amount DECIMAL(18,4) NULL COMMENT '税额',
    ADD COLUMN net_amount DECIMAL(18,4) NULL COMMENT '去税金额';
