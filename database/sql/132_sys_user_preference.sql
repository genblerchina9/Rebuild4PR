-- =============================================================
-- Phase 0-A · Task 15
-- 用户偏好持久化（含税/去税切换、报表默认筛选等）
-- =============================================================

CREATE TABLE IF NOT EXISTS sys_user_preference (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    pref_key VARCHAR(64) NOT NULL COMMENT '偏好键，如 REPORT_TAX_MODE / REPORT_DEFAULT_ORG',
    pref_value VARCHAR(512) NULL COMMENT '偏好值（JSON 或字符串）',
    create_by VARCHAR(64) NULL,
    create_time DATETIME NULL,
    update_by VARCHAR(64) NULL,
    update_time DATETIME NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_key (user_id, pref_key),
    INDEX idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户偏好';
