-- =============================================================
-- Phase 0-C · Task 6
-- 业务对象操作范围表（spec §5.6 Tier 3）
-- 类目 + 品牌精度，READ/WRITE 分开
-- 默认行为：无 scope 记录 = 全部可操作（向下兼容）
-- =============================================================

CREATE TABLE IF NOT EXISTS sys_user_scope (
    id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',

    -- 持有人
    holder_type VARCHAR(10) NOT NULL COMMENT '持有人类型：USER / DEPT',
    holder_id BIGINT NOT NULL COMMENT '持有人 ID（sys_user.id 或 sys_dept.id）',

    -- 范围对象
    scope_type VARCHAR(20) NOT NULL COMMENT '范围类型：CATEGORY / BRAND',
    scope_id BIGINT NOT NULL COMMENT '业务对象 ID（类目ID 或 品牌ID）',

    -- 权限
    permission_type VARCHAR(10) NOT NULL COMMENT 'READ / WRITE',

    -- 元数据
    create_by VARCHAR(64) NULL COMMENT '创建者',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    PRIMARY KEY (id),
    UNIQUE KEY uk_holder_scope (holder_type, holder_id, scope_type, scope_id, permission_type),
    INDEX idx_holder (holder_type, holder_id),
    INDEX idx_scope (scope_type, scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务对象操作范围（类目+品牌精度，READ/WRITE 分开）';
