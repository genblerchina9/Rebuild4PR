-- =============================================================
-- Phase 0-C · Task 3
-- dept_id 历史数据回填
-- 策略：从 merchant_contract.dept_id 继承
-- =============================================================

-- 回填 sales_record.dept_id：从关联合同的责任部门继承
UPDATE sales_record sr
    INNER JOIN merchant_contract mc ON sr.contract_id = mc.id
SET sr.dept_id = mc.dept_id
WHERE sr.dept_id IS NULL
  AND mc.dept_id IS NOT NULL;

-- 回填 business_settlement.dept_id：从关联合同的责任部门继承
UPDATE business_settlement bs
    INNER JOIN merchant_contract mc ON bs.contract_id = mc.id
SET bs.dept_id = mc.dept_id
WHERE bs.dept_id IS NULL
  AND mc.dept_id IS NOT NULL;
