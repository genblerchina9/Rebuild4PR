-- =============================================
-- 账单费用生成功能增强 - 数据库变更
-- 创建日期: 2026-02-16
-- 功能: 支持费用录入、手动生成账单、账单编号等
-- =============================================

-- =============================================
-- 1. contract_monthly_fee 表新增字段
-- =============================================

-- 添加费用来源字段 (CONTRACT-合同生成, MANUAL-手动录入)
ALTER TABLE `contract_monthly_fee`
ADD COLUMN `fee_source` VARCHAR(20) DEFAULT 'CONTRACT' COMMENT '费用来源: CONTRACT-合同生成, MANUAL-手动录入' AFTER `contract_id`;

-- 添加费用类型字段 (NORMAL-正常, ADJUST-调整, REDUCE-减免, SUPPLEMENT-补录)
ALTER TABLE `contract_monthly_fee`
ADD COLUMN `fee_type` VARCHAR(20) DEFAULT 'NORMAL' COMMENT '费用类型: NORMAL-正常, ADJUST-调整, REDUCE-减免, SUPPLEMENT-补录' AFTER `fee_source`;

-- 添加关联的应付计划ID
ALTER TABLE `contract_monthly_fee`
ADD COLUMN `payment_plan_id` BIGINT DEFAULT NULL COMMENT '关联的应付计划ID' AFTER `period_num`;

-- 添加创建人字段（区分于create_by系统字段）
ALTER TABLE `contract_monthly_fee`
ADD COLUMN `created_by` VARCHAR(50) DEFAULT NULL COMMENT '创建人(手动录入时)' AFTER `remark`;

-- 添加索引优化查询
ALTER TABLE `contract_monthly_fee`
ADD INDEX `idx_fee_source` (`fee_source`),
ADD INDEX `idx_payment_plan_id` (`payment_plan_id`);

-- =============================================
-- 2. contract_payment_plan 表新增字段
-- =============================================

-- 添加账单编号
ALTER TABLE `contract_payment_plan`
ADD COLUMN `bill_no` VARCHAR(32) DEFAULT NULL COMMENT '账单编号' AFTER `id`;

-- 添加合同编号冗余字段（用于全局查询优化）
ALTER TABLE `contract_payment_plan`
ADD COLUMN `contract_no` VARCHAR(32) DEFAULT NULL COMMENT '合同编号(冗余)' AFTER `contract_id`;

-- 添加商户名称冗余字段
ALTER TABLE `contract_payment_plan`
ADD COLUMN `merchant_name` VARCHAR(100) DEFAULT NULL COMMENT '商户名称(冗余)' AFTER `contract_no`;

-- 添加铺位名称冗余字段
ALTER TABLE `contract_payment_plan`
ADD COLUMN `asset_name` VARCHAR(200) DEFAULT NULL COMMENT '铺位名称(冗余)' AFTER `merchant_name`;

-- 添加账单来源字段
ALTER TABLE `contract_payment_plan`
ADD COLUMN `fee_source` VARCHAR(20) DEFAULT 'CONTRACT' COMMENT '账单来源: CONTRACT-合同生成, MANUAL-手动生成, MIXED-混合' AFTER `bill_no`;

-- 添加唯一索引（账单编号）
ALTER TABLE `contract_payment_plan`
ADD UNIQUE INDEX `uk_bill_no` (`bill_no`);

-- 添加普通索引（合同编号，用于全局查询）
ALTER TABLE `contract_payment_plan`
ADD INDEX `idx_contract_no` (`contract_no`);

-- 添加商户名称索引（用于模糊搜索）
ALTER TABLE `contract_payment_plan`
ADD INDEX `idx_merchant_name` (`merchant_name`);

-- =============================================
-- 3. 新增账单管理菜单
-- =============================================

-- 查找招商管理的父ID (假设为2000，实际需要查询)
-- SELECT id FROM sys_menu WHERE menu_name = '招商管理' AND deleted = 0;

-- 插入账单管理菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES (2120, '账单管理', 2000, 8, 'billing', 'merchant/billing/index', NULL, 1, 0, 'C', 0, 0, 'merchant:billing:list', 'receipt', 'admin', NOW(), '', NULL, '账单管理菜单', 0)
ON DUPLICATE KEY UPDATE `menu_name` = '账单管理', `update_time` = NOW();

-- 账单管理按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2121, '账单查询', 2120, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:billing:query', '#', 'admin', NOW(), '', NULL, '', 0),
(2122, '账单收款', 2120, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:billing:pay', '#', 'admin', NOW(), '', NULL, '', 0),
(2123, '账单导出', 2120, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:billing:export', '#', 'admin', NOW(), '', NULL, '', 0),
(2124, '刷新逾期', 2120, 4, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:billing:refresh', '#', 'admin', NOW(), '', NULL, '', 0)
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- =============================================
-- 4. 新增费用录入权限
-- =============================================

-- 费用录入按钮权限（在月度费用菜单下）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2104, '费用录入', 2100, 4, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:monthlyFee:manual', '#', 'admin', NOW(), '', NULL, '', 0),
(2105, '批量录入', 2100, 5, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:monthlyFee:batch', '#', 'admin', NOW(), '', NULL, '', 0),
(2106, '费用导入', 2100, 6, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:monthlyFee:import', '#', 'admin', NOW(), '', NULL, '', 0)
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- 手动生成账单权限（在应收应付计划菜单下）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2115, '手动生成', 2110, 5, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:paymentPlan:manual', '#', 'admin', NOW(), '', NULL, '', 0)
ON DUPLICATE KEY UPDATE `update_time` = NOW();

-- =============================================
-- 5. 账单编号生成序列表（可选，用于生成唯一编号）
-- =============================================

-- 创建账单编号序列表
CREATE TABLE IF NOT EXISTS `bill_no_sequence` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `prefix` VARCHAR(20) NOT NULL COMMENT '编号前缀(如: BILL-202603)',
    `current_seq` INT DEFAULT 0 COMMENT '当前序号',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_prefix` (`prefix`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单编号序列表';
