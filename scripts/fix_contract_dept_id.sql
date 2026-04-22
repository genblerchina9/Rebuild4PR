-- 修复合同签约部门：dept_id=2(总部) → dept_id=1102(北京万达广场招商部)
UPDATE merchant_contract SET dept_id = 1102 WHERE dept_id = 2 AND deleted = 0;

-- 验证
SELECT id, contract_no, dept_id FROM merchant_contract WHERE deleted = 0 ORDER BY id;
