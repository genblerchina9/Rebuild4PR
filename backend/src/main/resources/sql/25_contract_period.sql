-- =============================================
-- 合同分段配置相关表（核心）
-- 创建日期: 2026-02-16
-- Phase 6: 合同分段配置
-- =============================================

-- 1. 合同分段表
DROP TABLE IF EXISTS `contract_period`;
CREATE TABLE `contract_period` (
    `id` BIGINT NOT NULL COMMENT '分段ID',
    `contract_id` BIGINT NOT NULL COMMENT '合同ID',
    `period_index` INT NOT NULL COMMENT '分段序号（1,2,3...）',
    `period_name` VARCHAR(50) COMMENT '分段名称（如：第一年度）',
    `start_date` DATE NOT NULL COMMENT '分段开始日期',
    `end_date` DATE NOT NULL COMMENT '分段结束日期',
    -- 递增设置
    `increase_type` VARCHAR(20) DEFAULT 'NONE' COMMENT '递增类型（NONE-无递增，PERCENT-按比例，FIXED-按固定金额）',
    `increase_value` DECIMAL(10,2) COMMENT '递增值（比例或金额）',
    `base_period_id` BIGINT COMMENT '基于哪个分段递增（NULL表示基于上一段）',
    -- 租金设置
    `rent_calc_type` VARCHAR(32) COMMENT '租金计算类型（FIXED-固定，COMMISSION-扣点，FIXED_COMMISSION-固定+扣点，GUARANTEED_HIGHER-保底取高）',
    `rent_standard` DECIMAL(12,2) COMMENT '租金标准（单价）',
    `rent_unit` VARCHAR(20) COMMENT '租金单位（YEAR/MONTH/DAY/SQM_MONTH/SQM_DAY）',
    `commission_rate` DECIMAL(5,2) COMMENT '扣点比例%',
    `commission_calc_type` VARCHAR(20) COMMENT '扣率计算方式（TIERED-阶梯分段，FLAT-打通全部）',
    `guaranteed_amount` DECIMAL(12,2) COMMENT '保底金额',
    -- 付款设置
    `payment_method_id` BIGINT COMMENT '付款方式ID（关联base_payment_method）',
    `payment_cycle` VARCHAR(20) COMMENT '付款周期（MONTHLY/QUARTERLY/SEMI_ANNUAL/YEARLY）',
    `bill_generate_type` VARCHAR(20) COMMENT '出单时机（PREPAID-提前，CURRENT-当期）',
    `bill_generate_month` INT COMMENT '出单月份（周期内第几个月）',
    `bill_generate_day` INT COMMENT '出单日期（几号）',
    `payment_due_days` INT COMMENT '付款期限（出单后几天）',
    `late_fee_enabled` TINYINT DEFAULT 1 COMMENT '是否启用滞纳金',
    `late_fee_type` VARCHAR(20) COMMENT '滞纳金类型（FIXED/PERCENT_DAILY/PERCENT_ONCE）',
    `late_fee_value` DECIMAL(10,4) COMMENT '滞纳金值',
    `late_fee_cap` DECIMAL(12,2) COMMENT '滞纳金上限',
    `grace_days` INT DEFAULT 0 COMMENT '宽限期（天）',
    -- 状态
    `status` TINYINT DEFAULT 1 COMMENT '状态（0停用 1正常）',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志（0未删除 1已删除）',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_contract_id` (`contract_id`),
    KEY `idx_date_range` (`start_date`, `end_date`),
    UNIQUE KEY `uk_contract_period` (`contract_id`, `period_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同期限分段表';

-- 2. 合同分段阶梯扣率表
DROP TABLE IF EXISTS `contract_period_commission`;
CREATE TABLE `contract_period_commission` (
    `id` BIGINT NOT NULL COMMENT 'ID',
    `period_id` BIGINT NOT NULL COMMENT '合同分段ID',
    `tier_index` INT NOT NULL COMMENT '扣率档位序号',
    `sales_start` DECIMAL(12,2) NOT NULL COMMENT '销售额起始值',
    `sales_end` DECIMAL(12,2) COMMENT '销售额结束值（NULL表示无限）',
    `commission_rate` DECIMAL(5,2) NOT NULL COMMENT '扣率%',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_period_id` (`period_id`),
    UNIQUE KEY `uk_period_tier` (`period_id`, `tier_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同分段阶梯扣率表';

-- 3. 合同分段费用项表
DROP TABLE IF EXISTS `contract_fee_item`;
CREATE TABLE `contract_fee_item` (
    `id` BIGINT NOT NULL COMMENT 'ID',
    `contract_id` BIGINT NOT NULL COMMENT '合同ID',
    `period_id` BIGINT COMMENT '分段ID（NULL表示全局费用）',
    `fee_item_id` BIGINT COMMENT '费用项目ID（关联base_fee_item）',
    `fee_item_name` VARCHAR(50) COMMENT '费用名称（冗余）',
    `calc_type` VARCHAR(32) COMMENT '计费方式（FIXED_MONTHLY/FIXED_YEARLY/DAILY/SQM_DAILY/SQM_MONTHLY/SALES_PERCENT/RENT_PERCENT）',
    `calc_value` DECIMAL(12,2) COMMENT '计费值',
    `unit` VARCHAR(20) COMMENT '单位',
    `start_date` DATE COMMENT '生效开始日期',
    `end_date` DATE COMMENT '生效结束日期',
    `is_increase_enabled` TINYINT DEFAULT 0 COMMENT '是否参与递增',
    `increase_type` VARCHAR(20) COMMENT '递增类型（NONE/PERCENT/FIXED）',
    `increase_value` DECIMAL(10,2) COMMENT '递增值',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `status` TINYINT DEFAULT 1 COMMENT '状态（0停用 1正常）',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志（0未删除 1已删除）',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_contract_id` (`contract_id`),
    KEY `idx_period_id` (`period_id`),
    KEY `idx_fee_item_id` (`fee_item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同分段费用项表';

-- 4. 合同分段免租段表
DROP TABLE IF EXISTS `contract_free_period`;
CREATE TABLE `contract_free_period` (
    `id` BIGINT NOT NULL COMMENT '免租段ID',
    `contract_id` BIGINT NOT NULL COMMENT '合同ID',
    `period_id` BIGINT COMMENT '分段ID（属于哪个分段）',
    `period_name` VARCHAR(50) COMMENT '免租段名称（如：装修免租期、首年免租）',
    `start_date` DATE NOT NULL COMMENT '免租开始日期',
    `end_date` DATE NOT NULL COMMENT '免租结束日期',
    `free_days` INT COMMENT '免租天数（自动计算）',
    `free_fee_items` JSON COMMENT '豁免费用项ID列表，如[1,2,3]',
    `free_amount` DECIMAL(12,2) COMMENT '免租金额（自动计算）',
    `free_reason` VARCHAR(100) COMMENT '免租原因',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `status` TINYINT DEFAULT 1 COMMENT '状态（0停用 1正常）',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志（0未删除 1已删除）',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_contract_id` (`contract_id`),
    KEY `idx_period_id` (`period_id`),
    KEY `idx_date_range` (`contract_id`, `start_date`, `end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同分段免租段表';

-- 5. 添加菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES (2090, '合同分段配置', 1, 12, 'contractPeriod', 'merchant/contract/period/index', NULL, 1, 0, 'C', 1, 1, 'merchant:contractPeriod:list', 'calendar', 'admin', NOW(), '', NULL, '合同分段配置菜单', 0);

-- 6. 添加按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2091, '合同分段查询', 2090, 1, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:contractPeriod:query', '#', 'admin', NOW(), '', NULL, '', 0),
(2092, '合同分段新增', 2090, 2, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:contractPeriod:add', '#', 'admin', NOW(), '', NULL, '', 0),
(2093, '合同分段修改', 2090, 3, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:contractPeriod:edit', '#', 'admin', NOW(), '', NULL, '', 0),
(2094, '合同分段删除', 2090, 4, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:contractPeriod:delete', '#', 'admin', NOW(), '', NULL, '', 0);
