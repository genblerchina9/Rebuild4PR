-- =============================================================
-- Phase 0-C · Task 1
-- sales_record 加 dept_id 字段
-- spec §6.2：业务单据双标签，物理线 + 业务线并行
-- 老数据 dept_id 默认 NULL（后续 Task 3 回填）
-- =============================================================

ALTER TABLE sales_record
    ADD COLUMN dept_id BIGINT NULL DEFAULT NULL
        COMMENT '业务部门ID（与 org_id/shop_id 物理线并行，双线管理）'
        AFTER store_id;

ALTER TABLE sales_record
    ADD INDEX idx_sales_record_dept (dept_id);
