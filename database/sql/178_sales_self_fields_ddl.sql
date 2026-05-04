-- 178_sales_self_fields_ddl.sql
-- Phase 3-A: 销售表新增自营成本字段

-- ==================== sales_item 新增自营成本字段 ====================
ALTER TABLE sales_item ADD COLUMN warehouse_id BIGINT NULL COMMENT '仓库ID(自营出库仓)';
ALTER TABLE sales_item ADD COLUMN cost_amount DECIMAL(14,4) NULL COMMENT '单位成本(自营)';
ALTER TABLE sales_item ADD COLUMN total_cost DECIMAL(14,4) NULL COMMENT '行成本合计=cost_amount*quantity(自营)';
ALTER TABLE sales_item ADD COLUMN costing_method_used VARCHAR(10) NULL COMMENT '核算方式:FIFO/WA(自营)';
ALTER TABLE sales_item ADD COLUMN batch_no VARCHAR(50) NULL COMMENT '出库批次号(自营)';

-- ==================== sales_record 新增自营字段 ====================
ALTER TABLE sales_record ADD COLUMN warehouse_id BIGINT NULL COMMENT '主仓库ID(自营)';
ALTER TABLE sales_record ADD COLUMN cost_total_amount DECIMAL(14,4) NULL COMMENT '总成本(自营)';
ALTER TABLE sales_record ADD COLUMN gross_profit DECIMAL(14,4) NULL COMMENT '毛利=total_amount-cost_total_amount(自营)';
ALTER TABLE sales_record ADD COLUMN original_record_id BIGINT NULL COMMENT '退货关联原销售单ID';

-- 索引
ALTER TABLE sales_item ADD INDEX idx_warehouse_id (warehouse_id);
ALTER TABLE sales_item ADD INDEX idx_batch_no (batch_no);
ALTER TABLE sales_record ADD INDEX idx_warehouse_id (warehouse_id);
ALTER TABLE sales_record ADD INDEX idx_original_record_id (original_record_id);
