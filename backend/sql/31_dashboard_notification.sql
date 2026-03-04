-- ============================================================
-- 首页工作台 - 系统通知表
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_notification (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '通知ID',
  user_id         BIGINT NOT NULL COMMENT '接收用户ID',
  type            VARCHAR(20) NOT NULL COMMENT '通知类型: BUSINESS/APPROVAL/SYSTEM',
  title           VARCHAR(200) NOT NULL COMMENT '通知标题',
  content         VARCHAR(500) DEFAULT NULL COMMENT '通知详情',
  link            VARCHAR(500) DEFAULT NULL COMMENT '跳转链接(前端路由)',
  biz_type        VARCHAR(50) DEFAULT NULL COMMENT '关联业务类型: CONTRACT/BILLING/TASK/RENOVATION',
  biz_id          BIGINT DEFAULT NULL COMMENT '关联业务ID',
  read_status     TINYINT DEFAULT 0 COMMENT '0=未读 1=已读',
  priority        VARCHAR(10) DEFAULT 'NORMAL' COMMENT 'HIGH/NORMAL/LOW',
  create_time     DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  read_time       DATETIME DEFAULT NULL COMMENT '阅读时间',
  INDEX idx_user_read (user_id, read_status),
  INDEX idx_user_type (user_id, type),
  INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统通知表';
