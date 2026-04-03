-- ============================================================
-- 编码规则配置 - 建表 + 初始数据
-- @since 2026-04-02
-- ============================================================

-- 1. 编码生成规则配置表
CREATE TABLE IF NOT EXISTS sys_code_rule (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_code     VARCHAR(64)  NOT NULL COMMENT '规则编码(唯一标识)',
    rule_name     VARCHAR(100) NOT NULL COMMENT '规则名称',
    biz_type      VARCHAR(64)  NOT NULL COMMENT '业务类型',
    gen_mode      VARCHAR(20)  NOT NULL DEFAULT 'AUTO' COMMENT '生成模式: AUTO自动/MANUAL手动',
    code_pattern  VARCHAR(20)  NOT NULL COMMENT '编码模式: DATE_SEQ/PURE_SEQ/HIERARCHICAL',

    -- 通用
    prefix        VARCHAR(20)  DEFAULT '' COMMENT '前缀',
    `separator`   VARCHAR(10)  DEFAULT '' COMMENT '分隔符',

    -- DATE_SEQ / PURE_SEQ
    date_format   VARCHAR(20)  DEFAULT '' COMMENT '日期格式(如yyyyMMdd)',
    seq_length    INT          DEFAULT 4 COMMENT '序列号位数',
    reset_cycle   VARCHAR(20)  DEFAULT 'DAILY' COMMENT '序列重置周期: DAILY/YEARLY/NEVER',

    -- HIERARCHICAL
    level_lengths VARCHAR(50)  DEFAULT NULL COMMENT '各级位数(逗号分隔, 如2,2,2,2,2,3)',
    max_level     INT          DEFAULT NULL COMMENT '最大层级',

    -- 显示
    pattern_desc  VARCHAR(200) COMMENT '编码格式说明',
    example       VARCHAR(50)  COMMENT '编码示例',

    -- 状态
    status        TINYINT      DEFAULT 1 COMMENT '状态(1启用 0停用)',
    is_system     TINYINT      DEFAULT 0 COMMENT '系统内置(1是 0否)',
    remark        VARCHAR(500) COMMENT '备注',

    -- 审计
    create_by     VARCHAR(50),
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by     VARCHAR(50),
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_rule_code (rule_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='编码生成规则配置';

-- 2. 编码序列号管理表
CREATE TABLE IF NOT EXISTS sys_code_sequence (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_id      BIGINT       NOT NULL COMMENT '规则ID',
    sequence_key VARCHAR(100) NOT NULL COMMENT '序列键(前缀+日期等)',
    current_val  INT          NOT NULL DEFAULT 0 COMMENT '当前序列值',
    create_time  DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_seq_key (rule_id, sequence_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='编码序列号管理';

-- 3. 预置规则数据
INSERT INTO sys_code_rule (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, `separator`, seq_length, reset_cycle, level_lengths, max_level, pattern_desc, example, is_system, status) VALUES
('DEPT',     '部门编码',   'DEPT',     'AUTO', 'HIERARCHICAL', '',    '',  0, 'NEVER', '2,2,2,2,2,3', 6, '层级编码：父级编码+本级段，各级位数可配置', '01->0101->010101',    1, 1),
('PRODUCT',  '商品编码',   'PRODUCT',  'AUTO', 'PURE_SEQ',     'PRD', '-', 6, 'NEVER', NULL, NULL, '前缀+分隔符+序列号，永不重置', 'PRD-000001',           1, 1),
('USER',     '用户编码',   'USER',     'AUTO', 'PURE_SEQ',     'USR', '-', 6, 'NEVER', NULL, NULL, '前缀+分隔符+序列号，永不重置', 'USR-000001',           1, 1),
('MERCHANT', '商户编码',   'MERCHANT', 'AUTO', 'PURE_SEQ',     'MCH', '-', 6, 'NEVER', NULL, NULL, '前缀+分隔符+序列号，永不重置', 'MCH-000001',           1, 1),
('CATEGORY', '品类编码',   'CATEGORY', 'AUTO', 'HIERARCHICAL', '',    '',  0, 'NEVER', '2,2,2',       3, '层级编码：按品类分级，支持3级', '01->0101->010101',    1, 1),
('BRAND',    '品牌编码',   'BRAND',    'AUTO', 'PURE_SEQ',     'BRD', '-', 4, 'NEVER', NULL, NULL, '前缀+分隔符+序列号，永不重置', 'BRD-0001',             1, 1),
('REGION',   '地区编码',   'REGION',   'AUTO', 'HIERARCHICAL', '',    '',  0, 'NEVER', '2,2,2,2',     4, '层级编码：省-市-区-街道，支持4级', '01->0101->010101->01010101', 1, 1);

-- 4. 系统管理菜单 - 编码规则
SET @system_parent_id = (SELECT id FROM sys_menu WHERE menu_name = '系统管理' AND menu_type = 'M' LIMIT 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES (910001, '编码规则', @system_parent_id, 16, 'codeRule', 'system/codeRule/index', 'C', 1, 1, 'system:codeRule:list', 'Code', 'admin', NOW(), 0);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES
(910002, '规则查询', 910001, 1, '', NULL, 'F', 1, 1, 'system:codeRule:query', '#', 'admin', NOW(), 0),
(910003, '规则编辑', 910001, 2, '', NULL, 'F', 1, 1, 'system:codeRule:edit', '#', 'admin', NOW(), 0);

-- 5. sys_user 新增 user_code 字段
ALTER TABLE sys_user ADD COLUMN user_code VARCHAR(50) DEFAULT NULL COMMENT '用户编码' AFTER username;
CREATE UNIQUE INDEX uk_user_code ON sys_user(user_code);
