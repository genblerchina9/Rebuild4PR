-- ============================================================
-- 每月结算区间 + 提前结算日
-- ============================================================

-- 1. joint_contract: 修改 settlement_day 默认值为31(月末)，新增 advance_settlement_days
ALTER TABLE joint_contract MODIFY COLUMN settlement_day INT DEFAULT 31 COMMENT '每月结算日(1-30,31=月末)';
ALTER TABLE joint_contract ADD COLUMN advance_settlement_days VARCHAR(50) DEFAULT NULL COMMENT '提前结算日(逗号分隔,如10,20)' AFTER settlement_day;

-- 2. joint_settlement: 新增区段字段
ALTER TABLE joint_settlement ADD COLUMN segment_index INT DEFAULT 1 COMMENT '区段序号(从1开始)' AFTER settlement_month;
ALTER TABLE joint_settlement ADD COLUMN segment_count INT DEFAULT 1 COMMENT '当月总区段数' AFTER segment_index;
