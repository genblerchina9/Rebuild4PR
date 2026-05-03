-- =============================================================
-- Phase 0-A · Task 4
-- bill 加业务方向 / 来源 / 对手方 / 部门
-- 老数据全部默认 RECEIVABLE / LEASE_FEE
-- =============================================================

ALTER TABLE bill
    ADD COLUMN direction VARCHAR(16) NOT NULL DEFAULT 'RECEIVABLE'
        COMMENT '账单方向：RECEIVABLE 应收 / PAYABLE 应付'
        AFTER fee_type,
    ADD COLUMN bill_source VARCHAR(32) NOT NULL DEFAULT 'LEASE_FEE'
        COMMENT '账单来源：LEASE_FEE / JOINT_SETTLEMENT / SELF_PURCHASE / UNIFIED_CASHIER / OTHER'
        AFTER direction,
    ADD COLUMN partner_id BIGINT NULL
        COMMENT '对手方ID（统一档案 merchant_info.id；联营=商户 / 自营=供应商）'
        AFTER bill_source,
    ADD COLUMN dept_id BIGINT NULL
        COMMENT '业务管理部门ID（双线管理-业务线）'
        AFTER partner_id;

ALTER TABLE bill
    ADD INDEX idx_bill_direction_source (direction, bill_source),
    ADD INDEX idx_bill_partner (partner_id),
    ADD INDEX idx_bill_dept (dept_id);
