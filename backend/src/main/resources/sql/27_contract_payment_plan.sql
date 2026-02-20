-- =============================================
-- 应收应付计划表
-- 创建日期: 2026-02-16
-- Phase 8: 应收应付计划
-- =============================================

-- 1. 应收应付计划表
DROP TABLE IF EXISTS `contract_payment_plan`;
CREATE TABLE `contract_payment_plan` (
    `id` BIGINT NOT NULL COMMENT 'ID',
    `contract_id` BIGINT NOT NULL COMMENT '合同ID',
    `period_num` INT COMMENT '期数',
    `bill_date` DATE COMMENT '出单日',
    `plan_date` DATE COMMENT '计划日期（账单生成日）',
    `due_date` DATE COMMENT '应付截止日期',
    `period_start` DATE COMMENT '费用周期开始',
    `period_end` DATE COMMENT '费用周期结束',
    `plan_amount` DECIMAL(12,2) COMMENT '计划金额',
    `paid_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '已付金额',
    `late_fee_amount` DECIMAL(12,2) DEFAULT 0 COMMENT '滞纳金',
    `status` VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态(PENDING/PAID/PARTIAL/OVERDUE)',
    `overdue_days` INT DEFAULT 0 COMMENT '逾期天数',
    `paid_time` DATETIME COMMENT '付款时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_contract_date` (`contract_id`, `plan_date`),
    KEY `idx_due_date` (`due_date`, `status`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应收应付计划表';

-- 2. 添加菜单（隐藏菜单，通过合同页面访问）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES (2110, '应收应付计划', 1, 21, 'paymentPlan', 'merchant/contract/paymentPlan/index', NULL, 1, 0, 'C', 1, 1, 'merchant:paymentPlan:list', 'wallet', 'admin', NOW(), '', NULL, '应收应付计划菜单', 0);

-- 3. 添加按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2111, '计划查询', 2110, 1, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:paymentPlan:query', '#', 'admin', NOW(), '', NULL, '', 0),
(2112, '计划生成', 2110, 2, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:paymentPlan:generate', '#', 'admin', NOW(), '', NULL, '', 0),
(2113, '登记收款', 2110, 3, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:paymentPlan:pay', '#', 'admin', NOW(), '', NULL, '', 0),
(2114, '计划删除', 2110, 4, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:paymentPlan:delete', '#', 'admin', NOW(), '', NULL, '', 0);
