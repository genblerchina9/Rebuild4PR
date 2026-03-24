-- 修复手动创建账单缺少周期的问题
-- 从关联的月度费用记录中获取 yearMonth，更新到账单的 period_start 和 period_end

UPDATE contract_payment_plan p
INNER JOIN (
    SELECT payment_plan_id, MIN(`year_month`) as min_year_month
    FROM contract_monthly_fee
    WHERE payment_plan_id IS NOT NULL
      AND `year_month` IS NOT NULL
      AND `deleted` = 0
    GROUP BY payment_plan_id
) f ON p.id = f.payment_plan_id
SET
    p.period_start = STR_TO_DATE(CONCAT(f.min_year_month, '-01'), '%Y-%m-%d'),
    p.period_end = STR_TO_DATE(CONCAT(f.min_year_month, '-01'), '%Y-%m-%d')
WHERE p.bill_no IS NOT NULL
  AND p.period_start IS NULL
  AND p.`deleted` = 0;

-- 验证修复结果
SELECT id, bill_no, period_start, period_end, fee_source
FROM contract_payment_plan
WHERE bill_no IS NOT NULL
  AND period_start IS NULL
  AND `deleted` = 0
LIMIT 10;
