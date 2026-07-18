-- ============================================================
-- 220_pricing_system_unify.sql
-- 自营价格体系统一改造 — DDL
-- 执行前提：无现有数据（新建模块，可直接执行）
-- ============================================================

-- 1. 统一 tax_rate 为 DECIMAL(5,2) — 百分比格式（13.00 = 13%）
ALTER TABLE self_purchase_order_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL COMMENT '税率(%)';
ALTER TABLE self_purchase_return_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL COMMENT '税率(%)';
ALTER TABLE self_inbound_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL COMMENT '税率(%)';
ALTER TABLE sales_item MODIFY COLUMN tax_rate DECIMAL(5,2) DEFAULT NULL COMMENT '税率(%)';

-- 2. 合同明细字段重命名
ALTER TABLE self_purchase_contract_item CHANGE COLUMN purchase_price_tax tax_inclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '含税单价';
ALTER TABLE self_purchase_contract_item CHANGE COLUMN purchase_price_no_tax tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '去税单价';

-- 3. 订单明细 unit_price → tax_inclusive_price + 新增 tax_exclusive_price
ALTER TABLE self_purchase_order_item CHANGE COLUMN unit_price tax_inclusive_price DECIMAL(14,4) NOT NULL DEFAULT 0 COMMENT '含税单价';
ALTER TABLE self_purchase_order_item ADD COLUMN tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '去税单价';

-- 4. 退货明细 unit_price → tax_inclusive_price + 新增 tax_exclusive_price
ALTER TABLE self_purchase_return_item CHANGE COLUMN unit_price tax_inclusive_price DECIMAL(14,4) NOT NULL DEFAULT 0 COMMENT '含税单价';
ALTER TABLE self_purchase_return_item ADD COLUMN tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '去税单价';

-- 5. 入库明细 unit_price 保留兼容，tax_inclusive_price/tax_exclusive_price 已在210 DDL中添加
-- 无需额外ALTER
