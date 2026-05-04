-- =============================================================
-- Phase 0-B · Task 4
-- sales_record 加 store_id 字段（多门店管理）
-- 老数据：store_id 默认 NULL（未来由业务侧填写或从 org_id 派生）
-- 注：spec §2.3.3 同时要求 partner_id，已通过现有 merchant_id 满足，不重复加列
-- =============================================================

ALTER TABLE sales_record
    ADD COLUMN store_id BIGINT NULL DEFAULT NULL
        COMMENT '门店ID（与 org_id 配合使用，多门店报表聚合用）'
        AFTER org_id;

ALTER TABLE sales_record
    ADD INDEX idx_sales_record_store (store_id);
