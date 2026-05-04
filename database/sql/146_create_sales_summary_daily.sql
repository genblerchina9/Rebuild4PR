-- =============================================================
-- Phase 0-B · Task 9
-- 销售日级快照表（spec §4.2）
-- 每日凌晨从 sales_record + sales_item + sales_payment 聚合产生
-- 支持报表层"实时（今日）+ 快照（历史）"双轨查询
-- =============================================================

CREATE TABLE IF NOT EXISTS sales_summary_daily (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',

    -- 维度
    org_id BIGINT NOT NULL COMMENT '组织ID（多门店）',
    store_id BIGINT NULL COMMENT '门店ID',
    sale_date DATE NOT NULL COMMENT '业务日期',
    business_mode VARCHAR(16) NOT NULL COMMENT 'JOINT / SELF_OP / LEASE_UNIFIED',
    partner_id BIGINT NULL COMMENT '对手方ID（商户/供应商）',
    brand_id BIGINT NULL COMMENT '品牌ID',
    category_id BIGINT NULL COMMENT '类目ID',
    floor_id BIGINT NULL COMMENT '楼层ID',
    shop_id BIGINT NULL COMMENT '铺位ID',
    sku_id BIGINT NULL COMMENT 'SKU ID',
    dept_id BIGINT NULL COMMENT '业务部门ID',

    -- 数量
    sales_qty DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销售数量',
    return_qty DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货数量',
    net_qty DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '净数量 = sales - return',

    -- 金额（含税/去税/税）
    sales_gross DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销售含税',
    sales_net DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销售去税',
    sales_tax DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '销项税',
    return_gross DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货含税',
    return_net DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货去税',
    return_tax DECIMAL(18,4) NOT NULL DEFAULT 0 COMMENT '退货税额',

    -- 成本（自营场景；联营 NULL）
    cost_gross DECIMAL(18,4) NULL COMMENT '成本含税',
    cost_net DECIMAL(18,4) NULL COMMENT '成本去税',
    cost_tax DECIMAL(18,4) NULL COMMENT '成本税额',

    -- 扣点（联营场景）
    commission_rate DECIMAL(6,4) NULL COMMENT '加权平均扣点率',
    commission_amount DECIMAL(18,4) NULL COMMENT '扣点金额',

    -- 毛利双口径
    gross_profit_gross DECIMAL(18,4) NULL COMMENT '毛利含税口径',
    gross_profit_net DECIMAL(18,4) NULL COMMENT '毛利去税口径',

    -- 客单/连带
    order_count INT NOT NULL DEFAULT 0 COMMENT '订单数',
    customer_count INT NOT NULL DEFAULT 0 COMMENT '客户数（去重）',
    unit_per_customer DECIMAL(8,4) NULL COMMENT '连带率 = qty / order_count',

    -- 元数据
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '快照生成时间',

    PRIMARY KEY (id),
    UNIQUE KEY uk_dim (org_id, sale_date, business_mode, partner_id, brand_id, category_id, floor_id, shop_id, sku_id, dept_id),
    INDEX idx_sale_date (sale_date),
    INDEX idx_org_date (org_id, sale_date),
    INDEX idx_org_date_mode (org_id, sale_date, business_mode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售日级快照（T+1 跑批）';
