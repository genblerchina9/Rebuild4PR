-- 181_inventory_summary_daily_ddl.sql
-- Phase 3-C: 库存日快照表

CREATE TABLE IF NOT EXISTS inventory_summary_daily (
    id BIGINT NOT NULL COMMENT 'ID',
    org_id BIGINT NULL COMMENT '组织ID',
    warehouse_id BIGINT NOT NULL COMMENT '仓库ID',
    warehouse_name VARCHAR(100) NULL COMMENT '仓库名称',
    sku_id BIGINT NOT NULL COMMENT 'SKU ID',
    sku_code VARCHAR(50) NULL COMMENT 'SKU编码',
    product_name VARCHAR(200) NULL COMMENT '商品名称',
    snapshot_date DATE NOT NULL COMMENT '快照日期',
    opening_qty INT NULL COMMENT '期初数量',
    opening_cost DECIMAL(14,4) NULL COMMENT '期初成本',
    inbound_qty INT NULL COMMENT '入库数量',
    inbound_cost DECIMAL(14,4) NULL COMMENT '入库成本',
    outbound_qty INT NULL COMMENT '出库数量',
    outbound_cost DECIMAL(14,4) NULL COMMENT '出库成本',
    adjust_qty INT NULL COMMENT '调整数量',
    adjust_cost DECIMAL(14,4) NULL COMMENT '调整成本',
    closing_qty INT NULL COMMENT '期末数量',
    closing_cost DECIMAL(14,4) NULL COMMENT '期末成本',
    create_by VARCHAR(64) NULL COMMENT '创建人',
    create_time DATETIME NULL COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_snapshot (warehouse_id, sku_id, snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存日快照';

CREATE INDEX idx_isd_date ON inventory_summary_daily(snapshot_date);
CREATE INDEX idx_isd_warehouse ON inventory_summary_daily(warehouse_id);
CREATE INDEX idx_isd_sku ON inventory_summary_daily(sku_id);
