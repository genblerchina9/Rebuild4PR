-- =============================================
-- 合同月度费用分解表
-- 创建日期: 2026-02-16
-- Phase 7: 月度费用分解
-- =============================================

-- 1. 合同月度费用分解表
DROP TABLE IF EXISTS `contract_monthly_fee`;
CREATE TABLE `contract_monthly_fee` (
    `id` BIGINT NOT NULL COMMENT 'ID',
    `contract_id` BIGINT NOT NULL COMMENT '合同ID',
    `period_id` BIGINT COMMENT '分段ID',
    `year_month` VARCHAR(7) NOT NULL COMMENT '年月(YYYY-MM)',
    `period_num` INT COMMENT '期数（付款周期序号）',
    `bill_date` DATE COMMENT '出单日',
    `due_date` DATE COMMENT '应付截止日',
    `fee_item_id` BIGINT COMMENT '费用项目ID',
    `fee_item_name` VARCHAR(50) COMMENT '费用名称',
    `calc_type` VARCHAR(32) COMMENT '计费方式',
    `original_amount` DECIMAL(12,2) COMMENT '原金额',
    `discount_rate` DECIMAL(5,2) DEFAULT 100 COMMENT '折扣率%',
    `actual_amount` DECIMAL(12,2) COMMENT '实际金额',
    `is_free` TINYINT DEFAULT 0 COMMENT '是否免租期内',
    `is_increase_applied` TINYINT DEFAULT 0 COMMENT '是否应用递增',
    `increase_rate` DECIMAL(10,2) COMMENT '递增比例',
    `days_in_month` INT COMMENT '当月天数',
    `actual_days` INT COMMENT '实际计费天数',
    `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态(PENDING/PAID/OVERDUE)',
    `paid_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '已付金额',
    `paid_time` DATETIME COMMENT '付款时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_contract_month` (`contract_id`, `year_month`),
    KEY `idx_period` (`period_id`),
    KEY `idx_status` (`status`),
    KEY `idx_bill_date` (`bill_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同月度费用分解表';

-- 2. 添加菜单（隐藏菜单，通过合同页面访问）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES (2100, '月度费用分解', 1, 20, 'monthlyFee', 'merchant/contract/monthlyFee/index', NULL, 1, 0, 'C', 1, 1, 'merchant:monthlyFee:list', 'calendar-days', 'admin', NOW(), '', NULL, '月度费用分解菜单', 0);

-- 3. 添加按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2101, '月度费用查询', 2100, 1, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:monthlyFee:query', '#', 'admin', NOW(), '', NULL, '', 0),
(2102, '月度费用生成', 2100, 2, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:monthlyFee:generate', '#', 'admin', NOW(), '', NULL, '', 0),
(2103, '月度费用删除', 2100, 3, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:monthlyFee:delete', '#', 'admin', NOW(), '', NULL, '', 0);
