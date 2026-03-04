-- =====================================================
-- 26_merchant_sales_report.sql
-- 商户销售上报表 - 新建
-- =====================================================

USE mall_manage_system;

CREATE TABLE IF NOT EXISTS merchant_sales_report (
    id BIGINT NOT NULL COMMENT '主键ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',
    shop_id BIGINT NOT NULL COMMENT '铺位ID',
    contract_id BIGINT DEFAULT NULL COMMENT '合同ID',
    report_month VARCHAR(7) NOT NULL COMMENT '上报月份（格式：YYYY-MM）',
    sales_amount DECIMAL(14,2) NOT NULL COMMENT '销售金额',
    report_type VARCHAR(20) NOT NULL DEFAULT 'OPERATION_PROXY' COMMENT '上报方式：OPERATION_PROXY营运代报/MERCHANT_SELF商户自报',
    reported_by VARCHAR(64) DEFAULT NULL COMMENT '上报人',
    report_time DATETIME DEFAULT NULL COMMENT '上报时间',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING待审核/APPROVED已通过/REJECTED已驳回',
    reviewer VARCHAR(64) DEFAULT NULL COMMENT '审核人',
    review_time DATETIME DEFAULT NULL COMMENT '审核时间',
    reject_reason TEXT COMMENT '驳回原因',
    remark TEXT COMMENT '备注',
    status_flag TINYINT DEFAULT 1 COMMENT '启用状态：0停用 1正常',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_merchant_month (merchant_id, report_month, deleted),
    KEY idx_shop_id (shop_id),
    KEY idx_report_month (report_month),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户销售上报表';
