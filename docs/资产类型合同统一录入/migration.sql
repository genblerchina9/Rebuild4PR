-- ============================================================
-- 资产类型合同统一录入 - 数据库迁移脚本
-- 执行顺序: 1. 结构变更 → 2. 编码规则注册
-- ============================================================

-- 1. merchant_contract 增加 asset_type 字段
ALTER TABLE merchant_contract
  ADD COLUMN asset_type VARCHAR(32) DEFAULT NULL COMMENT '资产类型: SHOP/OFFICE_SPACE/ADVERTISING/WAREHOUSE/PARKING/SHARED_SPACE'
  AFTER asset_ids;

-- 1.1 merchant_contract 增加 sign_date 字段
ALTER TABLE merchant_contract
  ADD COLUMN sign_date DATE DEFAULT NULL COMMENT '签订日期'
  AFTER sign_person_id;

-- 2. joint_contract 增加 asset_type 字段
ALTER TABLE joint_contract
  ADD COLUMN asset_type VARCHAR(32) DEFAULT 'SHOP' COMMENT '资产类型: SHOP/SHARED_SPACE'
  AFTER merchant_name;

-- 3. 联营合同-共享空间关联表
CREATE TABLE IF NOT EXISTS joint_contract_shared_space (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    contract_id BIGINT NOT NULL COMMENT '联营合同ID',
    shared_space_id BIGINT NOT NULL COMMENT '共享空间ID',
    UNIQUE KEY uk_contract_space (contract_id, shared_space_id),
    KEY idx_contract_id (contract_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联营合同-共享空间关联表';

-- 4. 注册租赁合同编码规则（6种资产类型）
INSERT INTO sys_code_rule (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, `separator`, date_format, seq_length, reset_cycle, pattern_desc, example, status, is_system)
VALUES
('CONTRACT_SHOP',          '铺位租赁合同编号',    'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-SH', '-', 'yyyyMMdd', 3, 'DAILY', '铺位租赁合同编号', 'HT-SH-20260424-001', 1, 1),
('CONTRACT_OFFICE_SPACE',  '写字楼租赁合同编号',  'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-OF', '-', 'yyyyMMdd', 3, 'DAILY', '写字楼租赁合同编号', 'HT-OF-20260424-001', 1, 1),
('CONTRACT_ADVERTISING',   '广告位租赁合同编号',  'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-AD', '-', 'yyyyMMdd', 3, 'DAILY', '广告位租赁合同编号', 'HT-AD-20260424-001', 1, 1),
('CONTRACT_WAREHOUSE',     '仓库租赁合同编号',    'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-WH', '-', 'yyyyMMdd', 3, 'DAILY', '仓库租赁合同编号',   'HT-WH-20260424-001', 1, 1),
('CONTRACT_PARKING',       '车位租赁合同编号',    'CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-PK', '-', 'yyyyMMdd', 3, 'DAILY', '车位租赁合同编号',   'HT-PK-20260424-001', 1, 1),
('CONTRACT_SHARED_SPACE',  '共享空间租赁合同编号','CONTRACT', 'AUTO', 'DATE_SEQ', 'HT-SS', '-', 'yyyyMMdd', 3, 'DAILY', '共享空间租赁合同编号','HT-SS-20260424-001', 1, 1);

-- 5. 注册联营合同编码规则（2种资产类型）
INSERT INTO sys_code_rule (rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, `separator`, date_format, seq_length, reset_cycle, pattern_desc, example, status, is_system)
VALUES
('JOINT_CONTRACT_SHOP',          '铺位联营合同编号',    'CONTRACT', 'AUTO', 'DATE_SEQ', 'JT-SH', '-', 'yyyyMMdd', 3, 'DAILY', '铺位联营合同编号',   'JT-SH-20260424-001', 1, 1),
('JOINT_CONTRACT_SHARED_SPACE',  '共享空间联营合同编号','CONTRACT', 'AUTO', 'DATE_SEQ', 'JT-SS', '-', 'yyyyMMdd', 3, 'DAILY', '共享空间联营合同编号','JT-SS-20260424-001', 1, 1);
