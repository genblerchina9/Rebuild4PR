-- 200_self_purchase_contract_upgrade.sql
-- P1: 采购合同升级 — 增加明细行和费用行

-- 1. 采购合同明细表
CREATE TABLE IF NOT EXISTS self_purchase_contract_item (
  id              bigint NOT NULL COMMENT '主键',
  contract_id     bigint NOT NULL COMMENT '合同ID',
  product_id      bigint DEFAULT NULL COMMENT '商品ID',
  product_code    varchar(64) DEFAULT NULL COMMENT '商品编码',
  sku_code        varchar(64) DEFAULT NULL COMMENT 'SKU编码',
  product_name    varchar(200) NOT NULL COMMENT '商品名称',
  specification   varchar(200) DEFAULT NULL COMMENT '规格',
  unit            varchar(20) DEFAULT NULL COMMENT '单位',
  retail_price    decimal(18,4) DEFAULT 0 COMMENT '零售价',
  purchase_price_tax    decimal(18,4) DEFAULT 0 COMMENT '采购价(含税)',
  purchase_price_no_tax decimal(18,4) DEFAULT 0 COMMENT '采购价(不含税)',
  tax_rate        decimal(5,2) DEFAULT NULL COMMENT '税率(%)',
  amount          decimal(18,4) NOT NULL DEFAULT 0 COMMENT '金额(含税)',
  remark          varchar(500) DEFAULT NULL COMMENT '备注',
  sort_order      int DEFAULT 0,
  create_by       varchar(64) DEFAULT NULL,
  create_time     datetime DEFAULT NULL,
  update_by       varchar(64) DEFAULT NULL,
  update_time     datetime DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购合同明细';

-- 2. 采购合同费用表
CREATE TABLE IF NOT EXISTS self_purchase_contract_fee (
  id                bigint NOT NULL COMMENT '主键',
  contract_id       bigint NOT NULL COMMENT '合同ID',
  fee_category      varchar(50) DEFAULT NULL COMMENT '费用类别',
  fee_name          varchar(100) NOT NULL COMMENT '费用名称',
  sign_company_id   bigint DEFAULT NULL COMMENT '签约公司ID',
  sign_company_name varchar(200) DEFAULT NULL COMMENT '签约公司名称',
  charge_method     varchar(50) DEFAULT NULL COMMENT '计费方式',
  amount            decimal(18,4) NOT NULL DEFAULT 0 COMMENT '金额',
  start_month       varchar(7) DEFAULT NULL COMMENT '开始月份',
  end_month         varchar(7) DEFAULT NULL COMMENT '结束月份',
  received          int DEFAULT 0 COMMENT '已收',
  payment_method    varchar(50) DEFAULT NULL COMMENT '付款方式',
  fee_rate          decimal(8,4) DEFAULT NULL COMMENT '费率',
  fee_bearer        varchar(50) DEFAULT NULL COMMENT '费用承担方',
  bearer_ratio      decimal(8,4) DEFAULT NULL COMMENT '承担比例',
  remark            varchar(500) DEFAULT NULL COMMENT '备注',
  sort_order        int DEFAULT 0,
  create_by         varchar(64) DEFAULT NULL,
  create_time       datetime DEFAULT NULL,
  update_by         varchar(64) DEFAULT NULL,
  update_time       datetime DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购合同费用';

-- 3. 采购合同主表增加字段
ALTER TABLE self_purchase_contract
  ADD COLUMN manual_no       varchar(50) DEFAULT NULL COMMENT '手工编号' AFTER remark,
  ADD COLUMN sign_date       date DEFAULT NULL COMMENT '签订日期' AFTER manual_no,
  ADD COLUMN special_terms   text DEFAULT NULL COMMENT '特别条款' AFTER sign_date,
  ADD COLUMN sign_department varchar(100) DEFAULT NULL COMMENT '签订部门' AFTER special_terms,
  ADD COLUMN sign_user_id    bigint DEFAULT NULL COMMENT '签订人ID' AFTER sign_department,
  ADD COLUMN sign_user_name  varchar(64) DEFAULT NULL COMMENT '签订人姓名' AFTER sign_user_id,
  ADD COLUMN sign_company_ids varchar(500) DEFAULT NULL COMMENT '签约公司IDs' AFTER sign_user_name,
  ADD COLUMN sign_company    varchar(500) DEFAULT NULL COMMENT '签约公司' AFTER sign_company_ids,
  ADD COLUMN dept_ids        varchar(500) DEFAULT NULL COMMENT '部门IDs' AFTER sign_company,
  ADD COLUMN sale_dept_id    bigint DEFAULT NULL COMMENT '销售部门ID' AFTER dept_ids,
  ADD COLUMN sale_dept_name  varchar(100) DEFAULT NULL COMMENT '销售部门名称' AFTER sale_dept_id;

-- 4. 采购合同增加业态/分类/品牌字段
ALTER TABLE self_purchase_contract
  ADD COLUMN business_type  varchar(50) DEFAULT NULL COMMENT '经营业态' AFTER supplier_name,
  ADD COLUMN category_id   bigint DEFAULT NULL COMMENT '经营分类ID' AFTER business_type,
  ADD COLUMN category_name varchar(100) DEFAULT NULL COMMENT '经营分类名称' AFTER category_id,
  ADD COLUMN brand_ids     varchar(500) DEFAULT NULL COMMENT '品牌IDs(JSON数组)' AFTER category_name,
  ADD COLUMN main_brand_id bigint DEFAULT NULL COMMENT '主品牌ID' AFTER brand_ids,
  ADD COLUMN main_brand    varchar(100) DEFAULT NULL COMMENT '主品牌名称' AFTER main_brand_id;
