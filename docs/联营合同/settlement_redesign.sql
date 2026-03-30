-- ============================================================
-- 保底结算规则重设计 - 去掉多档制，改为时间段+月度分解
-- ============================================================

-- 1. 删旧建新 joint_guarantee_period
DROP TABLE IF EXISTS joint_guarantee_period;
CREATE TABLE joint_guarantee_period (
    id BIGINT PRIMARY KEY COMMENT '主键',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    period_index INT NOT NULL COMMENT '时间段序号',
    start_date DATE COMMENT '开始日期',
    end_date DATE COMMENT '结束日期',
    monthly_guarantee_sales DECIMAL(15,2) DEFAULT 0 COMMENT '月保底销售',
    guarantee_rate DECIMAL(5,2) DEFAULT 0 COMMENT '保底扣率(%)',
    preset_monthly_gross_profit DECIMAL(15,2) DEFAULT 0 COMMENT '预设月保底毛利',
    actual_monthly_gross_profit DECIMAL(15,2) DEFAULT 0 COMMENT '实际月保底毛利',
    total_guarantee DECIMAL(15,2) DEFAULT 0 COMMENT '总保底',
    total_gross_profit DECIMAL(15,2) DEFAULT 0 COMMENT '总毛利',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_contract_id (contract_id)
) COMMENT='联营保底区段（时间段）';

-- 2. 删旧建新 joint_guarantee_monthly
DROP TABLE IF EXISTS joint_guarantee_monthly;
CREATE TABLE joint_guarantee_monthly (
    id BIGINT PRIMARY KEY COMMENT '主键',
    contract_id BIGINT NOT NULL COMMENT '合同ID',
    period_id BIGINT COMMENT '所属区段ID',
    period_index INT COMMENT '所属区段序号',
    settle_month VARCHAR(6) NOT NULL COMMENT '年月YYYYMM',
    month_index INT COMMENT '月份序号',
    guaranteed_sales DECIMAL(15,2) DEFAULT 0 COMMENT '保底销售',
    guaranteed_gross_profit DECIMAL(15,2) DEFAULT 0 COMMENT '保底毛利',
    actual_sales DECIMAL(15,2) DEFAULT 0 COMMENT '实际总销售',
    cash_sales DECIMAL(15,2) DEFAULT 0 COMMENT '现金销售',
    wechat_sales DECIMAL(15,2) DEFAULT 0 COMMENT '微信销售',
    alipay_sales DECIMAL(15,2) DEFAULT 0 COMMENT '支付宝销售',
    bank_sales DECIMAL(15,2) DEFAULT 0 COMMENT '银行卡销售',
    other_sales DECIMAL(15,2) DEFAULT 0 COMMENT '其他销售',
    period_settled TINYINT(1) DEFAULT 0 COMMENT '区间清算标记',
    cumulative_settled TINYINT(1) DEFAULT 0 COMMENT '累计清算标记',
    guarantee_met TINYINT(1) DEFAULT 0 COMMENT '是否达成保底',
    total_commission DECIMAL(15,2) DEFAULT 0 COMMENT '总分成',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_contract_id (contract_id),
    KEY idx_period_id (period_id),
    KEY idx_settle_month (settle_month)
) COMMENT='联营保底月度分解';

-- 3. 移除 JointContract 表中不再需要的字段
ALTER TABLE joint_contract DROP COLUMN guarantee_tiers;
ALTER TABLE joint_contract DROP COLUMN target_tiers;
