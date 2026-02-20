-- =============================================
-- 付款方式基础配置表
-- 创建日期: 2026-02-16
-- =============================================

-- 1. 创建付款方式表
DROP TABLE IF EXISTS `base_payment_method`;
CREATE TABLE `base_payment_method` (
    `id` BIGINT NOT NULL COMMENT '付款方式ID',
    `method_code` VARCHAR(32) COMMENT '编码',
    `method_name` VARCHAR(50) NOT NULL COMMENT '名称',
    `cycle_days` INT NOT NULL COMMENT '周期天数',
    `cycle_type` VARCHAR(20) NOT NULL COMMENT '周期类型（MONTHLY-按月，QUARTERLY-按季，HALF_YEARLY-半年，YEARLY-按年）',
    `default_bill_type` VARCHAR(20) COMMENT '默认出单时机（ADVANCE-提前出单，CURRENT-当期出单，ARREARS-次期出单）',
    `default_bill_day` INT COMMENT '默认出单日期（1-31）',
    `default_due_days` INT COMMENT '默认付款期限（天数）',
    `late_fee_enabled` TINYINT DEFAULT 1 COMMENT '是否启用滞纳金（0否 1是）',
    `late_fee_type` VARCHAR(20) COMMENT '滞纳金类型（FIXED-固定金额，PERCENT-按比例）',
    `late_fee_value` DECIMAL(10,4) COMMENT '滞纳金数值',
    `grace_days` INT DEFAULT 0 COMMENT '宽限天数',
    `is_system` TINYINT DEFAULT 0 COMMENT '是否系统内置（0否 1是）',
    `sort_order` INT DEFAULT 0 COMMENT '显示顺序',
    `status` TINYINT DEFAULT 1 COMMENT '状态（0停用 1正常）',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标志（0未删除 1已删除）',
    `create_by` VARCHAR(64) COMMENT '创建者',
    `create_time` DATETIME COMMENT '创建时间',
    `update_by` VARCHAR(64) COMMENT '更新者',
    `update_time` DATETIME COMMENT '更新时间',
    `remark` VARCHAR(500) COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_method_code` (`method_code`),
    KEY `idx_cycle_type` (`cycle_type`),
    KEY `idx_status` (`status`),
    KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='付款方式基础配置表';

-- 2. 插入预置付款方式数据
INSERT INTO `base_payment_method` (`id`, `method_code`, `method_name`, `cycle_days`, `cycle_type`, `default_bill_type`, `default_bill_day`, `default_due_days`, `late_fee_enabled`, `late_fee_type`, `late_fee_value`, `grace_days`, `is_system`, `sort_order`, `status`, `deleted`, `create_by`, `create_time`, `remark`) VALUES
(24001, 'MONTHLY', '月付', 30, 'MONTHLY', 'ADVANCE', 25, 5, 1, 'PERCENT', 0.0005, 3, 1, 1, 1, 0, 'system', NOW(), '按月支付，每月25日左右出下月账单'),
(24002, 'QUARTERLY', '季付', 90, 'QUARTERLY', 'ADVANCE', 25, 10, 1, 'PERCENT', 0.0005, 5, 1, 2, 1, 0, 'system', NOW(), '按季度支付，每季度末25日左右出下季度账单'),
(24003, 'HALF_YEARLY', '半年付', 180, 'HALF_YEARLY', 'ADVANCE', 25, 15, 1, 'PERCENT', 0.0003, 7, 1, 3, 1, 0, 'system', NOW(), '每半年支付一次'),
(24004, 'YEARLY', '年付', 365, 'YEARLY', 'ADVANCE', 25, 30, 1, 'PERCENT', 0.0003, 10, 1, 4, 1, 0, 'system', NOW(), '按年支付，每年末25日左右出下年账单'),
(24005, 'ONE_TIME', '一次性付款', 0, 'ONE_TIME', 'CURRENT', 1, 30, 0, NULL, NULL, 0, 1, 5, 1, 0, 'system', NOW(), '一次性付清全部费用');

-- 3. 添加菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES (2080, '付款方式管理', 1, 11, 'paymentMethod', 'system/paymentMethod/index', NULL, 1, 0, 'C', 1, 1, 'base:paymentMethod:list', 'credit-card', 'admin', NOW(), '', NULL, '付款方式基础配置菜单', 0);

-- 4. 添加按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`) VALUES
(2081, '付款方式查询', 2080, 1, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:paymentMethod:query', '#', 'admin', NOW(), '', NULL, '', 0),
(2082, '付款方式新增', 2080, 2, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:paymentMethod:add', '#', 'admin', NOW(), '', NULL, '', 0),
(2083, '付款方式修改', 2080, 3, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:paymentMethod:edit', '#', 'admin', NOW(), '', NULL, '', 0),
(2084, '付款方式删除', 2080, 4, '', NULL, NULL, 1, 0, 'F', 1, 1, 'base:paymentMethod:delete', '#', 'admin', NOW(), '', NULL, '', 0);
