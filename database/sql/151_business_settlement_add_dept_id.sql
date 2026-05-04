-- =============================================================
-- Phase 0-C · Task 2
-- business_settlement 加 dept_id 字段
-- spec §6.2：联营月结需同时记录业务线 dept_id
-- 老数据 dept_id 默认 NULL（后续 Task 3 回填）
-- =============================================================

ALTER TABLE business_settlement
    ADD COLUMN dept_id BIGINT NULL DEFAULT NULL
        COMMENT '业务部门ID（双线管理：物理线 shop_id + 业务线 dept_id）'
        AFTER business_mode;

ALTER TABLE business_settlement
    ADD INDEX idx_settlement_dept (dept_id);
