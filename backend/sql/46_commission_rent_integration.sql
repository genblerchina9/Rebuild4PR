-- 扣点租金计算集成：contract_monthly_fee 增加扣点相关字段
-- 用于记录扣点租金计算过程中的销售额、扣点金额、固定租金部分等信息

ALTER TABLE contract_monthly_fee
  ADD COLUMN rent_calc_type VARCHAR(32) DEFAULT NULL COMMENT '租金计算类型(FIXED/COMMISSION/FIXED_COMMISSION/GUARANTEED_HIGHER)' AFTER calc_type,
  ADD COLUMN sales_amount DECIMAL(14,2) DEFAULT NULL COMMENT '当月已审核销售额' AFTER rent_calc_type,
  ADD COLUMN commission_amount DECIMAL(12,2) DEFAULT NULL COMMENT '扣点金额' AFTER sales_amount,
  ADD COLUMN fixed_rent_amount DECIMAL(12,2) DEFAULT NULL COMMENT '固定租金部分' AFTER commission_amount,
  ADD COLUMN guaranteed_amount DECIMAL(12,2) DEFAULT NULL COMMENT '保底金额' AFTER fixed_rent_amount,
  ADD COLUMN commission_settled TINYINT(1) DEFAULT 0 COMMENT '扣点是否已结算(0待销售数据 1已结算)' AFTER guaranteed_amount;
