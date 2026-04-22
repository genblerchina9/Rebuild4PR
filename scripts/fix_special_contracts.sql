-- 修复特殊合同的 contract_period 参数（与 merchant_contract 同步）

-- HT-B1F-003: GUARANTEED_HIGHER, commission_rate=8%, guaranteed_amount=15000
UPDATE contract_period SET
  commission_rate = 8.00,
  guaranteed_amount = 15000.00
WHERE id = 7000000000003000003;

-- HT-B1F-009: COMMISSION, commission_rate=15%
UPDATE contract_period SET
  commission_rate = 15.00
WHERE id = 7000000000003000009;

-- HT-3F-002: GUARANTEED_HIGHER, commission_rate=6%, guaranteed_amount=55000
UPDATE contract_period SET
  commission_rate = 6.00,
  guaranteed_amount = 55000.00
WHERE id = 7000000000003000020;
