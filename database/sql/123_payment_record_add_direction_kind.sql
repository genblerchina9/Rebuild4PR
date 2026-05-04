-- =============================================================
-- Phase 0-A · Task 6
-- payment_record 加方向 / 种类 / 部门 字段
-- 老数据默认 IN
-- =============================================================

ALTER TABLE payment_record
    ADD COLUMN direction VARCHAR(8) NOT NULL DEFAULT 'IN'
        COMMENT '收付方向：IN 收款 / OUT 付款'
        AFTER status,
    ADD COLUMN payment_kind VARCHAR(16) NULL DEFAULT NULL
        COMMENT '收付种类：CASH/BANK/CHECK/OFFSET/OTHER'
        AFTER direction,
    ADD COLUMN dept_id BIGINT NULL
        COMMENT '业务管理部门ID（双线管理-业务线）'
        AFTER payment_kind;

ALTER TABLE payment_record
    ADD INDEX idx_payment_direction (direction),
    ADD INDEX idx_payment_dept (dept_id);
