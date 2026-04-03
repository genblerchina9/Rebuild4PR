-- ============================================================
-- 财务凭证结算模块 - 数据库建表SQL
-- 模块：可插拔ERP适配架构
-- 适配系统：用友NC / 金蝶 / SAP
-- 创建日期：2026-04-01
-- ============================================================

-- 1. 凭证定义表
CREATE TABLE IF NOT EXISTS `vc_voucher_def` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `name` VARCHAR(200) DEFAULT NULL COMMENT '凭证名称',
    `type` TINYINT DEFAULT NULL COMMENT '凭证类别(0:记帐凭证,1:凭证)',
    `erp_type` VARCHAR(20) NOT NULL DEFAULT 'NC' COMMENT 'ERP类型(NC/KINGDEE/SAP)',
    `h_sql` TEXT DEFAULT NULL COMMENT '凭证头SQL',
    `auto_cast` TINYINT DEFAULT 0 COMMENT '是否自动抛转(0:否,1:是)',
    `cast_day` INT DEFAULT NULL COMMENT '自动抛转日(每月几号)',
    `cast_hour` INT DEFAULT NULL COMMENT '自动抛转时间(每天几点)',
    `channel_id` BIGINT DEFAULT NULL COMMENT '门店ID',
    `illustration` VARCHAR(500) DEFAULT NULL COMMENT '凭证说明',
    `status` TINYINT DEFAULT 1 COMMENT '状态(1:启用,0:停用)',
    `group_field` VARCHAR(100) DEFAULT NULL COMMENT '分组上传字段名',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='凭证定义表';

-- 2. 凭证分录定义表
CREATE TABLE IF NOT EXISTS `vc_entry_def` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `voucher_id` BIGINT NOT NULL COMMENT '凭证定义ID',
    `entry_inx` INT DEFAULT NULL COMMENT '分录序号',
    `debit_credit` TINYINT DEFAULT NULL COMMENT '方向(0:借,1:贷)',
    `subject` VARCHAR(100) DEFAULT NULL COMMENT '科目编码',
    `subject_name` VARCHAR(200) DEFAULT NULL COMMENT '科目名称',
    `summary` VARCHAR(500) DEFAULT NULL COMMENT '摘要',
    `vc_sql` TEXT DEFAULT NULL COMMENT '取值SQL',
    `sql_type` VARCHAR(20) DEFAULT NULL COMMENT 'SQL类型',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_voucher_entry` (`voucher_id`, `entry_inx`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='凭证分录定义表';

-- 3. 系统字段定义表
CREATE TABLE IF NOT EXISTS `vc_field_def` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `erp_type` VARCHAR(20) NOT NULL DEFAULT 'NC' COMMENT 'ERP类型(NC/KINGDEE/SAP)',
    `name` VARCHAR(200) DEFAULT NULL COMMENT '字段名称',
    `seq` INT DEFAULT NULL COMMENT '显示顺序',
    `display` TINYINT DEFAULT NULL COMMENT '是否显示(0:否,1:是)',
    `type` TINYINT DEFAULT NULL COMMENT '字段类型(0:根节点,1:凭证头,2:辅助账,3:分录)',
    `illustration` VARCHAR(500) DEFAULT NULL COMMENT '字段说明',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统字段定义表';

-- 4. 分录字段定义表
CREATE TABLE IF NOT EXISTS `vc_entry_field_def` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `voucher_id` BIGINT NOT NULL COMMENT '凭证定义ID',
    `entry_id` BIGINT DEFAULT NULL COMMENT '分录定义ID',
    `field_id` BIGINT DEFAULT NULL COMMENT '字段定义ID',
    `value_field` VARCHAR(200) DEFAULT NULL COMMENT '值字段/表达式',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_entry_field_voucher` (`voucher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='分录字段定义表';

-- 5. 分录参数表
CREATE TABLE IF NOT EXISTS `vc_entry_param` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `voucher_id` BIGINT NOT NULL COMMENT '凭证定义ID',
    `entry_id` BIGINT DEFAULT NULL COMMENT '分录定义ID',
    `param_name` VARCHAR(100) DEFAULT NULL COMMENT '参数名称',
    `param_type` VARCHAR(20) DEFAULT NULL COMMENT '参数类型',
    `param_value` VARCHAR(500) DEFAULT NULL COMMENT '参数值',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_entry_param_voucher` (`voucher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='分录参数表';

-- 6. 凭证结转记录表
CREATE TABLE IF NOT EXISTS `vc_voucher_record` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `voucher_id` BIGINT DEFAULT NULL COMMENT '凭证定义ID',
    `erp_type` VARCHAR(20) NOT NULL DEFAULT 'NC' COMMENT 'ERP类型',
    `voucher_date` DATETIME DEFAULT NULL COMMENT '凭证日期',
    `input_date` DATETIME DEFAULT NULL COMMENT '录入日期',
    `input_user_id` BIGINT DEFAULT NULL COMMENT '录入人员ID',
    `input_user_name` VARCHAR(100) DEFAULT NULL COMMENT '录入人员姓名',
    `status` VARCHAR(20) DEFAULT 'PREVIEW' COMMENT '状态(PREVIEW/PROCESSING/SUCCESS/FAILED/PARTIAL)',
    `error_message` TEXT DEFAULT NULL COMMENT '错误信息',
    `ou_code` VARCHAR(50) DEFAULT NULL COMMENT '部门代码',
    `ou_name` VARCHAR(200) DEFAULT NULL COMMENT '部门名称',
    `file_path` VARCHAR(500) DEFAULT NULL COMMENT 'XML文件路径',
    `file_content` MEDIUMTEXT DEFAULT NULL COMMENT 'XML文件内容(GZIP+Base64)',
    `voucher_no` VARCHAR(100) DEFAULT NULL COMMENT '凭证号',
    `voucher_summary` VARCHAR(500) DEFAULT NULL COMMENT '凭证摘要',
    `upload_flag` VARCHAR(2) DEFAULT NULL COMMENT '上传标识(1=上传,空=预演)',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_record_voucher` (`voucher_id`),
    KEY `idx_record_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='凭证结转记录表';

-- 7. 分组上传明细表
CREATE TABLE IF NOT EXISTS `vc_voucher_upload_detail` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `record_id` BIGINT NOT NULL COMMENT '凭证记录ID',
    `group_value` VARCHAR(200) DEFAULT NULL COMMENT '分组值',
    `item_count` INT DEFAULT NULL COMMENT '分录条数',
    `debit_amount` DECIMAL(18,2) DEFAULT NULL COMMENT '借方金额',
    `credit_amount` DECIMAL(18,2) DEFAULT NULL COMMENT '贷方金额',
    `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态(PENDING/SUCCESS/FAILED)',
    `erp_voucher_no` VARCHAR(100) DEFAULT NULL COMMENT 'ERP返回凭证号',
    `error_message` TEXT DEFAULT NULL COMMENT '错误信息',
    `file_content` MEDIUMTEXT DEFAULT NULL COMMENT '分组XML内容(GZIP+Base64)',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_upload_detail_record` (`record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='分组上传明细表';

-- 8. 科目对应表
CREATE TABLE IF NOT EXISTS `finance_subject` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `erp_type` VARCHAR(20) NOT NULL DEFAULT 'NC' COMMENT 'ERP类型(NC/KINGDEE/SAP)',
    `fee_item_id` BIGINT DEFAULT NULL COMMENT '费用项ID',
    `fee_item_name` VARCHAR(200) DEFAULT NULL COMMENT '费用项名称',
    `subject_code` VARCHAR(100) DEFAULT NULL COMMENT '科目编码',
    `subject_name` VARCHAR(200) DEFAULT NULL COMMENT '科目名称',
    `supplier_id` BIGINT DEFAULT NULL COMMENT '供应商ID',
    `channel_id` BIGINT DEFAULT NULL COMMENT '门店ID',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记(0:未删除,1:已删除)',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_subject_fee` (`fee_item_id`),
    KEY `idx_subject_erp` (`erp_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='科目对应表';
