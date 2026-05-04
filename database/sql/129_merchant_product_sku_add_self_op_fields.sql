-- =============================================================
-- Phase 0-A · Task 12
-- merchant_product_sku 加 SKU 级核算方式覆盖 / 税率覆盖
-- 注：sku_code 字段已存在（等价 plan 里的 style_code），不重复添加
-- =============================================================

ALTER TABLE merchant_product_sku
    ADD COLUMN costing_method VARCHAR(8) NULL DEFAULT NULL
        COMMENT 'SKU 级核算方式覆盖（NULL 继承 product 级）',
    ADD COLUMN tax_rate DECIMAL(6,4) NULL DEFAULT NULL
        COMMENT 'SKU 级税率覆盖（NULL 继承 product 级）';
