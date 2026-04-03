-- ============================================================
-- 科目对照表补充字段 - 供应商维度、门店维度扩展
-- ============================================================

ALTER TABLE finance_subject
    ADD COLUMN `fee_item_code` VARCHAR(100) DEFAULT '' COMMENT '费用项编码',
    ADD COLUMN `supplier_code` VARCHAR(50) DEFAULT '' COMMENT '供应商编码',
    ADD COLUMN `supplier_name` VARCHAR(100) DEFAULT '' COMMENT '供应商名称',
    ADD COLUMN `channel_code` VARCHAR(50) DEFAULT '' COMMENT '门店编码',
    ADD COLUMN `channel_name` VARCHAR(100) DEFAULT '' COMMENT '门店名称',
    ADD COLUMN `sign_company_name` VARCHAR(100) DEFAULT '' COMMENT '签约公司名称';
