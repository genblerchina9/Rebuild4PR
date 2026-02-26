-- 合同月度费用分解表：新增递增类型、月度起止日期字段
ALTER TABLE contract_monthly_fee
  ADD COLUMN increase_type VARCHAR(20) DEFAULT NULL COMMENT '递增类型(PERCENT/FIXED)' AFTER increase_rate,
  ADD COLUMN month_start_date DATE DEFAULT NULL COMMENT '月度起始日期' AFTER `year_month`,
  ADD COLUMN month_end_date DATE DEFAULT NULL COMMENT '月度截止日期' AFTER month_start_date;
