-- ============================================================
-- 62: 资产编码规则初始化
-- 为6种资产类型注册全层级编码规则
-- 编码格式: {楼层编码}-{资产前缀}{序号}
-- 示例: BJ001-BLD0001-F10-SP001
-- ============================================================

-- 缩短建筑编码流水号 4位→2位（仅影响新建建筑）
UPDATE sys_code_rule SET seq_length = 2 WHERE rule_code = 'BUILDING' AND seq_length > 2;

-- 6种资产类型编码规则（PURE_SEQ，以楼层编码为父级）
INSERT INTO sys_code_rule (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, separator, seq_length, reset_cycle, pattern_desc, example, status, is_system)
VALUES
('SHOP',          '铺位编码',   'ASSET', 'AUTO', 'PURE_SEQ', 'SP', '-', 3, 'NEVER', '楼层编码+铺位前缀+3位流水号', 'BJ001-BLD01-F10-SP001', 1, 0),
('ADVERTISING',   '广告位编码', 'ASSET', 'AUTO', 'PURE_SEQ', 'AD', '-', 3, 'NEVER', '楼层编码+广告位前缀+3位流水号', 'BJ001-BLD01-F10-AD001', 1, 0),
('SHARED_SPACE',  '共享空间编码', 'ASSET', 'AUTO', 'PURE_SEQ', 'SS', '-', 3, 'NEVER', '楼层编码+共享空间前缀+3位流水号', 'BJ001-BLD01-F10-SS001', 1, 0),
('WAREHOUSE',     '仓库编码',   'ASSET', 'AUTO', 'PURE_SEQ', 'WH', '-', 3, 'NEVER', '楼层编码+仓库前缀+3位流水号', 'BJ001-BLD01-F10-WH001', 1, 0),
('PARKING',       '车位编码',   'ASSET', 'AUTO', 'PURE_SEQ', 'PK', '-', 3, 'NEVER', '楼层编码+车位前缀+3位流水号', 'BJ001-BLD01-F10-PK001', 1, 0),
('OFFICE_SPACE',  '写字间编码', 'ASSET', 'AUTO', 'PURE_SEQ', 'OF', '-', 3, 'NEVER', '楼层编码+写字间前缀+3位流水号', 'BJ001-BLD01-F10-OF001', 1, 0)
ON DUPLICATE KEY UPDATE rule_name = VALUES(rule_name), pattern_desc = VALUES(pattern_desc), example = VALUES(example);
