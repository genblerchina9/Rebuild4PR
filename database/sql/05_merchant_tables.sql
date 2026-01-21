USE mall_manage_system;

-- ----------------------------
-- 商户管理相关表
-- ----------------------------

-- 品牌表
DROP TABLE IF EXISTS `merchant_brand`;
CREATE TABLE `merchant_brand` (
    `id` bigint NOT NULL COMMENT '品牌ID',
    `brand_name` varchar(100) NOT NULL COMMENT '品牌名称',
    `brand_code` varchar(30) NOT NULL COMMENT '品牌编码',
    `brand_logo` varchar(200) DEFAULT NULL COMMENT '品牌logo',
    `brand_level` varchar(20) DEFAULT 'ORDINARY' COMMENT '品牌等级（INTERNATIONAL国际品牌 NATIONAL国内品牌 ORDINARY普通品牌）',
    `industry_id` bigint NOT NULL COMMENT '行业ID',
    `brand_description` text COMMENT '品牌介绍',
    `headquarters` varchar(200) DEFAULT NULL COMMENT '总部地址',
    `founding_year` int DEFAULT NULL COMMENT '创立年份',
    `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
    `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
    `contact_email` varchar(100) DEFAULT NULL COMMENT '联系邮箱',
    `website` varchar(200) DEFAULT NULL COMMENT '官网地址',
    `cooperation_cases` text COMMENT '合作案例',
    `is_preferred` tinyint DEFAULT 0 COMMENT '是否首选品牌（0否 1是）',
    `is_alternative` tinyint DEFAULT 0 COMMENT '是否备选品牌（0否 1是）',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_brand_code` (`brand_code`),
    KEY `idx_industry_id` (`industry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='品牌表';

-- 商户信息表
DROP TABLE IF EXISTS `merchant_info`;
CREATE TABLE `merchant_info` (
    `id` bigint NOT NULL COMMENT '商户ID',
    `merchant_code` varchar(30) NOT NULL COMMENT '商户编码',
    `merchant_name` varchar(100) NOT NULL COMMENT '商户名称',
    `merchant_type` varchar(20) DEFAULT 'COMPANY' COMMENT '商户类型（COMPANY公司 INDIVIDUAL个人 FRANCHISE加盟）',
    `legal_person` varchar(50) DEFAULT NULL COMMENT '法定代表人',
    `business_license` varchar(50) DEFAULT NULL COMMENT '营业执照号',
    `industry_id` bigint NOT NULL COMMENT '所属行业ID',
    `brand_id` bigint DEFAULT NULL COMMENT '经营品牌ID',
    `registered_capital` decimal(12,2) DEFAULT 0.00 COMMENT '注册资本',
    `established_date` date DEFAULT NULL COMMENT '成立日期',
    `business_scope` text COMMENT '经营范围',
    `registered_address` varchar(200) DEFAULT NULL COMMENT '注册地址',
    `office_address` varchar(200) DEFAULT NULL COMMENT '办公地址',
    `contact_person` varchar(50) DEFAULT NULL COMMENT '联系人',
    `contact_phone` varchar(20) DEFAULT NULL COMMENT '联系电话',
    `contact_email` varchar(100) DEFAULT NULL COMMENT '联系邮箱',
    `bank_name` varchar(100) DEFAULT NULL COMMENT '开户银行',
    `bank_account` varchar(50) DEFAULT NULL COMMENT '银行账号',
    `account_name` varchar(100) DEFAULT NULL COMMENT '账户名称',
    `tax_number` varchar(50) DEFAULT NULL COMMENT '税号',
    `merchant_status` varchar(20) DEFAULT 'POTENTIAL' COMMENT '商户状态（POTENTIAL潜在 INTENTION意向 SIGNED签约）',
    `credit_rating` varchar(10) DEFAULT 'A' COMMENT '信用等级',
    `cooperation_history` text COMMENT '合作历史',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_merchant_code` (`merchant_code`),
    KEY `idx_industry_id` (`industry_id`),
    KEY `idx_brand_id` (`brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户信息表';

-- 商户证照表
DROP TABLE IF EXISTS `merchant_certificate`;
CREATE TABLE `merchant_certificate` (
    `id` bigint NOT NULL COMMENT '证照ID',
    `merchant_id` bigint NOT NULL COMMENT '商户ID',
    `certificate_template_id` bigint NOT NULL COMMENT '证照模板ID',
    `certificate_number` varchar(100) DEFAULT NULL COMMENT '证照编号',
    `certificate_name` varchar(100) DEFAULT NULL COMMENT '证照名称',
    `issue_date` date DEFAULT NULL COMMENT '发证日期',
    `expiry_date` date DEFAULT NULL COMMENT '有效期至',
    `issue_authority` varchar(100) DEFAULT NULL COMMENT '发证机关',
    `certificate_file` varchar(200) DEFAULT NULL COMMENT '证照文件路径',
    `is_valid` tinyint DEFAULT 1 COMMENT '是否有效（0否 1是）',
    `reminder_days` int DEFAULT 30 COMMENT '到期提醒天数',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_merchant_id` (`merchant_id`),
    KEY `idx_certificate_template_id` (`certificate_template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户证照表';

-- 招商政策表
DROP TABLE IF EXISTS `merchant_policy`;
CREATE TABLE `merchant_policy` (
    `id` bigint NOT NULL COMMENT '政策ID',
    `policy_name` varchar(100) NOT NULL COMMENT '政策名称',
    `policy_type` varchar(20) DEFAULT 'RENT' COMMENT '政策类型（RENT租金 PROMOTION促销 OTHER其他）',
    `business_type_id` bigint NOT NULL COMMENT '业态ID',
    `min_rent` decimal(10,2) DEFAULT 0.00 COMMENT '最低租金',
    `standard_rent` decimal(10,2) DEFAULT 0.00 COMMENT '标准租金',
    `max_rent` decimal(10,2) DEFAULT 0.00 COMMENT '最高租金',
    `management_fee` decimal(10,2) DEFAULT 0.00 COMMENT '物业费标准',
    `rent_free_period` int DEFAULT 0 COMMENT '免租期（月）',
    `decoration_period` int DEFAULT 0 COMMENT '装修期（月）',
    `deposit_months` int DEFAULT 3 COMMENT '保证金月数',
    `payment_method` varchar(20) DEFAULT 'MONTHLY' COMMENT '付款方式（MONTHLY月付 QUARTERLY季付 YEARLY年付）',
    `preferred_brands` text COMMENT '首选品牌（JSON格式）',
    `alternative_brands` text COMMENT '备选品牌（JSON格式）',
    `layout_requirements` text COMMENT '业态布局要求',
    `other_conditions` text COMMENT '其他条件',
    `effective_date` date DEFAULT NULL COMMENT '生效日期',
    `expiry_date` date DEFAULT NULL COMMENT '失效日期',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_business_type_id` (`business_type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='招商政策表';

-- 招商计划表
DROP TABLE IF EXISTS `merchant_plan`;
CREATE TABLE `merchant_plan` (
    `id` bigint NOT NULL COMMENT '计划ID',
    `plan_name` varchar(100) NOT NULL COMMENT '计划名称',
    `plan_type` varchar(20) DEFAULT 'ANNUAL' COMMENT '计划类型（ANNUAL年度 QUARTERLY季度 MONTHLY月度）',
    `target_start_date` date DEFAULT NULL COMMENT '目标开始日期',
    `target_end_date` date DEFAULT NULL COMMENT '目标结束日期',
    `target_rent_rate` decimal(5,2) DEFAULT 0.00 COMMENT '目标出租率',
    `target_total_income` decimal(15,2) DEFAULT 0.00 COMMENT '目标总收入',
    `business_type_targets` text COMMENT '业态占比目标（JSON格式）',
    `key_tasks` text COMMENT '重点任务',
    `plan_description` text COMMENT '计划描述',
    `responsible_person` varchar(50) DEFAULT NULL COMMENT '负责人',
    `participants` text COMMENT '参与人员（JSON格式）',
    `approval_status` varchar(20) DEFAULT 'DRAFT' COMMENT '审批状态（DRAFT草稿 PENDING待审批 APPROVED已批准 REJECTED已拒绝）',
    `approver` varchar(50) DEFAULT NULL COMMENT '审批人',
    `approval_date` datetime DEFAULT NULL COMMENT '审批时间',
    `approval_comments` varchar(500) DEFAULT NULL COMMENT '审批意见',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='招商计划表';

-- 招商任务表
DROP TABLE IF EXISTS `merchant_task`;
CREATE TABLE `merchant_task` (
    `id` bigint NOT NULL COMMENT '任务ID',
    `plan_id` bigint DEFAULT NULL COMMENT '计划ID',
    `task_name` varchar(100) NOT NULL COMMENT '任务名称',
    `task_type` varchar(20) DEFAULT 'RECRUITMENT' COMMENT '任务类型（RECRUITMENT招商 NEGOTIATION洽谈 SIGNING签约 OTHER其他）',
    `target_asset_type` varchar(20) DEFAULT NULL COMMENT '目标资产类型',
    `target_asset_id` bigint DEFAULT NULL COMMENT '目标资产ID',
    `target_merchant_id` bigint DEFAULT NULL COMMENT '目标商户ID',
    `target_merchant_count` int DEFAULT 0 COMMENT '目标商户数量',
    `target_income` decimal(15,2) DEFAULT 0.00 COMMENT '目标收入',
    `deadline` date DEFAULT NULL COMMENT '截止日期',
    `assigned_to` varchar(50) DEFAULT NULL COMMENT '指派人',
    `task_description` text COMMENT '任务描述',
    `task_requirements` text COMMENT '任务要求',
    `task_status` varchar(20) DEFAULT 'PENDING' COMMENT '任务状态（PENDING待开始 IN_PROGRESS进行中 COMPLETED已完成 CANCELLED已取消 OVERDUE已逾期）',
    `progress` int DEFAULT 0 COMMENT '进度百分比',
    `completion_date` datetime DEFAULT NULL COMMENT '完成时间',
    `actual_results` text COMMENT '实际完成情况',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_plan_id` (`plan_id`),
    KEY `idx_target_asset_id` (`target_asset_id`),
    KEY `idx_target_merchant_id` (`target_merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='招商任务表';

-- 商户洽谈记录表
DROP TABLE IF EXISTS `merchant_negotiation`;
CREATE TABLE `merchant_negotiation` (
    `id` bigint NOT NULL COMMENT '洽谈ID',
    `merchant_id` bigint NOT NULL COMMENT '商户ID',
    `task_id` bigint DEFAULT NULL COMMENT '关联任务ID',
    `negotiation_date` datetime DEFAULT NULL COMMENT '洽谈日期',
    `negotiation_type` varchar(20) DEFAULT 'VISIT' COMMENT '洽谈方式（VISIT拜访 PHONE电话 ONLINE线上）',
    `location` varchar(100) DEFAULT NULL COMMENT '洽谈地点',
    `participants` text COMMENT '参与人员（JSON格式）',
    `negotiation_content` text COMMENT '洽谈内容',
    `merchant_requirements` text COMMENT '商户需求',
    `proposed_solution` text COMMENT '我方提议',
    `next_steps` text COMMENT '下一步计划',
    `result` varchar(20) DEFAULT 'CONTINUE' COMMENT '洽谈结果（CONTINUE继续 NEGOTIATE洽谈 SIGN签约 TERMINATE终止）',
    `probability` int DEFAULT 0 COMMENT '成功概率（百分比）',
    `negotiator` varchar(50) DEFAULT NULL COMMENT '洽谈负责人',
    `follow_up_date` date DEFAULT NULL COMMENT '跟进日期',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_merchant_id` (`merchant_id`),
    KEY `idx_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户洽谈记录表';

-- 意向管理表
DROP TABLE IF EXISTS `merchant_intention`;
CREATE TABLE `merchant_intention` (
    `id` bigint NOT NULL COMMENT '意向ID',
    `intention_no` varchar(30) NOT NULL COMMENT '意向书编号',
    `merchant_id` bigint NOT NULL COMMENT '商户ID',
    `asset_id` bigint NOT NULL COMMENT '资产ID',
    `asset_type` varchar(20) NOT NULL COMMENT '资产类型',
    `intention_date` date DEFAULT NULL COMMENT '意向日期',
    `proposed_rent` decimal(10,2) DEFAULT 0.00 COMMENT '拟议租金',
    `proposed_area` decimal(10,2) DEFAULT 0.00 COMMENT '拟议面积',
    `proposed_start_date` date DEFAULT NULL COMMENT '拟议开始日期',
    `proposed_end_date` date DEFAULT NULL COMMENT '拟议结束日期',
    `rent_free_period` int DEFAULT 0 COMMENT '免租期',
    `deposit_amount` decimal(10,2) DEFAULT 0.00 COMMENT '保证金金额',
    `payment_method` varchar(20) DEFAULT 'MONTHLY' COMMENT '付款方式',
    `business_plan` text COMMENT '经营计划',
    `special_requirements` text COMMENT '特殊要求',
    `intention_status` varchar(20) DEFAULT 'ACTIVE' COMMENT '意向状态（ACTIVE有效 EXPIRED已过期 CANCELLED已取消 CONVERTED已转合同）',
    `expiry_date` date DEFAULT NULL COMMENT '意向有效期',
    `contract_id` bigint DEFAULT NULL COMMENT '转合同ID',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_intention_no` (`intention_no`),
    KEY `idx_merchant_id` (`merchant_id`),
    KEY `idx_asset_id` (`asset_id`),
    KEY `idx_contract_id` (`contract_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='意向管理表';