-- =============================================================
-- Phase 0-D · Task 1
-- vc_voucher_def 加 biz_event_type 字段
-- 用于将凭证定义与 §2.8 的 12 类业务事件关联
-- =============================================================

ALTER TABLE vc_voucher_def
    ADD COLUMN biz_event_type VARCHAR(50) NULL DEFAULT NULL
        COMMENT '业务事件类型（对应 VoucherEventType 枚举，如 SELF_PURCHASE_IN、JOINT_MONTHLY_SETTLE 等）'
        AFTER group_field;

ALTER TABLE vc_voucher_def
    ADD UNIQUE INDEX uk_biz_event_type (biz_event_type);