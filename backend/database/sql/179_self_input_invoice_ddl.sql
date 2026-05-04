-- 179_self_input_invoice_ddl.sql
-- Phase 3-B: 自营进项发票表

CREATE TABLE IF NOT EXISTS self_input_invoice (
    id BIGINT NOT NULL COMMENT 'ID',
    org_id BIGINT NULL COMMENT '组织ID',
    invoice_no VARCHAR(50) NOT NULL COMMENT '发票号码',
    invoice_code VARCHAR(50) NULL COMMENT '发票代码',
    invoice_category VARCHAR(20) NOT NULL COMMENT '发票类别:ORDINARY-普票/SPECIAL-专票',
    supplier_id BIGINT NULL COMMENT '供应商ID(self_supplier.id)',
    supplier_name VARCHAR(100) NULL COMMENT '供应商名称',
    seller_tax_no VARCHAR(50) NULL COMMENT '销方税号',
    gross_amount DECIMAL(14,4) NOT NULL COMMENT '价税合计',
    tax_rate DECIMAL(5,4) NULL COMMENT '税率',
    tax_amount DECIMAL(14,4) NULL COMMENT '税额',
    net_amount DECIMAL(14,4) NULL COMMENT '不含税金额',
    purchase_order_id BIGINT NULL COMMENT '关联合同ID(self_purchase_contract.id)',
    bill_id BIGINT NULL COMMENT '关联应付账单ID(bill.id)',
    invoice_date DATE NULL COMMENT '开票日期',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态:DRAFT-待核验/VERIFIED-已核验/CANCELLED-已作废',
    verify_result VARCHAR(20) NULL COMMENT '核验结果:MATCH/MISMATCH',
    verify_comment VARCHAR(500) NULL COMMENT '核验备注',
    verified_by VARCHAR(64) NULL COMMENT '核验人',
    verified_time DATETIME NULL COMMENT '核验时间',
    image_url VARCHAR(500) NULL COMMENT '发票影像URL',
    remark VARCHAR(500) NULL COMMENT '备注',
    create_by VARCHAR(64) NULL COMMENT '创建人',
    create_time DATETIME NULL COMMENT '创建时间',
    update_by VARCHAR(64) NULL COMMENT '更新人',
    update_time DATETIME NULL COMMENT '更新时间',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自营进项发票';

CREATE INDEX idx_self_invoice_no ON self_input_invoice(invoice_no);
CREATE INDEX idx_self_invoice_supplier ON self_input_invoice(supplier_id);
CREATE INDEX idx_self_invoice_status ON self_input_invoice(status);
CREATE INDEX idx_self_invoice_bill ON self_input_invoice(bill_id);
