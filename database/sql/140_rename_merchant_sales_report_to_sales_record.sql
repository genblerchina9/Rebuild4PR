-- =============================================================
-- Phase 0-B · Task 1
-- 重命名 merchant_sales_report → sales_record
-- spec §2.3.3：统一销售域命名（X1）
-- 索引、外键、触发器随表迁移
-- =============================================================
RENAME TABLE merchant_sales_report TO sales_record;
