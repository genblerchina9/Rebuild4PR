-- 保证金业务相关表
-- 执行时间：2026-03-23

-- 1. 保证金台账表
CREATE TABLE IF NOT EXISTS `merchant_deposit` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `deposit_no` VARCHAR(32) NOT NULL COMMENT '保证金编号',
  `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
  `merchant_name` VARCHAR(100) DEFAULT NULL COMMENT '商户名称（冗余）',
  `contract_id` BIGINT DEFAULT NULL COMMENT '关联合同ID（意向金为虚拟合同）',
  `contract_no` VARCHAR(32) DEFAULT NULL COMMENT '合同编号（冗余）',

  -- 类型与来源
  `deposit_type` VARCHAR(30) NOT NULL COMMENT '类型：RENT_DEPOSIT/PROPERTY_DEPOSIT/RENOVATION_DEPOSIT/UTILITY_DEPOSIT/INTENTION_DEPOSIT',
  `source_type` VARCHAR(30) NOT NULL COMMENT '来源：CONTRACT/RENOVATION/UTILITY/INTENTION/MANUAL',
  `source_id` BIGINT DEFAULT NULL COMMENT '来源单据ID',
  `source_no` VARCHAR(64) DEFAULT NULL COMMENT '来源单号',

  -- 金额
  `total_amount` DECIMAL(12,2) NOT NULL COMMENT '保证金总额',
  `deducted_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已扣除金额',
  `refunded_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已退还金额',
  `balance` DECIMAL(12,2) NOT NULL COMMENT '可用余额',

  -- 状态
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待收/COLLECTED已收/DEDUCTING扣款中/REFUNDING退款中/REFUNDED已退/CLOSED已结清',

  -- 收款信息
  `receive_date` DATE DEFAULT NULL COMMENT '收缴日期',
  `receive_method` VARCHAR(20) DEFAULT NULL COMMENT '收款方式：BANK_TRANSFER/CASH/CHECK/OTHER',
  `receive_voucher` VARCHAR(255) DEFAULT NULL COMMENT '收款凭证',
  `receive_by` VARCHAR(64) DEFAULT NULL COMMENT '收款人',
  `receipt_no` VARCHAR(64) DEFAULT NULL COMMENT '收据号',

  -- 意向金专用
  `is_intention` TINYINT DEFAULT 0 COMMENT '是否意向金：0否 1是',
  `intention_id` BIGINT DEFAULT NULL COMMENT '意向ID（意向金专用）',
  `converted_to_contract` TINYINT DEFAULT 0 COMMENT '是否已转正式合同：0否 1是',
  `converted_deposit_id` BIGINT DEFAULT NULL COMMENT '转换后的保证金ID',

  -- 备注
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',

  -- 通用字段
  `deleted` TINYINT NOT NULL DEFAULT 0,
  `create_by` VARCHAR(64) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_by` VARCHAR(64) DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_deposit_no` (`deposit_no`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_status` (`status`),
  KEY `idx_deposit_type` (`deposit_type`),
  KEY `idx_intention_id` (`intention_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保证金台账表';

-- 2. 保证金操作记录表
CREATE TABLE IF NOT EXISTS `merchant_deposit_record` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `record_no` VARCHAR(32) NOT NULL COMMENT '记录编号',
  `deposit_id` BIGINT NOT NULL COMMENT '保证金ID',
  `deposit_no` VARCHAR(32) DEFAULT NULL COMMENT '保证金编号（冗余）',
  `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
  `merchant_name` VARCHAR(100) DEFAULT NULL COMMENT '商户名称（冗余）',

  -- 操作类型
  `record_type` VARCHAR(20) NOT NULL COMMENT '操作类型：RECEIVE收缴/DEDUCT扣款/REFUND退款/CONVERT转换/OFFSET抵扣申请',

  -- 金额
  `amount` DECIMAL(12,2) NOT NULL COMMENT '操作金额',
  `balance_before` DECIMAL(12,2) NOT NULL COMMENT '操作前余额',
  `balance_after` DECIMAL(12,2) NOT NULL COMMENT '操作后余额',

  -- 原因与凭证
  `reason_type` VARCHAR(30) DEFAULT NULL COMMENT '原因类型：ARREARS欠费/BREACH违约/DAMAGE损坏/NORMAL正常退款/OTHER其他',
  `reason` VARCHAR(500) DEFAULT NULL COMMENT '操作原因/说明',

  -- 关联信息
  `related_type` VARCHAR(30) DEFAULT NULL COMMENT '关联类型：BILL/REFUND/CONTRACT/INTENTION',
  `related_id` BIGINT DEFAULT NULL COMMENT '关联单据ID',
  `related_no` VARCHAR(64) DEFAULT NULL COMMENT '关联单号',

  -- 审批信息
  `need_approval` TINYINT DEFAULT 0 COMMENT '是否需要审批：0否 1是',
  `approval_status` VARCHAR(20) DEFAULT NULL COMMENT '审批状态：PENDING/APPROVED/REJECTED',
  `workflow_instance_id` BIGINT DEFAULT NULL COMMENT '工作流实例ID',
  `apply_by` VARCHAR(64) DEFAULT NULL COMMENT '申请人',
  `apply_time` DATETIME DEFAULT NULL COMMENT '申请时间',
  `approve_by` VARCHAR(64) DEFAULT NULL COMMENT '审批人',
  `approve_time` DATETIME DEFAULT NULL COMMENT '审批时间',
  `approve_remark` VARCHAR(500) DEFAULT NULL COMMENT '审批备注',

  -- 执行信息（财务操作）
  `execute_status` VARCHAR(20) DEFAULT NULL COMMENT '执行状态：PENDING/EXECUTED/CANCELLED',
  `execute_by` VARCHAR(64) DEFAULT NULL COMMENT '执行人',
  `execute_time` DATETIME DEFAULT NULL COMMENT '执行时间',
  `execute_voucher` VARCHAR(255) DEFAULT NULL COMMENT '执行凭证（打款凭证等）',
  `execute_remark` VARCHAR(500) DEFAULT NULL COMMENT '执行备注',

  -- 通用字段
  `deleted` TINYINT NOT NULL DEFAULT 0,
  `create_by` VARCHAR(64) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_by` VARCHAR(64) DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_record_no` (`record_no`),
  KEY `idx_deposit_id` (`deposit_id`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_record_type` (`record_type`),
  KEY `idx_approval_status` (`approval_status`),
  KEY `idx_workflow_instance_id` (`workflow_instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保证金操作记录表';

-- 3. 保证金凭证附件表
CREATE TABLE IF NOT EXISTS `merchant_deposit_voucher` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `record_id` BIGINT NOT NULL COMMENT '操作记录ID',
  `voucher_type` VARCHAR(30) NOT NULL COMMENT '凭证类型：CONTRACT_CLAUSE/ARREARS_RECORD/BREACH_PHOTO/DAMAGE_PHOTO/PAYMENT_VOUCHER/REFUND_VOUCHER/RECEIVE_VOUCHER/OTHER',
  `file_name` VARCHAR(255) DEFAULT NULL COMMENT '文件名',
  `file_url` VARCHAR(500) NOT NULL COMMENT '文件URL',
  `file_size` BIGINT DEFAULT NULL COMMENT '文件大小（字节）',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '说明',
  `deleted` TINYINT NOT NULL DEFAULT 0,
  `create_by` VARCHAR(64) DEFAULT NULL,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_record_id` (`record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保证金凭证附件表';

-- 4. 新增 fee_item_id 字段关联费用项目
ALTER TABLE merchant_deposit ADD COLUMN fee_item_id BIGINT COMMENT '关联费用项目ID';
CREATE INDEX idx_deposit_fee_item ON merchant_deposit(fee_item_id);

-- 5. 插入菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(5400, '保证金管理', 50, 4, 'deposit', 'payment/deposit/index', NULL, 1, 0, 'C', 1, 1, 'payment:deposit:list', 'Wallet', 'admin', NOW(), '', NULL, '保证金管理菜单'),
(5410, '保证金表单', 5400, 1, 'form', 'payment/deposit/form', NULL, 1, 0, 'C', 0, 1, 'payment:deposit:list', '#', 'admin', NOW(), '', NULL, '保证金表单页（隐藏）');

-- 5. 插入按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(5401, '保证金查询', 5400, 1, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:list', '#', 'admin', NOW(), '', NULL, ''),
(5402, '保证金新增', 5400, 2, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:add', '#', 'admin', NOW(), '', NULL, ''),
(5403, '保证金收款', 5400, 3, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:receive', '#', 'admin', NOW(), '', NULL, ''),
(5404, '发起扣款', 5400, 4, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:deduct', '#', 'admin', NOW(), '', NULL, ''),
(5405, '审批操作', 5400, 5, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:approve', '#', 'admin', NOW(), '', NULL, ''),
(5406, '执行操作', 5400, 6, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:execute', '#', 'admin', NOW(), '', NULL, ''),
(5407, '发起退款', 5400, 7, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:refund', '#', 'admin', NOW(), '', NULL, ''),
(5408, '意向金转换', 5400, 8, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:convert', '#', 'admin', NOW(), '', NULL, ''),
(5409, '保证金导出', 5400, 9, '', NULL, NULL, 1, 0, 'F', 1, 1, 'payment:deposit:export', '#', 'admin', NOW(), '', NULL, '');

-- 6. 插入通知模板
INSERT INTO `sys_notification_template` (`template_key`, `template_name`, `type`, `title_pattern`, `content_pattern`, `link_pattern`, `recipient_roles`, `notify_creator`, `priority`, `biz_type`, `channels`, `status`, `create_by`)
VALUES
('DEPOSIT_DEDUCT_PENDING', '保证金扣款待审批', 'APPROVAL', '保证金扣款待审批 - {bizNo}', '保证金 {bizNo} 有新的扣款申请，金额待确认，请及时审批。', '/payment/deposit/detail?id={bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', 1, 'admin'),
('DEPOSIT_REFUND_PENDING', '保证金退款待审批', 'APPROVAL', '保证金退款待审批 - {bizNo}', '保证金 {bizNo} 有退款申请，请及时审批。', '/payment/deposit/detail?id={bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', 1, 'admin'),
('DEPOSIT_REFUND_COMPLETED', '保证金退款完成', 'BUSINESS', '保证金退款完成', '您的保证金 {bizNo} 退款已处理完成，请注意查收。', '/payment/deposit/detail?id={bizId}', '', 0, 'NORMAL', 'BILLING', 'IN_APP', 1, 'admin'),
('DEPOSIT_DEDUCT_EXECUTED', '保证金扣款通知', 'BUSINESS', '保证金扣款通知', '您的保证金 {bizNo} 已完成扣款操作。', '/payment/deposit/detail?id={bizId}', '', 0, 'NORMAL', 'BILLING', 'IN_APP', 1, 'admin'),
('DEPOSIT_RECEIVE_CONFIRMED', '保证金收款确认', 'BUSINESS', '保证金收款确认', '保证金 {bizNo} 收款已确认。', '/payment/deposit/detail?id={bizId}', '', 0, 'NORMAL', 'BILLING', 'IN_APP', 1, 'admin');
