-- 楼层业态配比表
-- 用于存储每个楼层的业态规划配置
-- Author: system
-- Date: 2026-02-14

CREATE TABLE IF NOT EXISTS floor_business_ratio (
    id BIGINT NOT NULL COMMENT '配比ID',
    floor_id BIGINT NOT NULL COMMENT '楼层ID',
    business_type_id BIGINT NOT NULL COMMENT '业态类型ID',
    target_ratio DECIMAL(10,2) DEFAULT 0.00 COMMENT '目标占比（%）',
    min_ratio DECIMAL(10,2) DEFAULT 0.00 COMMENT '最低占比（%）',
    max_ratio DECIMAL(10,2) DEFAULT 100.00 COMMENT '最高占比（%）',
    current_ratio DECIMAL(10,2) DEFAULT 0.00 COMMENT '当前实际占比（%）',
    target_area DECIMAL(15,2) DEFAULT 0.00 COMMENT '目标面积',
    current_area DECIMAL(15,2) DEFAULT 0.00 COMMENT '当前面积',
    target_count INT DEFAULT 0 COMMENT '目标铺位数',
    current_count INT DEFAULT 0 COMMENT '当前铺位数',
    year INT DEFAULT NULL COMMENT '年度',
    status TINYINT DEFAULT 1 COMMENT '状态：0停用 1正常',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    create_by VARCHAR(64) DEFAULT '' COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT '' COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark TEXT COMMENT '备注',
    PRIMARY KEY (id),
    KEY idx_floor_year (floor_id, year),
    KEY idx_business_type (business_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='楼层业态配比表';
