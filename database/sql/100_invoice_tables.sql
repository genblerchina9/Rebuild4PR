-- database/sql/100_invoice_tables.sql
-- =============================================
-- 数电票开票系统表
-- 创建日期: 2026-03-12
-- Phase: 数电票开票系统
-- =============================================

-- 1. 开票申请表
CREATE TABLE IF NOT EXISTS bill_invoice_request (
  id              BIGINT NOT NULL COMMENT '雪花ID',
  request_no      VARCHAR(32) NOT NULL UNIQUE COMMENT '申请编号',
  merchant_id     BIGINT NOT NULL COMMENT '商户ID',
  merchant_name   VARCHAR(100) COMMENT '商户名称（冗余）',

  -- 开票抬头信息（从商户档案快照）
  title_type      TINYINT COMMENT '1=企业 2=个人',
  buyer_name      VARCHAR(100) NOT NULL COMMENT '开票抬头',
  buyer_tax_no    VARCHAR(30) COMMENT '税号',
  buyer_phone     VARCHAR(20) COMMENT '电话',
  buyer_email     VARCHAR(100) COMMENT '邮箱',

  -- 交付方式
  deliver_type    VARCHAR(10) COMMENT '1=微信卡包 2=邮箱 1,2=两者',
  buyer_open_id   VARCHAR(100) COMMENT '微信OpenId',

  -- 金额汇总
  total_amount    DECIMAL(12,2) NOT NULL COMMENT '申请开票总金额',

  -- 状态
  status          VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/DONE/FAILED',
  remark          VARCHAR(500) COMMENT '备注',

  -- 通用字段
  create_by       VARCHAR(50) COMMENT '创建者',
  create_time     DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(50) COMMENT '更新者',
  update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted         TINYINT DEFAULT 0 COMMENT '删除标志',

  PRIMARY KEY (id),
  INDEX idx_merchant (merchant_id),
  INDEX idx_status (status),
  INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开票申请表';

-- 2. 申请-账单关联表
CREATE TABLE IF NOT EXISTS bill_invoice_request_item (
  id          BIGINT NOT NULL COMMENT '雪花ID',
  request_id  BIGINT NOT NULL COMMENT '申请ID',
  bill_id     BIGINT NOT NULL COMMENT '账单ID',
  bill_no     VARCHAR(32) COMMENT '账单编号（冗余）',
  amount      DECIMAL(12,2) COMMENT '该账单开票金额',

  PRIMARY KEY (id),
  UNIQUE KEY uk_bill (bill_id),
  INDEX idx_request (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开票申请明细表';

-- 3. 发票记录表
CREATE TABLE IF NOT EXISTS bill_invoice_record (
  id                  BIGINT NOT NULL COMMENT '雪花ID',
  record_no           VARCHAR(32) NOT NULL UNIQUE COMMENT '发票记录编号',
  request_id          BIGINT NOT NULL COMMENT '关联申请ID',

  -- 平台信息（多平台扩展核心）
  platform            VARCHAR(20) DEFAULT 'BAIWANG' COMMENT '开票平台: BAIWANG/...',
  platform_bill_no    VARCHAR(64) COMMENT '传给平台的业务单号（billNo）',
  platform_request_id VARCHAR(64) COMMENT '平台返回的requestId（排查用）',

  -- 发票信息
  invoice_type        VARCHAR(10) COMMENT '1=数电普票 2=数电专票',
  invoice_no          VARCHAR(50) COMMENT '发票号码',
  invoice_date        DATETIME COMMENT '开票日期',
  invoice_amount      DECIMAL(12,2) COMMENT '发票金额',
  pdf_url             VARCHAR(500) COMMENT '发票PDF地址',
  qr_code             VARCHAR(500) COMMENT '查验二维码',

  -- 红冲
  status              VARCHAR(20) DEFAULT 'ACTIVE' COMMENT 'ACTIVE/RED_FLUSHED',
  red_flush_reason    VARCHAR(200) COMMENT '红冲原因',
  red_flush_time      DATETIME COMMENT '红冲时间',
  red_flush_by        VARCHAR(50) COMMENT '红冲操作人',
  original_record_id  BIGINT COMMENT '被红冲的原发票记录ID',

  -- 通用字段
  create_by           VARCHAR(50) COMMENT '创建者',
  create_time         DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by           VARCHAR(50) COMMENT '更新者',
  update_time         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted             TINYINT DEFAULT 0 COMMENT '删除标志',

  PRIMARY KEY (id),
  INDEX idx_request (request_id),
  INDEX idx_invoice_no (invoice_no),
  INDEX idx_platform (platform)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票记录表';

-- 4. 账单审批流程定义（两级：营运经理 → 财务经理）
-- NOTE: wf_business_type table does not exist, commenting out
-- INSERT INTO wf_business_type (type_code, type_name, description, deleted)
-- VALUES ('BILL', '账单审批', '账单审批流程', 0)
-- ON DUPLICATE KEY UPDATE type_name = '账单审批';

-- 流程定义
INSERT INTO wf_process_definition (process_key, process_name, description, process_version, deleted)
VALUES ('BILL', '账单审批流程', '账单需要经过营运经理和财务经理两级审批', 1, 0)
ON DUPLICATE KEY UPDATE process_name = '账单审批流程';

-- NOTE: wf_node_config INSERT commented out due to incorrect column names
-- The actual schema differs from what was used here
-- INSERT INTO wf_node_config (process_key, node_key, node_name, node_type, sort_order, assignee_type, assignee_value, deleted)
-- VALUES
--   ('BILL', 'operation_review', '营运经理审核', 'APPROVAL', 1, 'ROLE', 'operation_manager', 0),
--   ('BILL', 'finance_review', '财务经理审核', 'APPROVAL', 2, 'ROLE', 'finance_manager', 0)
-- ON DUPLICATE KEY UPDATE node_name = VALUES(node_name);