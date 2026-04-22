-- ================================================================
-- 销售上报表：新增终端号字段
-- ================================================================
ALTER TABLE merchant_sales_report
ADD COLUMN terminal_no VARCHAR(30) DEFAULT NULL COMMENT '终端号' AFTER source;
