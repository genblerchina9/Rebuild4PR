-- =====================================================
-- 修复 HT-B1F-010 数据问题
-- 1. contract_period: rent_unit 和 bill_generate_type 值修正
-- 2. contract_payment_plan: 补齐 period_num, bill_date, period_start, period_end
-- =====================================================

-- 1. 修复 contract_period 字段值
UPDATE contract_period SET
  rent_unit = 'SQM_MONTHLY',
  bill_generate_type = 'CURRENT'
WHERE id = 7000000000002000001;

-- 2. 修复 contract_payment_plan 缺失字段（逐月更新）
UPDATE contract_payment_plan SET
  period_num = 1,
  bill_date = plan_date,
  period_start = plan_date,
  period_end = LAST_DAY(plan_date)
WHERE contract_id = 8000000000000000022;
