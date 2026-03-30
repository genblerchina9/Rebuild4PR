-- ============================================================
-- 结算区段三模式适配 + 多档保底 + 阶梯扣率
-- ============================================================

-- 1. joint_guarantee_period 增加档数和JSON列
ALTER TABLE joint_guarantee_period ADD COLUMN tier_count INT DEFAULT 1 COMMENT '保底档数' AFTER total_gross_profit;
ALTER TABLE joint_guarantee_period ADD COLUMN tiers_json TEXT COMMENT '多档数据JSON' AFTER tier_count;

-- 2. joint_guarantee_monthly 增加扣率列和JSON列
ALTER TABLE joint_guarantee_monthly ADD COLUMN rate DECIMAL(5,2) DEFAULT 0 COMMENT '扣率(%)' AFTER guaranteed_gross_profit;
ALTER TABLE joint_guarantee_monthly ADD COLUMN tiers_json TEXT COMMENT '多档月度数据JSON' AFTER rate;

-- 3. joint_commission_rate 拆分销售额区间
ALTER TABLE joint_commission_rate ADD COLUMN tier_amount_start DECIMAL(15,2) DEFAULT 0 COMMENT '销售金额起' AFTER tier_amount;
ALTER TABLE joint_commission_rate ADD COLUMN tier_amount_end DECIMAL(15,2) DEFAULT 0 COMMENT '销售金额止' AFTER tier_amount_start;
ALTER TABLE joint_commission_rate DROP COLUMN tier_amount;
