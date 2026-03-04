-- ============================================================
-- 29_sales_report_upgrade.sql
-- 商户销售上报管理增强 - 数据库升级脚本
-- 1. 新增周期类型支持（按天/按月）
-- 2. 新增上报日期字段（按天上报时使用）
-- 3. 新增附件JSON字段
-- 4. 调整唯一约束以支持不同周期类型
-- ============================================================

USE mall_manage_system;

-- ============================================================
-- 1. 新增字段
-- ============================================================

-- 新增周期类型字段
ALTER TABLE merchant_sales_report
  ADD COLUMN period_type VARCHAR(10) NOT NULL DEFAULT 'MONTHLY' COMMENT '周期类型: DAILY按天 / MONTHLY按月' AFTER report_month;

-- 新增上报日期字段（按天时使用）
ALTER TABLE merchant_sales_report
  ADD COLUMN report_date DATE DEFAULT NULL COMMENT '上报日期(按天时使用)' AFTER period_type;

-- 新增附件JSON字段
ALTER TABLE merchant_sales_report
  ADD COLUMN attachments TEXT DEFAULT NULL COMMENT '附件JSON' AFTER sales_amount;

-- ============================================================
-- 2. 调整唯一约束
-- ============================================================

-- 删除旧的唯一约束（按月唯一）
DROP INDEX uk_merchant_month ON merchant_sales_report;

-- 新增复合唯一约束（按周期类型分别约束）
-- MONTHLY: merchant_id + report_month + deleted 唯一
-- DAILY: merchant_id + report_date + deleted 唯一
CREATE UNIQUE INDEX uk_merchant_period ON merchant_sales_report (
  merchant_id,
  report_month,
  report_date,
  period_type,
  deleted
);
