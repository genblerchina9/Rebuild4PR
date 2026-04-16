USE mall_manage_system;

-- =====================================================
-- 商户-品牌关联表，支持一商户多品牌
-- =====================================================

DROP TABLE IF EXISTS `merchant_info_brand_rel`;
CREATE TABLE `merchant_info_brand_rel` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `merchant_id` bigint NOT NULL COMMENT '商户ID',
    `brand_id` bigint NOT NULL COMMENT '品牌ID',
    `sort_order` int DEFAULT 0 COMMENT '显示顺序',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_merchant_brand` (`merchant_id`, `brand_id`),
    KEY `idx_merchant_id` (`merchant_id`),
    KEY `idx_brand_id` (`brand_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户品牌关联表';

-- 将现有商户的 brand_id 数据迁移到关联表
INSERT INTO merchant_info_brand_rel (id, merchant_id, brand_id, deleted, create_by, create_time)
SELECT
    ROW_NUMBER() OVER (ORDER BY id) AS id,
    id AS merchant_id,
    brand_id AS brand_id,
    0 AS deleted,
    'system' AS create_by,
    NOW() AS create_time
FROM merchant_info
WHERE brand_id IS NOT NULL AND deleted = 0;
