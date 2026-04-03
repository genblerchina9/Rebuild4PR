-- Fix data loss: add missing columns and tables for joint contract module
-- Execute this SQL manually on the database

-- 1. Add missing columns to joint_contract
ALTER TABLE joint_contract
    ADD COLUMN brand_ids VARCHAR(500) COMMENT '品牌ID列表(JSON数组)' AFTER main_brand,
    ADD COLUMN main_brand_id BIGINT COMMENT '主品牌ID' AFTER brand_ids,
    ADD COLUMN sign_company_ids VARCHAR(500) COMMENT '签约公司ID列表(JSON数组)' AFTER sign_user_name,
    ADD COLUMN sign_company VARCHAR(500) COMMENT '签约公司名称(逗号分隔)' AFTER sign_company_ids;

-- 2. Add bearer_ratio column to joint_payment_fee (frontend sends it but table lacks it)
ALTER TABLE joint_payment_fee
    ADD COLUMN bearer_ratio DECIMAL(5,2) DEFAULT 100.00 COMMENT '承担比例(%)' AFTER fee_bearer;

-- 3. Create deposit table
CREATE TABLE IF NOT EXISTS joint_contract_deposit (
    id BIGINT PRIMARY KEY COMMENT '主键ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    deposit_type VARCHAR(50) NOT NULL COMMENT '保证金类型',
    fee_name VARCHAR(100) COMMENT '费用名称',
    amount DECIMAL(12,2) DEFAULT 0 COMMENT '金额',
    received TINYINT DEFAULT 0 COMMENT '是否已收: 0-未收, 1-已收',
    deleted TINYINT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_contract_id (contract_id)
) COMMENT '联营合同保证金';

-- 4. Create fee item table
CREATE TABLE IF NOT EXISTS joint_contract_fee_item (
    id BIGINT PRIMARY KEY COMMENT '主键ID',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    fee_name VARCHAR(100) NOT NULL COMMENT '费用名称',
    charge_method VARCHAR(30) DEFAULT 'FIXED_MONTHLY' COMMENT '收费方式: FIXED_MONTHLY/FIXED_DAILY/FIXED_ONE_TIME/SALES_RATIO',
    amount DECIMAL(12,2) DEFAULT 0 COMMENT '金额/比例',
    start_month VARCHAR(7) COMMENT '开始月份(YYYY-MM)',
    end_month VARCHAR(7) COMMENT '结束月份(YYYY-MM)',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_contract_id (contract_id)
) COMMENT '联营合同费用项目';
