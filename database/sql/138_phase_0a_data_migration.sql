-- =============================================================
-- Phase 0-A · Task 16
-- 含税/去税字段反算回填
-- 策略：原 amount 字段（actual_amount/total_amount/sales_amount 等）视为"含税金额"；
--       税率默认 0（不含税），net = gross，tax = 0。
--       业务侧后续在新单据中显式录入 tax_rate 时由应用层用 TaxComputeUtil 重算。
-- 跳过：joint_payment_fee（无原始 amount 字段，是费率配置表）
--       joint_settlement_item（已有 taxed_settlement / untaxed_settlement，无需反算）
--       merchant_product / merchant_product_sku（无金额字段，是配置）
--       merchant_info（无金额字段）
--       sys_user_preference（新表无数据）
-- =============================================================

-- bill：actual_amount → gross_amount
UPDATE bill
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, actual_amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, actual_amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- payment_record：total_amount → gross_amount
UPDATE payment_record
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, total_amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, total_amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- merchant_sales_report：total_amount → gross_amount
UPDATE merchant_sales_report
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, total_amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, total_amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- merchant_sales_item：unit_price * quantity 视为 gross
UPDATE merchant_sales_item
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, IFNULL(unit_price, 0) * IFNULL(quantity, 0)),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, IFNULL(unit_price, 0) * IFNULL(quantity, 0))
WHERE gross_amount IS NULL OR net_amount IS NULL;

-- joint_settlement_fee：amount → gross_amount
UPDATE joint_settlement_fee
SET tax_rate = COALESCE(tax_rate, 0),
    gross_amount = COALESCE(gross_amount, amount),
    tax_amount = COALESCE(tax_amount, 0),
    net_amount = COALESCE(net_amount, amount)
WHERE gross_amount IS NULL OR net_amount IS NULL;
