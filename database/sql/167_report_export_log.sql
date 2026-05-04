-- =============================================================
-- Phase 1-C · Task 2
-- 报表导出审计日志表
-- =============================================================

CREATE TABLE IF NOT EXISTS report_export_log (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    report_id VARCHAR(20) NOT NULL COMMENT '报表编号：R1~R23',
    filter_json TEXT COMMENT '筛选条件JSON',
    export_format VARCHAR(10) NOT NULL DEFAULT 'XLSX' COMMENT '导出格式：XLSX/CSV/PDF',
    row_count INT DEFAULT 0 COMMENT '导出数据行数',
    exported_by VARCHAR(64) NOT NULL COMMENT '导出人',
    exported_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '导出时间',
    client_ip VARCHAR(50) DEFAULT NULL COMMENT '客户端IP',
    PRIMARY KEY (id),
    INDEX idx_report (report_id),
    INDEX idx_exported_by (exported_by),
    INDEX idx_exported_time (exported_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报表导出审计日志';
