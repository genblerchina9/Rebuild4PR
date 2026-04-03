-- ============================================================
-- 凭证操作权限表 - 控制用户对凭证定义的操作权限
-- ============================================================

CREATE TABLE IF NOT EXISTS `vc_voucher_auth` (
    `id` BIGINT NOT NULL COMMENT '主键（雪花ID）',
    `voucher_id` BIGINT NOT NULL COMMENT '凭证定义ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `user_name` VARCHAR(100) DEFAULT NULL COMMENT '用户名称（冗余，便于展示）',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_voucher_id` (`voucher_id`),
    KEY `idx_user_id` (`user_id`),
    UNIQUE KEY `uk_voucher_user` (`voucher_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='凭证操作权限表';
