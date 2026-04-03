-- ============================================================
-- 科目对照多维度扩展 - 增加mapping_type字段和sign_company_id字段
-- 在42_fix_finance_subject.sql之后执行
-- ============================================================

-- 1. 增加对照类型字段
ALTER TABLE finance_subject
ADD COLUMN mapping_type VARCHAR(20) NOT NULL DEFAULT 'FEE_ITEM' COMMENT '对照类型(FEE_ITEM=费用项/SUPPLIER=往来单位/SUPPLIER_CHANNEL=往来单位按门店)'
AFTER erp_type;

-- 2. 增加签约公司ID字段
ALTER TABLE finance_subject
ADD COLUMN sign_company_id BIGINT DEFAULT NULL COMMENT '签约公司ID'
AFTER channel_id;

-- 3. 将已有数据的mapping_type设为FEE_ITEM
UPDATE finance_subject SET mapping_type = 'FEE_ITEM' WHERE mapping_type = 'FEE_ITEM';

-- 4. 增加mapping_type索引
ALTER TABLE finance_subject
ADD INDEX idx_mapping_type (mapping_type);
