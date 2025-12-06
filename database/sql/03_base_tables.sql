USE mall_manage_system;

-- ----------------------------
-- 基础数据管理相关表
-- ----------------------------

-- 业态/行业管理表
DROP TABLE IF EXISTS `base_business_type`;
CREATE TABLE `base_business_type` (
    `id` bigint NOT NULL COMMENT '业态ID',
    `type_name` varchar(50) NOT NULL COMMENT '业态名称',
    `type_code` varchar(20) NOT NULL COMMENT '业态编码',
    `parent_id` bigint DEFAULT 0 COMMENT '父业态ID',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_type_code` (`type_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业态类型表';

-- 行业分类表
DROP TABLE IF EXISTS `base_industry`;
CREATE TABLE `base_industry` (
    `id` bigint NOT NULL COMMENT '行业ID',
    `industry_name` varchar(50) NOT NULL COMMENT '行业名称',
    `industry_code` varchar(20) NOT NULL COMMENT '行业编码',
    `business_type_id` bigint NOT NULL COMMENT '业态ID',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_industry_code` (`industry_code`),
    KEY `idx_business_type_id` (`business_type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='行业分类表';

-- 收费项目管理表
DROP TABLE IF EXISTS `base_charge_item`;
CREATE TABLE `base_charge_item` (
    `id` bigint NOT NULL COMMENT '收费项目ID',
    `item_name` varchar(50) NOT NULL COMMENT '收费项目名称',
    `item_code` varchar(20) NOT NULL COMMENT '收费项目编码',
    `item_type` varchar(20) NOT NULL COMMENT '收费项目类型（RENT租金 FEE物业费 WATER水电费 ADVERTISING广告费 OTHER其他）',
    `calculation_method` varchar(20) DEFAULT 'FIXED' COMMENT '计算方式（FIXED固定金额 AREA按面积 RATIO按比例）',
    `unit_price` decimal(10,2) DEFAULT 0.00 COMMENT '单价',
    `unit` varchar(10) DEFAULT NULL COMMENT '单位',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_item_code` (`item_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收费项目管理表';

-- 账单周期管理表
DROP TABLE IF EXISTS `base_bill_cycle`;
CREATE TABLE `base_bill_cycle` (
    `id` bigint NOT NULL COMMENT '账单周期ID',
    `cycle_name` varchar(50) NOT NULL COMMENT '周期名称',
    `cycle_type` varchar(20) NOT NULL COMMENT '周期类型（MONTHLY月度 QUARTERLY季度 YEARLY年度）',
    `bill_day` int DEFAULT 1 COMMENT '出单日（每月第几天）',
    `due_days` int DEFAULT 30 COMMENT '账单到期天数',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账单周期管理表';

-- 滞纳周期管理表
DROP TABLE IF EXISTS `base_overdue_rule`;
CREATE TABLE `base_overdue_rule` (
    `id` bigint NOT NULL COMMENT '滞纳规则ID',
    `rule_name` varchar(50) NOT NULL COMMENT '规则名称',
    `grace_days` int DEFAULT 0 COMMENT '宽限期天数',
    `overdue_rate` decimal(5,4) DEFAULT 0.0000 COMMENT '滞纳金费率（日利率）',
    `max_rate` decimal(5,4) DEFAULT 0.0000 COMMENT '最高费率限制',
    `calculation_method` varchar(20) DEFAULT 'DAILY' COMMENT '计算方式（DAILY日计算 MONTHLY月计算）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='滞纳周期管理表';

-- 结算规则管理表
DROP TABLE IF EXISTS `base_settlement_rule`;
CREATE TABLE `base_settlement_rule` (
    `id` bigint NOT NULL COMMENT '结算规则ID',
    `rule_name` varchar(50) NOT NULL COMMENT '规则名称',
    `settlement_method` varchar(20) NOT NULL COMMENT '结算方式（MONTHLY月付 QUARTERLY季付 YEARLY年付）',
    `payment_day` int DEFAULT 1 COMMENT '付款日（每月第几天）',
    `account_name` varchar(50) DEFAULT NULL COMMENT '账户名称',
    `account_number` varchar(50) DEFAULT NULL COMMENT '银行账号',
    `bank_name` varchar(100) DEFAULT NULL COMMENT '开户银行',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='结算规则管理表';

-- 资产类型定义表
DROP TABLE IF EXISTS `base_asset_type`;
CREATE TABLE `base_asset_type` (
    `id` bigint NOT NULL COMMENT '资产类型ID',
    `type_name` varchar(50) NOT NULL COMMENT '类型名称',
    `type_code` varchar(20) NOT NULL COMMENT '类型编码',
    `parent_id` bigint DEFAULT 0 COMMENT '父类型ID',
    `area_required` tinyint DEFAULT 1 COMMENT '是否需要面积（0否 1是）',
    `rent_required` tinyint DEFAULT 1 COMMENT '是否需要租金（0否 1是）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_type_code` (`type_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资产类型定义表';

-- 签约主体维护表
DROP TABLE IF EXISTS `base_contract_subject`;
CREATE TABLE `base_contract_subject` (
    `id` bigint NOT NULL COMMENT '签约主体ID',
    `subject_name` varchar(100) NOT NULL COMMENT '主体名称',
    `subject_type` varchar(20) NOT NULL COMMENT '主体类型（MANAGEMENT商管公司 PROPERTY物业公司 THIRD_PARTY第三方）',
    `credit_code` varchar(18) DEFAULT NULL COMMENT '统一社会信用代码',
    `legal_person` varchar(50) DEFAULT NULL COMMENT '法定代表人',
    `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
    `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
    `address` varchar(200) DEFAULT NULL COMMENT '地址',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_subject_name` (`subject_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='签约主体维护表';

-- 证照模板管理表
DROP TABLE IF EXISTS `base_certificate_template`;
CREATE TABLE `base_certificate_template` (
    `id` bigint NOT NULL COMMENT '证照模板ID',
    `template_name` varchar(50) NOT NULL COMMENT '模板名称',
    `certificate_type` varchar(20) NOT NULL COMMENT '证照类型（BUSINESS_LICENSE营业执照 FOOD_LICENSE食品经营许可证 FIRE_CERTIFICATE消防验收证明 OTHER其他）',
    `is_required` tinyint DEFAULT 1 COMMENT '是否必填（0否 1是）',
    `validity_period` int DEFAULT 0 COMMENT '有效期（月数，0为永久有效）',
    `description` varchar(500) DEFAULT NULL COMMENT '描述',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='证照模板管理表';

-- 合同模板管理表
DROP TABLE IF EXISTS `base_contract_template`;
CREATE TABLE `base_contract_template` (
    `id` bigint NOT NULL COMMENT '合同模板ID',
    `template_name` varchar(50) NOT NULL COMMENT '模板名称',
    `template_type` varchar(20) NOT NULL COMMENT '模板类型（SHOP_RENT铺位租赁 ADVERTISING广告位 SHARED_SPACE共享空间 PARKING车位 WAREHOUSE仓库）',
    `template_content` longtext COMMENT '模板内容',
    `template_file` varchar(200) DEFAULT NULL COMMENT '模板文件路径',
    `version` varchar(20) DEFAULT '1.0' COMMENT '模板版本',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='合同模板管理表';