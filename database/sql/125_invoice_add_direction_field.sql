-- =============================================================
-- Phase 0-A · Task 8（实施时调整：plan 原说 invoice_type=OUTPUT/INPUT，
-- 但 bill_invoice_record/request 已有 invoice_type 表示"红/蓝票"，
-- 改用新字段 direction 表达 销项/进项）
-- 对应 spec §2.3.6（含义不变：本期统一域 invoice 加方向）
-- =============================================================

ALTER TABLE bill_invoice_record
    ADD COLUMN direction VARCHAR(8) NOT NULL DEFAULT 'OUTPUT'
        COMMENT '发票方向：OUTPUT 销项（商场→对方）/ INPUT 进项（对方→商场）'
        AFTER invoice_type;

ALTER TABLE bill_invoice_record
    ADD INDEX idx_invoice_direction (direction);
