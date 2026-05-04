-- =============================================================
-- Phase 1-B · Task 1
-- 进项发票表
-- =============================================================

CREATE TABLE IF NOT EXISTS input_invoice (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    invoice_no VARCHAR(50) NOT NULL COMMENT '发票号码',
    invoice_code VARCHAR(50) DEFAULT NULL COMMENT '发票代码',

    -- 发票类别
    invoice_category VARCHAR(20) NOT NULL DEFAULT 'SPECIAL' COMMENT '发票类别：ORDINARY-普票/SPECIAL-专票',

    -- 开票方信息
    partner_id BIGINT NOT NULL COMMENT '开票方ID（商户/供应商 merchant_info.id）',
    seller_name VARCHAR(100) DEFAULT NULL COMMENT '开票方名称',
    seller_tax_no VARCHAR(30) DEFAULT NULL COMMENT '开票方税号',

    -- 金额信息（含税/去税四字段）
    gross_amount DECIMAL(12,2) NOT NULL COMMENT '价税合计（含税额）',
    tax_rate DECIMAL(5,4) NOT NULL COMMENT '税率',
    tax_amount DECIMAL(12,2) NOT NULL COMMENT '税额',
    net_amount DECIMAL(12,2) NOT NULL COMMENT '不含税金额（去税额）',

    -- 关联业务
    business_mode VARCHAR(20) NOT NULL DEFAULT 'JOINT' COMMENT '业务模式：JOINT-联营',
    dept_id BIGINT DEFAULT NULL COMMENT '业务管理部门ID',
    contract_id BIGINT DEFAULT NULL COMMENT '关联合同ID',
    bill_id BIGINT DEFAULT NULL COMMENT '关联应付账单ID',

    -- 发票日期
    invoice_date DATE NOT NULL COMMENT '开票日期',

    -- 核验信息
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态：DRAFT-待核验/VERIFIED-已核验/DISCREPANCY-差异',
    verify_result VARCHAR(20) DEFAULT NULL COMMENT '核验结果：MATCH-匹配/MISMATCH-不匹配',
    verify_comment VARCHAR(500) DEFAULT NULL COMMENT '核验备注',
    verified_by VARCHAR(64) DEFAULT NULL COMMENT '核验人',
    verified_time DATETIME DEFAULT NULL COMMENT '核验时间',

    -- 发票影像
    image_url VARCHAR(500) DEFAULT NULL COMMENT '发票影像URL',

    -- 备注
    remark VARCHAR(500) DEFAULT NULL COMMENT '备注',

    -- 系统字段
    create_by VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT NULL COMMENT '更新者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    PRIMARY KEY (id),
    INDEX idx_partner (partner_id),
    INDEX idx_status (status),
    INDEX idx_bill (bill_id),
    INDEX idx_date (invoice_date),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='进项发票';