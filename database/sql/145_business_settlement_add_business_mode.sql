-- =============================================================
-- Phase 0-B · Task 8
-- business_settlement 加 business_mode 字段
-- 老数据全部默认 JOINT（迄今所有结算单都是联营月结）
-- spec §2.3.7：覆盖联营月结、代销月结、统一收银月结
-- =============================================================

ALTER TABLE business_settlement
    ADD COLUMN business_mode VARCHAR(16) NOT NULL DEFAULT 'JOINT'
        COMMENT '业务模式：JOINT 联营 / CONSIGNMENT 代销 / LEASE_UNIFIED 租赁统一收银'
        AFTER org_id;

ALTER TABLE business_settlement
    ADD INDEX idx_settlement_business_mode (business_mode);
