-- 182_report_export_log_ddl.sql
-- Phase 3-C: 报表导出审计表 (已存在 report_export_log 表，本文件仅作记录)
-- 现有表字段: id, report_id, filter_json, export_format, row_count, exported_by, exported_time, client_ip
-- 复用现有表，report_id 使用 R13~R19 编码
SELECT 1;
