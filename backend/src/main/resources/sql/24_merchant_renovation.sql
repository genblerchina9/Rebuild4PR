-- =====================================================
-- 24_merchant_renovation.sql
-- 装修管理建表
-- =====================================================

USE mall_manage_system;

CREATE TABLE IF NOT EXISTS merchant_renovation (
    id BIGINT NOT NULL COMMENT '装修ID',
    contract_id BIGINT DEFAULT NULL COMMENT '关联合同ID',
    shop_id BIGINT NOT NULL COMMENT '铺位ID',
    brand_id BIGINT DEFAULT NULL COMMENT '品牌ID',
    merchant_id BIGINT DEFAULT NULL COMMENT '商户ID',
    apply_date DATE DEFAULT NULL COMMENT '申请日期',
    planned_start_date DATE DEFAULT NULL COMMENT '计划开工日期',
    planned_end_date DATE DEFAULT NULL COMMENT '计划竣工日期',
    renovation_description TEXT COMMENT '装修方案描述',
    permit_date DATE DEFAULT NULL COMMENT '许可日期',
    permit_by VARCHAR(64) DEFAULT NULL COMMENT '许可人',
    actual_start_date DATE DEFAULT NULL COMMENT '实际开工日期',
    actual_end_date DATE DEFAULT NULL COMMENT '实际竣工日期',
    acceptance_date DATE DEFAULT NULL COMMENT '验收日期',
    acceptance_by VARCHAR(64) DEFAULT NULL COMMENT '验收人',
    acceptance_result VARCHAR(20) DEFAULT NULL COMMENT '验收结果：PASSED/FAILED',
    acceptance_remark TEXT COMMENT '验收备注',
    status VARCHAR(20) NOT NULL DEFAULT 'APPLIED' COMMENT '装修状态：APPLIED申请中/PERMITTED已许可/IN_PROGRESS装修中/COMPLETED已完工/ACCEPTED验收通过/REJECTED验收不通过',
    attachments TEXT COMMENT '附件JSON',
    status_flag TINYINT DEFAULT 1 COMMENT '启用状态：0停用 1正常',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark TEXT COMMENT '备注',
    PRIMARY KEY (id),
    KEY idx_contract_id (contract_id),
    KEY idx_shop_id (shop_id),
    KEY idx_merchant_id (merchant_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='装修管理表';
