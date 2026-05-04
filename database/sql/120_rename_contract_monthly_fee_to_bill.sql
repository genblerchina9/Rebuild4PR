-- =============================================================
-- Phase 0-A · Task 3
-- 重命名 contract_monthly_fee → bill
-- 索引/外键/触发器随表迁移
-- =============================================================

-- 重命名表
RENAME TABLE contract_monthly_fee TO bill;

-- 验证（执行后人工 SELECT COUNT(*) FROM bill 确认数据完整迁移）
