-- ============================================================
-- 采购入库单据增强 DDL
-- @date 2026-05-06
-- @description 采购入库表头和明细新增字段，支持完整单据管理
-- ============================================================

-- ==================== self_inbound 表新增字段 ====================
ALTER TABLE self_inbound ADD COLUMN order_type VARCHAR(20) DEFAULT 'NORMAL' COMMENT '订单类型: NORMAL-普通订单/URGENT-紧急订单/RETURN-退货入库';
ALTER TABLE self_inbound ADD COLUMN contract_no VARCHAR(64) DEFAULT NULL COMMENT '合同号（冗余展示）';
ALTER TABLE self_inbound ADD COLUMN store_id BIGINT DEFAULT NULL COMMENT '门店ID';
ALTER TABLE self_inbound ADD COLUMN store_name VARCHAR(100) DEFAULT NULL COMMENT '门店名称';
ALTER TABLE self_inbound ADD COLUMN biz_mode VARCHAR(20) DEFAULT 'PURCHASE' COMMENT '经营方式: PURCHASE-经销/CONSIGNMENT-代销';
ALTER TABLE self_inbound ADD COLUMN original_no VARCHAR(64) DEFAULT NULL COMMENT '原始单号（供应商送货单号）';
ALTER TABLE self_inbound ADD COLUMN valid_date_start DATE DEFAULT NULL COMMENT '有效期起';
ALTER TABLE self_inbound ADD COLUMN valid_date_end DATE DEFAULT NULL COMMENT '有效期止';
ALTER TABLE self_inbound ADD COLUMN buyer_id BIGINT DEFAULT NULL COMMENT '买手/采购员ID';
ALTER TABLE self_inbound ADD COLUMN buyer_name VARCHAR(50) DEFAULT NULL COMMENT '买手名称';
ALTER TABLE self_inbound ADD COLUMN total_retail_amount DECIMAL(14,2) DEFAULT 0 COMMENT '零售合计';
ALTER TABLE self_inbound ADD COLUMN total_tax_amount DECIMAL(14,2) DEFAULT 0 COMMENT '税额合计';
ALTER TABLE self_inbound ADD COLUMN total_net_amount DECIMAL(14,2) DEFAULT 0 COMMENT '不含税合计';
ALTER TABLE self_inbound ADD COLUMN dept_name VARCHAR(100) DEFAULT NULL COMMENT '部门名称';

-- ==================== self_inbound_item 表新增字段 ====================
ALTER TABLE self_inbound_item ADD COLUMN sku_barcode VARCHAR(64) DEFAULT NULL COMMENT 'SKU条码';
ALTER TABLE self_inbound_item ADD COLUMN order_qty INT DEFAULT 0 COMMENT '订货件数（来自采购订单）';
ALTER TABLE self_inbound_item ADD COLUMN order_sub_qty INT DEFAULT 0 COMMENT '订货细数';
ALTER TABLE self_inbound_item ADD COLUMN received_sub_qty INT DEFAULT 0 COMMENT '收货细数';
ALTER TABLE self_inbound_item ADD COLUMN tax_inclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '含税进价';
ALTER TABLE self_inbound_item ADD COLUMN tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '不含税进价';
ALTER TABLE self_inbound_item ADD COLUMN retail_price DECIMAL(14,4) DEFAULT 0 COMMENT '零售价';
