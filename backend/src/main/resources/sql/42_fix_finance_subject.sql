-- 修复 finance_subject 表结构（补充实体类中缺少的字段）
-- 先删除旧表再重建（数据会被清除）
DROP TABLE IF EXISTS `finance_subject`;
CREATE TABLE `finance_subject` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `erp_type` VARCHAR(20) NOT NULL DEFAULT 'NC' COMMENT 'ERP类型(NC/KINGDEE/SAP)',
    `fee_item_id` BIGINT DEFAULT NULL COMMENT '费用项ID',
    `fee_item_name` VARCHAR(200) DEFAULT NULL COMMENT '费用项名称',
    `fee_item_code` VARCHAR(100) DEFAULT NULL COMMENT '费用项编码',
    `subject_code` VARCHAR(100) DEFAULT NULL COMMENT '科目编码',
    `subject_name` VARCHAR(200) DEFAULT NULL COMMENT '科目名称',
    `supplier_id` BIGINT DEFAULT NULL COMMENT '往来单位ID',
    `supplier_code` VARCHAR(100) DEFAULT NULL COMMENT '往来单位代码',
    `supplier_name` VARCHAR(200) DEFAULT NULL COMMENT '往来单位名称',
    `channel_id` BIGINT DEFAULT NULL COMMENT '门店ID',
    `channel_code` VARCHAR(100) DEFAULT NULL COMMENT '门店代码',
    `channel_name` VARCHAR(200) DEFAULT NULL COMMENT '门店名称',
    `sign_company_name` VARCHAR(200) DEFAULT NULL COMMENT '签约公司名称',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_by` VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    `create_time` DATETIME DEFAULT NULL COMMENT '创建时间',
    `update_by` VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    `update_time` DATETIME DEFAULT NULL COMMENT '更新时间',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    KEY `idx_subject_fee` (`fee_item_id`),
    KEY `idx_subject_erp` (`erp_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科目对应表';
