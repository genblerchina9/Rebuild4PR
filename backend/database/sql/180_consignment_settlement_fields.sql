-- 180_consignment_settlement_fields.sql
-- Phase 3-B: BusinessSettlement 新增代销供应商字段

ALTER TABLE business_settlement ADD COLUMN supplier_id BIGINT NULL COMMENT '供应商ID(代销模式:self_supplier.id)';
ALTER TABLE business_settlement ADD COLUMN supplier_name VARCHAR(100) NULL COMMENT '供应商名称(代销模式)';

CREATE INDEX idx_bs_supplier_id ON business_settlement(supplier_id);
