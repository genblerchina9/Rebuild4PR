-- =============================================================
-- Phase 0-A · Task 11
-- merchant_product 加自营业务字段
-- 老数据全部默认 business_mode=JOINT, manage_inventory=0, costing_method=NULL
-- 注：merchant_product 已有 4 个细分税率字段（customs/consumption/input/output_tax_rate），
-- 故不新增 default_tax_rate，本期取 output_tax_rate 作为默认税率参考
-- =============================================================

ALTER TABLE merchant_product
    ADD COLUMN business_mode VARCHAR(16) NOT NULL DEFAULT 'JOINT'
        COMMENT '业务模式：JOINT 联营 / SELF_OP 自营 / LEASE_UNIFIED 租赁统一收银',
    ADD COLUMN dept_id BIGINT NULL
        COMMENT '商品归属管理部门ID（双线管理-业务线）',
    ADD COLUMN purchase_price DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '参考进价（自营必填，联营可选）',
    ADD COLUMN retail_price DECIMAL(18,4) NULL DEFAULT NULL
        COMMENT '标准零售价（自营必填，联营可选）',
    ADD COLUMN manage_inventory TINYINT NOT NULL DEFAULT 0
        COMMENT '是否管理库存：0 否 / 1 是（自营=1，联营=0）',
    ADD COLUMN costing_method VARCHAR(8) NULL DEFAULT NULL
        COMMENT '核算方式：FIFO 先进先出 / WA 加权移动平均（自营必填，联营 NULL）';

ALTER TABLE merchant_product
    ADD INDEX idx_product_business_mode (business_mode),
    ADD INDEX idx_product_dept (dept_id);
