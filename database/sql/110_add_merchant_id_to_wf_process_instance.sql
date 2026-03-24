-- 110_add_merchant_id_to_wf_process_instance.sql
-- 为 wf_process_instance 表添加 merchant_id 字段，支持工作流通知解析商户收件人

-- 添加商户ID字段
ALTER TABLE wf_process_instance
ADD COLUMN IF NOT EXISTS merchant_id BIGINT DEFAULT NULL
COMMENT '商户ID（用于工作流通知解析商户收件人）'
AFTER current_node_name;

-- 为已有记录补充商户ID（根据 business_type 和 business_id 关联查询）
-- 账单业务：通过 contract_id 关联 merchant_contract 表
UPDATE wf_process_instance p
INNER JOIN contract_payment_plan cpp ON p.business_type = 'BILL' AND p.business_id = cpp.id
INNER JOIN merchant_contract mc ON cpp.contract_id = mc.id
SET p.merchant_id = mc.merchant_id
WHERE p.merchant_id IS NULL AND mc.merchant_id IS NOT NULL;

-- 合同业务：直接关联 merchant_contract 表
UPDATE wf_process_instance p
INNER JOIN merchant_contract mc ON p.business_type = 'CONTRACT' AND p.business_id = mc.id
SET p.merchant_id = mc.merchant_id
WHERE p.merchant_id IS NULL AND mc.merchant_id IS NOT NULL;

-- 退场业务：通过 contract_id 关联
UPDATE wf_process_instance p
INNER JOIN contract_termination ct ON p.business_type = 'EXIT' AND p.business_id = ct.id
INNER JOIN merchant_contract mc ON ct.contract_id = mc.id
SET p.merchant_id = mc.merchant_id
WHERE p.merchant_id IS NULL AND mc.merchant_id IS NOT NULL;
