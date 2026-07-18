-- ========================================
-- 联营合同历史数据修复：补充收费主体
-- 执行前请先备份数据库
-- ========================================

-- 第1步：给 joint_contract_deposit 表增加 sign_company 字段
ALTER TABLE joint_contract_deposit
  ADD COLUMN sign_company_id BIGINT NULL COMMENT '收费主体ID' AFTER fee_name,
  ADD COLUMN sign_company_name VARCHAR(200) NULL COMMENT '收费主体名称' AFTER sign_company_id;

-- 第2步：给 joint_payment_fee 表增加 sign_company 字段
ALTER TABLE joint_payment_fee
  ADD COLUMN sign_company_id BIGINT NULL COMMENT '收费主体ID' AFTER payment_method,
  ADD COLUMN sign_company_name VARCHAR(200) NULL COMMENT '收费主体名称' AFTER sign_company_id;

-- 第3步：用同合同 fee_item 的 sign_company 回填 deposit
-- 逻辑：取该合同 fee_item 表中出现最多的 sign_company_id（主收费主体）
UPDATE joint_contract_deposit d
INNER JOIN (
  SELECT contract_id, sign_company_id, sign_company_name
  FROM joint_contract_fee_item fi1
  WHERE deleted = 0
  AND sign_company_id IS NOT NULL
  GROUP BY contract_id, sign_company_id, sign_company_name
) fi ON d.contract_id = fi.contract_id
SET d.sign_company_id = fi.sign_company_id,
    d.sign_company_name = fi.sign_company_name
WHERE d.deleted = 0
  AND d.sign_company_id IS NULL;

-- 第4步：用同合同 fee_item 的 sign_company 回填 payment_fee
UPDATE joint_payment_fee pf
INNER JOIN (
  SELECT contract_id, sign_company_id, sign_company_name
  FROM joint_contract_fee_item fi1
  WHERE deleted = 0
  AND sign_company_id IS NOT NULL
  GROUP BY contract_id, sign_company_id, sign_company_name
) fi ON pf.contract_id = fi.contract_id
SET pf.sign_company_id = fi.sign_company_id,
    pf.sign_company_name = fi.sign_company_name
WHERE pf.deleted = 0
  AND pf.sign_company_id IS NULL;

-- 第5步：验证结果
-- SELECT 'deposit' as tbl, COUNT(*) as total, SUM(CASE WHEN sign_company_id IS NOT NULL THEN 1 ELSE 0 END) as filled FROM joint_contract_deposit WHERE deleted = 0
-- UNION ALL
-- SELECT 'payment_fee', COUNT(*), SUM(CASE WHEN sign_company_id IS NOT NULL THEN 1 ELSE 0 END) FROM joint_payment_fee WHERE deleted = 0;
