-- 工单评论表
-- 用于商户与处理人之间的互动沟通
-- Author: system
-- Date: 2026-03-09

CREATE TABLE IF NOT EXISTS `wo_work_order_comment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `order_id` BIGINT NOT NULL COMMENT '工单ID',
  `user_id` BIGINT NOT NULL COMMENT '评论人ID',
  `user_name` VARCHAR(64) DEFAULT NULL COMMENT '评论人姓名',
  `user_type` VARCHAR(16) DEFAULT 'STAFF' COMMENT '用户类型: MERCHANT/STAFF/ADMIN',
  `avatar` VARCHAR(500) DEFAULT NULL COMMENT '评论人头像URL',
  `content` TEXT NOT NULL COMMENT '评论内容',
  `images` VARCHAR(2000) DEFAULT NULL COMMENT '评论图片JSON数组',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT DEFAULT 0 COMMENT '是否删除: 0否 1是',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单评论表';
