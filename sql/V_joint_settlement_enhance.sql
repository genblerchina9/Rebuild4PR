-- ============================================================
-- 联营结算单详情改造 - 数据库变更
-- 日期: 2026-05-02
-- ============================================================

-- T1: base_fee_item 加费用属性和收款方式
ALTER TABLE base_fee_item
  ADD COLUMN fee_attribute VARCHAR(20) NOT NULL DEFAULT 'FEE' COMMENT '费用属性：COST-记成本/FEE-记费用' AFTER tax_rate;

ALTER TABLE base_fee_item
  ADD COLUMN collection_method VARCHAR(20) NOT NULL DEFAULT 'DEDUCT' COMMENT '收款方式：DEDUCT-账扣/CASH-现金' AFTER fee_attribute;

-- T2: 新建联营结算商品明细表
CREATE TABLE IF NOT EXISTS joint_settlement_item (
  id                  BIGINT        NOT NULL COMMENT '主键ID',
  settlement_id       BIGINT        NOT NULL COMMENT '关联结算单ID',
  product_id          BIGINT        NULL     COMMENT '商品ID',
  product_code        VARCHAR(50)   NULL     COMMENT '商品编码(快照)',
  product_name        VARCHAR(200)  NULL     COMMENT '商品名称(快照)',
  sales_dept          VARCHAR(100)  NULL     COMMENT '销售部门',
  sales_quantity      DECIMAL(18,4) NULL     COMMENT '销售数量',
  sales_amount        DECIMAL(18,2) NULL     COMMENT '销售金额',
  discount_amount     DECIMAL(18,2) NULL DEFAULT 0 COMMENT '折扣金额',
  coupon_amount       DECIMAL(18,2) NULL DEFAULT 0 COMMENT '用券金额',
  commission_rate     DECIMAL(6,2)  NULL     COMMENT '扣率(%)',
  taxed_settlement    DECIMAL(18,2) NULL     COMMENT '含税结算金额',
  tax_rate            DECIMAL(6,4)  NULL     COMMENT '税率',
  tax_amount          DECIMAL(18,2) NULL     COMMENT '税金',
  untaxed_settlement  DECIMAL(18,2) NULL     COMMENT '去税结算金额',
  create_time         DATETIME      NULL     COMMENT '创建时间',
  PRIMARY KEY (id),
  INDEX idx_settlement_id (settlement_id),
  INDEX idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营结算商品明细';

-- T3: 新建联营结算费用明细表
CREATE TABLE IF NOT EXISTS joint_settlement_fee (
  id                  BIGINT        NOT NULL COMMENT '主键ID',
  settlement_id       BIGINT        NOT NULL COMMENT '关联结算单ID',
  fee_item_id         BIGINT        NULL     COMMENT '费用项目ID',
  fee_item_code       VARCHAR(50)   NULL     COMMENT '费用编码(快照)',
  fee_item_name       VARCHAR(200)  NULL     COMMENT '费用名称(快照)',
  fee_attribute       VARCHAR(20)   NOT NULL DEFAULT 'FEE' COMMENT '费用属性: COST/FEE',
  collection_method   VARCHAR(20)   NOT NULL DEFAULT 'DEDUCT' COMMENT '收款方式: DEDUCT/CASH',
  fee_description     VARCHAR(500)  NULL     COMMENT '费用说明',
  amount              DECIMAL(18,2) NULL     COMMENT '费用金额',
  affects_payable     TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否影响应付',
  create_time         DATETIME      NULL     COMMENT '创建时间',
  PRIMARY KEY (id),
  INDEX idx_settlement_id (settlement_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营结算费用明细';
