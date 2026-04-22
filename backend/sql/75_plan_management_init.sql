-- ============================================================
-- 融商智管系统 - 计划管理功能模块
-- 用途: 创建计划管理相关表及种子数据
-- 适用场景: 计划管理模块初始化
--
-- 使用方法:
--   mysql -h <host> -u <user> -p mall_manage_system < 75_plan_management_init.sql
--
-- 说明: 覆盖「目标制定→拆分→执行→监控→调整→复盘」全生命周期
-- ============================================================

USE mall_manage_system;

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 1. KPI指标定义表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_indicator (
    id BIGINT NOT NULL COMMENT '主键',
    indicator_code VARCHAR(50) NOT NULL COMMENT '指标编码',
    indicator_name VARCHAR(100) NOT NULL COMMENT '中文名称',
    indicator_name_en VARCHAR(100) COMMENT '英文名称',
    department VARCHAR(30) NOT NULL COMMENT '部门 RECRUITMENT/OPERATIONS/FINANCE',
    category VARCHAR(50) COMMENT '分组类别',
    unit VARCHAR(20) COMMENT '单位 %/YUAN/COUNT/RATIO',
    calc_mode VARCHAR(20) NOT NULL DEFAULT 'AUTO' COMMENT '计算模式 AUTO/MANUAL/HYBRID',
    calc_expression VARCHAR(500) COMMENT '计算公式描述',
    data_source VARCHAR(200) COMMENT '数据源表引用',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态 0-禁用 1-启用',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    UNIQUE KEY uk_indicator_code (indicator_code),
    KEY idx_department (department)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='KPI指标定义表';

-- ============================================================
-- 2. 年度总计划表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_annual (
    id BIGINT NOT NULL COMMENT '主键',
    plan_no VARCHAR(30) COMMENT '计划编号',
    plan_name VARCHAR(100) NOT NULL COMMENT '计划名称',
    plan_year INT NOT NULL COMMENT '计划年份',
    plan_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PENDING_APPROVAL/APPROVED/ACTIVE/COMPLETED/ADJUSTING',
    target_start_date DATE COMMENT '目标开始日期',
    target_end_date DATE COMMENT '目标结束日期',
    total_income_target DECIMAL(14,2) COMMENT '全场总收入目标',
    noi_target DECIMAL(14,2) COMMENT 'NOI目标',
    overall_lease_rate_target DECIMAL(5,2) COMMENT '总出租率目标%',
    overall_efficiency_target DECIMAL(10,2) COMMENT '总体坪效目标',
    budget_total DECIMAL(14,2) COMMENT '总预算',
    description TEXT COMMENT '总体描述',
    prepared_by VARCHAR(64) COMMENT '编制人',
    approved_by VARCHAR(64) COMMENT '审批人',
    approval_date DATETIME COMMENT '审批时间',
    approval_comments TEXT COMMENT '审批意见',
    wf_instance_id BIGINT COMMENT '工作流实例ID',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态 0-禁用 1-启用',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    UNIQUE KEY uk_plan_year (plan_year),
    KEY idx_plan_status (plan_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='年度总计划表';

-- ============================================================
-- 3. 部门KPI目标表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_dept_target (
    id BIGINT NOT NULL COMMENT '主键',
    annual_plan_id BIGINT NOT NULL COMMENT '年度计划ID',
    department VARCHAR(30) NOT NULL COMMENT '部门 RECRUITMENT/OPERATIONS/FINANCE',
    dept_id BIGINT COMMENT '关联部门ID',
    indicator_id BIGINT NOT NULL COMMENT 'KPI指标ID',
    annual_target DECIMAL(14,4) COMMENT '年度目标',
    q1_target DECIMAL(14,4) COMMENT 'Q1目标',
    q2_target DECIMAL(14,4) COMMENT 'Q2目标',
    q3_target DECIMAL(14,4) COMMENT 'Q3目标',
    q4_target DECIMAL(14,4) COMMENT 'Q4目标',
    weight DECIMAL(5,2) COMMENT 'KPI权重%',
    measurement_rule VARCHAR(500) COMMENT '衡量标准描述',
    responsible_person VARCHAR(64) COMMENT '负责人',
    target_status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '目标状态 ACTIVE/ADJUSTED/ARCHIVED',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    KEY idx_annual_dept (annual_plan_id, department),
    KEY idx_indicator (indicator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门KPI目标表';

-- ============================================================
-- 4. 季度执行计划表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_quarterly (
    id BIGINT NOT NULL COMMENT '主键',
    annual_plan_id BIGINT NOT NULL COMMENT '年度计划ID',
    quarter TINYINT NOT NULL COMMENT '季度 1-4',
    plan_name VARCHAR(100) COMMENT '计划名称',
    year_quarter VARCHAR(7) COMMENT '年季标识 如2026-Q1',
    start_date DATE NOT NULL COMMENT '开始日期',
    end_date DATE NOT NULL COMMENT '结束日期',
    quarter_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/ACTIVE/COMPLETED/ADJUSTING',
    key_tasks TEXT COMMENT '关键任务',
    key_risks TEXT COMMENT '关键风险',
    responsible_person VARCHAR(64) COMMENT '负责人',
    participants TEXT COMMENT '参与者JSON',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    UNIQUE KEY uk_annual_quarter (annual_plan_id, quarter),
    KEY idx_year_quarter (year_quarter)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='季度执行计划表';

-- ============================================================
-- 5. 执行任务表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_task (
    id BIGINT NOT NULL COMMENT '主键',
    annual_plan_id BIGINT COMMENT '年度计划ID',
    quarterly_plan_id BIGINT COMMENT '季度计划ID',
    dept_target_id BIGINT COMMENT '部门目标ID',
    task_no VARCHAR(30) COMMENT '任务编号',
    task_name VARCHAR(200) NOT NULL COMMENT '任务名称',
    department VARCHAR(30) NOT NULL COMMENT '部门 RECRUITMENT/OPERATIONS/FINANCE',
    task_type VARCHAR(30) COMMENT '任务类型',
    target_value DECIMAL(14,4) COMMENT '目标值',
    actual_value DECIMAL(14,4) COMMENT '实际值',
    achievement_rate DECIMAL(5,2) COMMENT '达成率%',
    deadline DATE COMMENT '截止日期',
    assigned_to VARCHAR(64) COMMENT '负责人',
    assigned_dept_id BIGINT COMMENT '负责部门ID',
    priority VARCHAR(10) DEFAULT 'NORMAL' COMMENT '优先级 HIGH/NORMAL/LOW',
    task_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态 PENDING/IN_PROGRESS/COMPLETED/CANCELLED/OVERDUE',
    progress INT DEFAULT 0 COMMENT '进度 0-100',
    description TEXT COMMENT '任务描述',
    completion_date DATETIME COMMENT '完成时间',
    actual_results TEXT COMMENT '完成情况',
    parent_task_id BIGINT COMMENT '父任务ID',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    KEY idx_annual (annual_plan_id),
    KEY idx_quarterly (quarterly_plan_id),
    KEY idx_dept_target (dept_target_id),
    KEY idx_task_status (task_status),
    KEY idx_assigned (assigned_to),
    KEY idx_deadline (deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='执行任务表';

-- ============================================================
-- 6. KPI实际值快照表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_kpi_snapshot (
    id BIGINT NOT NULL COMMENT '主键',
    annual_plan_id BIGINT NOT NULL COMMENT '年度计划ID',
    dept_target_id BIGINT NOT NULL COMMENT '部门目标ID',
    snapshot_date DATE NOT NULL COMMENT '快照日期',
    snapshot_type VARCHAR(10) NOT NULL COMMENT '快照类型 WEEKLY/MONTHLY/QUARTERLY',
    period_label VARCHAR(20) COMMENT '周期标签 如2026-04',
    target_value DECIMAL(14,4) COMMENT '目标值',
    actual_value DECIMAL(14,4) COMMENT '实际值',
    achievement_rate DECIMAL(5,2) COMMENT '达成率%',
    yoy_value DECIMAL(14,4) COMMENT '去年同期值',
    calc_method VARCHAR(10) COMMENT '计算方式 AUTO/MANUAL/HYBRID',
    calc_detail TEXT COMMENT '计算明细JSON',
    snapshot_by VARCHAR(64) COMMENT '快照创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    UNIQUE KEY uk_target_date_type (dept_target_id, snapshot_date, snapshot_type),
    KEY idx_annual (annual_plan_id),
    KEY idx_snapshot_date (snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='KPI实际值快照表';

-- ============================================================
-- 7. 计划复盘记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_review (
    id BIGINT NOT NULL COMMENT '主键',
    annual_plan_id BIGINT NOT NULL COMMENT '年度计划ID',
    quarterly_plan_id BIGINT COMMENT '季度计划ID',
    review_type VARCHAR(20) NOT NULL COMMENT '复盘类型 WEEKLY/MONTHLY/QUARTERLY/ANNUAL',
    review_period VARCHAR(20) COMMENT '复盘周期 如2026-Q1',
    review_date DATE NOT NULL COMMENT '复盘日期',
    participants TEXT COMMENT '参与人JSON',
    summary TEXT COMMENT '成绩总结',
    issues TEXT COMMENT '存在问题',
    lessons TEXT COMMENT '经验教训',
    action_items TEXT COMMENT '后续行动',
    score DECIMAL(5,2) COMMENT '综合评分',
    review_status VARCHAR(20) DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PUBLISHED',
    prepared_by VARCHAR(64) COMMENT '编制人',
    sort_order INT DEFAULT 0 COMMENT '排序',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    KEY idx_annual (annual_plan_id),
    KEY idx_quarterly (quarterly_plan_id),
    KEY idx_review_type (review_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='计划复盘记录表';

-- ============================================================
-- 8. 目标调整记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS plan_adjustment (
    id BIGINT NOT NULL COMMENT '主键',
    annual_plan_id BIGINT NOT NULL COMMENT '年度计划ID',
    dept_target_id BIGINT NOT NULL COMMENT '部门目标ID',
    adjustment_no VARCHAR(30) COMMENT '调整编号',
    original_value DECIMAL(14,4) COMMENT '调整前值',
    proposed_value DECIMAL(14,4) COMMENT '建议值',
    adjustment_reason TEXT NOT NULL COMMENT '调整原因',
    effective_date DATE COMMENT '生效日期',
    adjustment_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PENDING_APPROVAL/APPROVED/REJECTED',
    approved_by VARCHAR(64) COMMENT '审批人',
    approval_date DATETIME COMMENT '审批时间',
    approval_comments TEXT COMMENT '审批意见',
    wf_instance_id BIGINT COMMENT '工作流实例ID',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志',
    PRIMARY KEY (id),
    KEY idx_annual (annual_plan_id),
    KEY idx_dept_target (dept_target_id),
    KEY idx_adjustment_status (adjustment_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='目标调整记录表';

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 种子数据：12条KPI指标定义
-- ============================================================

INSERT INTO plan_indicator (id, indicator_code, indicator_name, indicator_name_en, department, category, unit, calc_mode, calc_expression, data_source, sort_order, status) VALUES
-- 招商指标（4个）
(1, 'RECRUITMENT_LEASE_RATE', '出租率', 'Lease Rate', 'RECRUITMENT', '效率', '%', 'AUTO', '已租面积 / 总可租面积 * 100', 'asset_shop', 1, 1),
(2, 'RECRUITMENT_COMPLETION_RATE', '招商完成率', 'Recruitment Completion Rate', 'RECRUITMENT', '效率', '%', 'AUTO', '已签约商户数 / 目标商户数 * 100', 'lease_contract', 2, 1),
(3, 'RECRUITMENT_AVG_RENT', '平均租金单价', 'Average Rent Per Unit', 'RECRUITMENT', '收入', 'YUAN', 'AUTO', '月租金总额 / 总可租面积', 'contract_monthly_fee, asset_shop', 3, 1),
(4, 'RECRUITMENT_BRAND_COUNT', '品牌引进数', 'New Brand Count', 'RECRUITMENT', '质量', 'COUNT', 'AUTO', '期间新签约品牌数量', 'merchant_contract', 4, 1),
-- 营运指标（4个）
(5, 'OPERATIONS_SALES_ACHIEVEMENT', '销售额达成率', 'Sales Achievement Rate', 'OPERATIONS', '收入', '%', 'AUTO', '实际销售额 / 目标销售额 * 100', 'sales_report', 5, 1),
(6, 'OPERATIONS_TRAFFIC', '客流量', 'Customer Traffic', 'OPERATIONS', '效率', 'COUNT', 'MANUAL', '外部数据录入', NULL, 6, 1),
(7, 'OPERATIONS_RENT_SALES_RATIO', '租售比', 'Rent to Sales Ratio', 'OPERATIONS', '质量', 'RATIO', 'AUTO', '月租金总额 / 月销售额总额', 'contract_monthly_fee, sales_report', 7, 1),
(8, 'OPERATIONS_SATISFACTION', '商户满意度', 'Merchant Satisfaction', 'OPERATIONS', '质量', '%', 'MANUAL', '调查问卷录入', NULL, 8, 1),
-- 财务指标（4个）
(9, 'FINANCE_INCOME_ACHIEVEMENT', '收入达成率', 'Income Achievement Rate', 'FINANCE', '收入', '%', 'AUTO', '实际收入 / 目标收入 * 100', 'billing_bill, contract_monthly_fee', 9, 1),
(10, 'FINANCE_COLLECTION_RATE', '收缴率', 'Collection Rate', 'FINANCE', '效率', '%', 'AUTO', '已收金额 / 应收金额 * 100', 'billing_bill, billing_bill_item', 10, 1),
(11, 'FINANCE_COST_CONTROL', '费用控制率', 'Cost Control Rate', 'FINANCE', '效率', '%', 'HYBRID', '预算费用 / 实际费用 * 100', NULL, 11, 1),
(12, 'FINANCE_NOI', 'NOI', 'Net Operating Income', 'FINANCE', '收入', 'YUAN', 'HYBRID', '总收入 - 运营成本', 'billing_bill', 12, 1);

SELECT '计划管理模块初始化完成' AS status, '8张表 + 12条KPI指标' AS info;
