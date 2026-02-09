-- ============================================================
-- 招商合同管理 DDL + 意向表增强 + 菜单权限
-- 兼容 MySQL 5.7+ / 8.0+
-- @since 2026-02-09
-- ============================================================

-- 1. 新建合同主表
CREATE TABLE IF NOT EXISTS `merchant_contract` (
  `id` BIGINT NOT NULL COMMENT '合同ID',
  `contract_no` VARCHAR(64) DEFAULT NULL COMMENT '合同编号(自动生成)',
  `manual_contract_no` VARCHAR(64) DEFAULT NULL COMMENT '手工合同号',

  -- 甲方信息
  `org_id` BIGINT DEFAULT NULL COMMENT '签约组织',
  `dept_id` BIGINT DEFAULT NULL COMMENT '签约部门',
  `sign_person` VARCHAR(64) DEFAULT NULL COMMENT '招商人员',

  -- 乙方信息
  `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
  `brand_id` BIGINT DEFAULT NULL COMMENT '品牌ID',
  `sign_company` VARCHAR(128) DEFAULT NULL COMMENT '签约公司名称',

  -- 商铺信息
  `asset_id` BIGINT NOT NULL COMMENT '铺位ID',
  `lease_area` DECIMAL(10,2) DEFAULT NULL COMMENT '租赁面积㎡',

  -- 合同期限
  `contract_start` DATE DEFAULT NULL COMMENT '合同开始日期',
  `contract_end` DATE DEFAULT NULL COMMENT '合同结束日期',
  `renovation_start` DATE DEFAULT NULL COMMENT '装修期开始',
  `renovation_end` DATE DEFAULT NULL COMMENT '装修期结束',
  `opening_date` DATE DEFAULT NULL COMMENT '开业日期',

  -- 租金条款
  `rent_calculation` VARCHAR(32) DEFAULT NULL COMMENT '计租方式(FIXED/COMMISSION/GUARANTEED_HIGHER)',
  `standard_rent` DECIMAL(12,2) DEFAULT NULL COMMENT '标准租金(元/㎡/月)',
  `commission_rate` DECIMAL(5,2) DEFAULT NULL COMMENT '扣点比例%',
  `guaranteed_amount` DECIMAL(12,2) DEFAULT NULL COMMENT '保底金额(元/月)',
  `management_fee` DECIMAL(12,2) DEFAULT NULL COMMENT '物业费(元/㎡/月)',
  `promotion_fund` DECIMAL(12,2) DEFAULT NULL COMMENT '推广基金(元/月)',

  -- 免租与递增
  `rent_free_period` INT DEFAULT 0 COMMENT '装修免租期(月)',
  `operation_free_period` INT DEFAULT 0 COMMENT '经营免租期(月)',
  `annual_increase_rate` DECIMAL(5,2) DEFAULT NULL COMMENT '年递增率%',
  `increase_cycle` INT DEFAULT NULL COMMENT '递增周期(年)',

  -- 保证金与付款
  `deposit_amount` DECIMAL(12,2) DEFAULT NULL COMMENT '保证金金额',
  `deposit_months` INT DEFAULT NULL COMMENT '保证金月数',
  `payment_method` VARCHAR(32) DEFAULT NULL COMMENT '付款方式(MONTHLY/QUARTERLY/SEMI_ANNUAL/YEARLY)',

  -- 合同状态
  `contract_status` VARCHAR(32) DEFAULT 'DRAFT' COMMENT '合同状态(DRAFT/PENDING/ACTIVE/EXPIRED/TERMINATED)',

  -- 特殊约定
  `special_terms` TEXT COMMENT '特殊条款',
  `remark` TEXT COMMENT '备注',

  -- 关联
  `intention_id` BIGINT DEFAULT NULL COMMENT '来源意向ID(结转用)',
  `policy_id` BIGINT DEFAULT NULL COMMENT '关联政策ID',

  -- 审计字段
  `status` INT DEFAULT 1 COMMENT '状态：0停用 1正常',
  `deleted` INT DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
  `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建者',
  `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
  `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新者',
  `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_no` (`contract_no`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_asset_id` (`asset_id`),
  KEY `idx_contract_status` (`contract_status`),
  KEY `idx_intention_id` (`intention_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='招商合同主表';


-- 2. 增强意向表 merchant_intention —— 安全添加列（跳过已存在的）
DROP PROCEDURE IF EXISTS `add_intention_columns`;
DELIMITER $$
CREATE PROCEDURE `add_intention_columns`()
BEGIN
    -- brand_id
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'brand_id') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `brand_id` BIGINT DEFAULT NULL COMMENT '品牌ID' AFTER `asset_type`;
    END IF;

    -- sign_company
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'sign_company') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `sign_company` VARCHAR(128) DEFAULT NULL COMMENT '签约公司' AFTER `brand_id`;
    END IF;

    -- rent_calculation
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'rent_calculation') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `rent_calculation` VARCHAR(32) DEFAULT NULL COMMENT '计租方式' AFTER `payment_method`;
    END IF;

    -- commission_rate
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'commission_rate') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `commission_rate` DECIMAL(5,2) DEFAULT NULL COMMENT '扣点比例%' AFTER `rent_calculation`;
    END IF;

    -- guaranteed_amount
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'guaranteed_amount') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `guaranteed_amount` DECIMAL(12,2) DEFAULT NULL COMMENT '保底金额' AFTER `commission_rate`;
    END IF;

    -- management_fee
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'management_fee') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `management_fee` DECIMAL(12,2) DEFAULT NULL COMMENT '物业费' AFTER `guaranteed_amount`;
    END IF;

    -- annual_increase_rate
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'annual_increase_rate') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `annual_increase_rate` DECIMAL(5,2) DEFAULT NULL COMMENT '年递增率%' AFTER `management_fee`;
    END IF;

    -- intention_deposit_status
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'intention_deposit_status') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `intention_deposit_status` VARCHAR(32) DEFAULT 'UNPAID' COMMENT '意向金状态(UNPAID/PAID/REFUNDED)' AFTER `annual_increase_rate`;
    END IF;

    -- deposit_paid_amount
    IF NOT EXISTS (SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'merchant_intention' AND COLUMN_NAME = 'deposit_paid_amount') THEN
        ALTER TABLE `merchant_intention` ADD COLUMN `deposit_paid_amount` DECIMAL(12,2) DEFAULT NULL COMMENT '已缴意向金' AFTER `intention_deposit_status`;
    END IF;
END$$
DELIMITER ;

CALL `add_intention_columns`();
DROP PROCEDURE IF EXISTS `add_intention_columns`;


-- 3. 菜单与权限
-- 复用已有菜单：id=31 租赁合同 → 改为指向 merchant/contract/index
-- 删除 id=81 租户合同（与租赁合同重复）
-- 按钮权限挂在 id=31 下

-- 更新租赁合同菜单，指向新的合同管理页面
UPDATE `sys_menu` SET
  `component` = 'merchant/contract/index',
  `perms` = 'merchant:contract:list',
  `update_by` = 'system'
WHERE `id` = 31;

-- 删除租户合同菜单（重复）
UPDATE `sys_menu` SET `deleted` = 1 WHERE `id` = 81;

-- 添加按钮权限（挂在 id=31 下）
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`)
VALUES
(3101, '合同查询', 31, 1, '', '', 'F', 1, 1, 'merchant:contract:query', '#', 'system'),
(3102, '合同新增', 31, 2, '', '', 'F', 1, 1, 'merchant:contract:add', '#', 'system'),
(3103, '合同修改', 31, 3, '', '', 'F', 1, 1, 'merchant:contract:edit', '#', 'system'),
(3104, '合同删除', 31, 4, '', '', 'F', 1, 1, 'merchant:contract:delete', '#', 'system'),
(3105, '合同状态', 31, 5, '', '', 'F', 1, 1, 'merchant:contract:status', '#', 'system');
