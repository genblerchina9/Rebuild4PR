-- =============================================
-- 联营合同功能模块 - 数据库表创建脚本
-- 版本: v1.0
-- 日期: 2026-03-28
-- 说明: 在执行前请确保已选择正确的数据库
-- =============================================

-- 1. 联营合同主表
CREATE TABLE IF NOT EXISTS `joint_contract` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_no` varchar(32) NOT NULL COMMENT '合同编号（系统生成）',
  `manual_no` varchar(32) DEFAULT NULL COMMENT '手工合同号',
  `merchant_id` bigint NOT NULL COMMENT '商户ID',
  `merchant_name` varchar(100) DEFAULT NULL COMMENT '商户名称（冗余）',
  `business_type` varchar(50) DEFAULT NULL COMMENT '经营业态',
  `main_brand` varchar(100) DEFAULT NULL COMMENT '主品牌',

  -- 合同期限
  `start_date` date NOT NULL COMMENT '合同开始日期',
  `end_date` date NOT NULL COMMENT '合同结束日期',
  `decoration_start_date` date DEFAULT NULL COMMENT '装修开始日期',
  `decoration_end_date` date DEFAULT NULL COMMENT '装修结束日期',
  `opening_date` date DEFAULT NULL COMMENT '开业日期',

  -- 结算设置
  `settlement_mode` varchar(30) NOT NULL COMMENT '结算模式：COMMISSION纯扣率/SALES_GUARANTEE销售保底/GROSS_PROFIT_GUARANTEE毛利保底',
  `settlement_day` int DEFAULT 10 COMMENT '每月结算日',
  `default_commission_rate` decimal(5,2) DEFAULT 15.00 COMMENT '默认扣率（%）',

  -- 保底档数配置
  `guarantee_tiers` int DEFAULT 0 COMMENT '保底档数（0-5）',
  `target_tiers` int DEFAULT 0 COMMENT '目标档数（0-5）',

  -- 签约信息
  `sign_department` varchar(50) DEFAULT NULL COMMENT '签约部门',
  `sign_user_id` bigint DEFAULT NULL COMMENT '签约人ID',
  `sign_user_name` varchar(50) DEFAULT NULL COMMENT '签约人姓名',
  `sign_date` date DEFAULT NULL COMMENT '签订日期',

  -- 状态
  `status` varchar(20) DEFAULT 'DRAFT' COMMENT '状态：DRAFT草稿/PENDING审批中/EFFECTIVE生效中/EXPIRED已过期/TERMINATED已终止',
  `workflow_instance_id` varchar(64) DEFAULT NULL COMMENT '工作流实例ID',

  -- 关联合同
  `source_contract_id` bigint DEFAULT NULL COMMENT '来源合同ID（续签/变更）',
  `contract_type` varchar(20) DEFAULT 'NEW' COMMENT '类型：NEW新签/RENEW续签/CHANGE变更',

  -- 备注
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',

  -- 审计字段
  `deleted` tinyint DEFAULT 0 COMMENT '删除标记',
  `create_by` varchar(64) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_no` (`contract_no`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_status` (`status`),
  KEY `idx_start_date` (`start_date`),
  KEY `idx_end_date` (`end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营合同主表';

-- 2. 合同铺位关联表
CREATE TABLE IF NOT EXISTS `joint_contract_shop` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `shop_id` bigint NOT NULL COMMENT '铺位ID',
  `shop_code` varchar(32) DEFAULT NULL COMMENT '铺位编码（冗余）',
  `shop_name` varchar(100) DEFAULT NULL COMMENT '铺位名称（冗余）',
  `floor_id` bigint DEFAULT NULL COMMENT '楼层ID',
  `building_id` bigint DEFAULT NULL COMMENT '楼栋ID',
  `area` decimal(10,2) DEFAULT NULL COMMENT '面积（冗余）',

  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_shop_id` (`shop_id`),
  UNIQUE KEY `uk_contract_shop` (`contract_id`, `shop_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营合同铺位关联表';

-- 3. 保底区段表（时间段分解）
CREATE TABLE IF NOT EXISTS `joint_guarantee_period` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `period_index` int NOT NULL COMMENT '区段序号（年度）',
  `period_name` varchar(50) DEFAULT NULL COMMENT '区段名称（如：第1年）',
  `start_date` date NOT NULL COMMENT '开始日期',
  `end_date` date NOT NULL COMMENT '结束日期',

  -- 保底/目标值（根据档数动态使用）
  `guarantee1_amount` decimal(12,2) DEFAULT NULL COMMENT '保底1月度金额',
  `guarantee1_rate` decimal(5,2) DEFAULT NULL COMMENT '保底1扣率（%）',
  `guarantee2_amount` decimal(12,2) DEFAULT NULL COMMENT '保底2月度金额',
  `guarantee2_rate` decimal(5,2) DEFAULT NULL COMMENT '保底2扣率（%）',
  `guarantee3_amount` decimal(12,2) DEFAULT NULL COMMENT '保底3月度金额',
  `guarantee3_rate` decimal(5,2) DEFAULT NULL COMMENT '保底3扣率（%）',
  `guarantee4_amount` decimal(12,2) DEFAULT NULL COMMENT '保底4月度金额',
  `guarantee4_rate` decimal(5,2) DEFAULT NULL COMMENT '保底4扣率（%）',
  `guarantee5_amount` decimal(12,2) DEFAULT NULL COMMENT '保底5月度金额',
  `guarantee5_rate` decimal(5,2) DEFAULT NULL COMMENT '保底5扣率（%）',

  `target1_amount` decimal(12,2) DEFAULT NULL COMMENT '目标1月度金额',
  `target1_rate` decimal(5,2) DEFAULT NULL COMMENT '目标1扣率（%）',
  `target2_amount` decimal(12,2) DEFAULT NULL COMMENT '目标2月度金额',
  `target2_rate` decimal(5,2) DEFAULT NULL COMMENT '目标2扣率（%）',
  `target3_amount` decimal(12,2) DEFAULT NULL COMMENT '目标3月度金额',
  `target3_rate` decimal(5,2) DEFAULT NULL COMMENT '目标3扣率（%）',
  `target4_amount` decimal(12,2) DEFAULT NULL COMMENT '目标4月度金额',
  `target4_rate` decimal(5,2) DEFAULT NULL COMMENT '目标4扣率（%）',
  `target5_amount` decimal(12,2) DEFAULT NULL COMMENT '目标5月度金额',
  `target5_rate` decimal(5,2) DEFAULT NULL COMMENT '目标5扣率（%）',

  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  UNIQUE KEY `uk_contract_period` (`contract_id`, `period_index`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营保底区段表';

-- 4. 月度分解表
CREATE TABLE IF NOT EXISTS `joint_guarantee_monthly` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `period_id` bigint DEFAULT NULL COMMENT '区段ID',
  `year_month` varchar(7) NOT NULL COMMENT '年月（YYYY-MM）',
  `month_index` int DEFAULT NULL COMMENT '月份序号（1-12）',

  -- 保底/目标值（根据档数动态使用）
  `guarantee1_amount` decimal(12,2) DEFAULT NULL COMMENT '保底1金额',
  `guarantee1_rate` decimal(5,2) DEFAULT NULL COMMENT '保底1扣率（%）',
  `guarantee2_amount` decimal(12,2) DEFAULT NULL COMMENT '保底2金额',
  `guarantee2_rate` decimal(5,2) DEFAULT NULL COMMENT '保底2扣率（%）',
  `guarantee3_amount` decimal(12,2) DEFAULT NULL COMMENT '保底3金额',
  `guarantee3_rate` decimal(5,2) DEFAULT NULL COMMENT '保底3扣率（%）',
  `guarantee4_amount` decimal(12,2) DEFAULT NULL COMMENT '保底4金额',
  `guarantee4_rate` decimal(5,2) DEFAULT NULL COMMENT '保底4扣率（%）',
  `guarantee5_amount` decimal(12,2) DEFAULT NULL COMMENT '保底5金额',
  `guarantee5_rate` decimal(5,2) DEFAULT NULL COMMENT '保底5扣率（%）',

  `target1_amount` decimal(12,2) DEFAULT NULL COMMENT '目标1金额',
  `target1_rate` decimal(5,2) DEFAULT NULL COMMENT '目标1扣率（%）',
  `target2_amount` decimal(12,2) DEFAULT NULL COMMENT '目标2金额',
  `target2_rate` decimal(5,2) DEFAULT NULL COMMENT '目标2扣率（%）',
  `target3_amount` decimal(12,2) DEFAULT NULL COMMENT '目标3金额',
  `target3_rate` decimal(5,2) DEFAULT NULL COMMENT '目标3扣率（%）',
  `target4_amount` decimal(12,2) DEFAULT NULL COMMENT '目标4金额',
  `target4_rate` decimal(5,2) DEFAULT NULL COMMENT '目标4扣率（%）',
  `target5_amount` decimal(12,2) DEFAULT NULL COMMENT '目标5金额',
  `target5_rate` decimal(5,2) DEFAULT NULL COMMENT '目标5扣率（%）',

  -- 实际销售（按支付方式）
  `actual_sales` decimal(12,2) DEFAULT NULL COMMENT '实际总销售额',
  `cash_sales` decimal(12,2) DEFAULT NULL COMMENT '现金销售',
  `wechat_sales` decimal(12,2) DEFAULT NULL COMMENT '微信销售',
  `alipay_sales` decimal(12,2) DEFAULT NULL COMMENT '支付宝销售',
  `bank_sales` decimal(12,2) DEFAULT NULL COMMENT '银行卡销售',
  `other_sales` decimal(12,2) DEFAULT NULL COMMENT '其他销售',

  -- 清算标记
  `period_settled` tinyint DEFAULT 0 COMMENT '区间清算标记',
  `cumulative_settled` tinyint DEFAULT 0 COMMENT '累计清算标记',

  -- 计算结果
  `guarantee_met` tinyint DEFAULT NULL COMMENT '是否达成保底',
  `total_commission` decimal(12,2) DEFAULT NULL COMMENT '总分成金额',

  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_year_month` (`year_month`),
  UNIQUE KEY `uk_contract_monthly` (`contract_id`, `year_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营保底月度分解表';

-- 5. 扣率设置表（用户自定义）
CREATE TABLE IF NOT EXISTS `joint_commission_rate` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',

  -- 扣率配置（用户自定义）
  `rate_name` varchar(50) NOT NULL COMMENT '扣率名称（如：扣率1-主品牌、扣率2-副品牌、扣率3-促销品）',
  `rate_group` int DEFAULT 1 COMMENT '扣率分组（用于关联同一扣率的不同阶梯）',

  -- 适用范围
  `applicable_stage` varchar(100) DEFAULT '全部阶段' COMMENT '适用阶段（全部阶段 / 第1年 (2024-01-01~2024-12-31) / ...）',

  -- 阶梯金额
  `tier_amount` varchar(50) NOT NULL COMMENT '阶梯金额描述（≤50万、>50万、全额）',
  `tier_index` int DEFAULT 1 COMMENT '阶梯序号（同一rate_name内的排序）',

  -- 扣率
  `commission_rate` decimal(5,2) NOT NULL COMMENT '扣率（%）',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_contract_name` (`contract_id`, `rate_name`),
  -- 索引使用rate_name
  KEY `idx_rate_name` (`rate_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营扣率设置表（用户自定义扣率名称）';

-- 6. 支付方式手续费表
CREATE TABLE IF NOT EXISTS `joint_payment_fee` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `contract_id` bigint NOT NULL COMMENT '合同ID',

  -- 支付方式
  `payment_method` varchar(20) NOT NULL COMMENT '支付方式：WECHAT微信/ALIPAY支付宝/BANK银行卡/CASH现金',
  `fee_rate` decimal(5,2) NOT NULL DEFAULT 0.00 COMMENT '手续费率（%）',
  `fee_bearer` varchar(20) DEFAULT 'MERCHANT' COMMENT '承担方：MERCHANT商户/MALL商场',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  KEY `idx_contract_id` (`contract_id`),
  UNIQUE KEY `uk_contract_method` (`contract_id`, `payment_method`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营支付方式手续费表';

-- 7. 联营结算单表
CREATE TABLE IF NOT EXISTS `joint_settlement` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `settlement_no` varchar(32) NOT NULL COMMENT '结算单号',
  `contract_id` bigint NOT NULL COMMENT '合同ID',
  `merchant_id` bigint NOT NULL COMMENT '商户ID',
  `merchant_name` varchar(100) DEFAULT NULL COMMENT '商户名称（冗余）',

  -- 结算周期
  `settlement_month` varchar(7) NOT NULL COMMENT '结算月份（YYYY-MM）',
  `settlement_start_date` date DEFAULT NULL COMMENT '结算开始日期',
  `settlement_end_date` date DEFAULT NULL COMMENT '结算结束日期',

  -- 销售数据
  `total_sales` decimal(12,2) DEFAULT 0.00 COMMENT '总销售额',
  `cash_sales` decimal(12,2) DEFAULT 0.00 COMMENT '现金销售',
  `wechat_sales` decimal(12,2) DEFAULT 0.00 COMMENT '微信销售',
  `alipay_sales` decimal(12,2) DEFAULT 0.00 COMMENT '支付宝销售',
  `bank_sales` decimal(12,2) DEFAULT 0.00 COMMENT '银行卡销售',
  `other_sales` decimal(12,2) DEFAULT 0.00 COMMENT '其他销售',

  -- 扣率与分成
  `applied_rate` decimal(5,2) DEFAULT NULL COMMENT '应用扣率（%）',
  `guarantee_amount` decimal(12,2) DEFAULT NULL COMMENT '保底金额',
  `guarantee_rate` decimal(5,2) DEFAULT NULL COMMENT '保底扣率（%）',
  `guarantee_met` tinyint DEFAULT NULL COMMENT '是否达成保底',
  `sales_shortfall` decimal(12,2) DEFAULT NULL COMMENT '销售差额（未达标时）',

  -- 计算结果
  `base_commission` decimal(12,2) DEFAULT 0.00 COMMENT '基础分成',
  `excess_commission` decimal(12,2) DEFAULT 0.00 COMMENT '超额分成',
  `total_commission` decimal(12,2) DEFAULT 0.00 COMMENT '总分成',
  `payment_fee` decimal(12,2) DEFAULT 0.00 COMMENT '支付手续费',
  `adjustment_amount` decimal(12,2) DEFAULT 0.00 COMMENT '调整金额',
  `payable_amount` decimal(12,2) DEFAULT 0.00 COMMENT '应付金额',

  -- 状态
  `status` varchar(20) DEFAULT 'DRAFT' COMMENT '状态：DRAFT草稿/CONFIRMED已确认/SETTLED已清算/PAID已支付',

  -- 支付信息
  `payment_voucher` varchar(255) DEFAULT NULL COMMENT '支付凭证',
  `payment_time` datetime DEFAULT NULL COMMENT '支付时间',
  `payment_by` varchar(64) DEFAULT NULL COMMENT '支付操作人',

  -- 备注
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',

  -- 审计
  `deleted` tinyint DEFAULT 0,
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_settlement_no` (`settlement_no`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_settlement_month` (`settlement_month`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营结算单表';

-- =============================================
-- 初始化菜单数据
-- =============================================

-- 1. 一级菜单 - 联营管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(1300, '联营管理', 0, 60, 'joint', NULL, 'M', '0', 1, NULL, 'Briefcase', 'admin', NOW());

-- 2. 二级菜单 - 联营管理子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
-- 联营合同
(1301, '联营合同', 1300, 1, 'contract', 'joint/contract/index', 'C', '0', 1, 'joint:contract:list', 'FileText', 'admin', NOW()),
-- 联营结算
(1302, '联营结算', 1300, 2, 'settlement', 'joint/settlement/index', 'C', '0', 1, 'joint:settlement:list', 'Calculator', 'admin', NOW());

-- 3. 三级菜单 - 联营合同按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(130101, '联营合同查询', 1301, 1, '', '', 'F', '0', 1, 'joint:contract:query', '#', 'admin', NOW()),
(130102, '联营合同新增', 1301, 2, '', '', 'F', '0', 1, 'joint:contract:add', '#', 'admin', NOW()),
(130103, '联营合同修改', 1301, 3, '', '', 'F', '0', 1, 'joint:contract:edit', '#', 'admin', NOW()),
(130104, '联营合同删除', 1301, 4, '', '', 'F', '0', 1, 'joint:contract:delete', '#', 'admin', NOW()),
(130105, '联营合同提交', 1301, 5, '', '', 'F', '0', 1, 'joint:contract:submit', '#', 'admin', NOW());

-- 4. 三级菜单 - 联营结算按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(130201, '联营结算查询', 1302, 1, '', '', 'F', '0', 1, 'joint:settlement:query', '#', 'admin', NOW()),
(130202, '联营结算生成', 1302, 2, '', '', 'F', '0', 1, 'joint:settlement:generate', '#', 'admin', NOW()),
(130203, '联营结算确认', 1302, 3, '', '', 'F', '0', 1, 'joint:settlement:confirm', '#', 'admin', NOW()),
(130204, '联营结算清算', 1302, 4, '', '', 'F', '0', 1, 'joint:settlement:settle', '#', 'admin', NOW()),
(130205, '联营结算支付', 1302, 5, '', '', 'F', '0', 1, 'joint:settlement:pay', '#', 'admin', NOW());

-- =============================================
-- 完成提示
-- =============================================
SELECT '联营合同模块数据库表创建完成！' AS message;
SELECT '共创建 7 张业务表 + 菜单权限数据' AS summary;
