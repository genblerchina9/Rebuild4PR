-- ============================================================
-- 费用项-签约公司绑定 & 账单按签约公司拆分 - 数据库迁移
-- 执行顺序: 1. 结构变更 → 2. 关联表 → 3. 数据初始化
-- ============================================================

-- ===================== 第1步: 结构变更 =====================

-- 1.1 contract_fee_item 增加签约公司字段
ALTER TABLE contract_fee_item
  ADD COLUMN sign_company_id BIGINT DEFAULT NULL COMMENT '签约公司ID（关联sys_sign_company）' AFTER fee_item_name,
  ADD COLUMN sign_company_name VARCHAR(200) DEFAULT NULL COMMENT '签约公司名称（冗余）' AFTER sign_company_id;

-- 1.2 contract_monthly_fee 增加签约公司字段
ALTER TABLE contract_monthly_fee
  ADD COLUMN sign_company_id BIGINT DEFAULT NULL COMMENT '签约公司ID' AFTER fee_item_name,
  ADD COLUMN sign_company_name VARCHAR(200) DEFAULT NULL COMMENT '签约公司名称' AFTER sign_company_id;

-- 1.3 contract_payment_plan 增加签约公司字段
ALTER TABLE contract_payment_plan
  ADD COLUMN sign_company_id BIGINT DEFAULT NULL COMMENT '签约公司ID' AFTER contract_no,
  ADD COLUMN sign_company_name VARCHAR(200) DEFAULT NULL COMMENT '签约公司名称' AFTER sign_company_id;

-- 1.4 contract_payment_plan 增加签约公司索引（账单查询按签约公司筛选）
ALTER TABLE contract_payment_plan
  ADD INDEX idx_sign_company_id (sign_company_id);


-- ===================== 第2步: 关联表 =====================

-- 2.1 基础费用项-组织-签约公司默认绑定
CREATE TABLE IF NOT EXISTS base_fee_item_company (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    fee_item_id BIGINT NOT NULL COMMENT '基础费用项ID（关联base_fee_item）',
    org_id BIGINT NOT NULL COMMENT '组织ID（关联sys_organization）',
    sign_company_id BIGINT NOT NULL COMMENT '默认签约公司ID（关联sys_sign_company）',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_fee_org (fee_item_id, org_id),
    KEY idx_org_id (org_id),
    KEY idx_sign_company_id (sign_company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='基础费用项-组织-签约公司默认绑定';


-- ===================== 第3步: 现有数据初始化 =====================
-- 将已有费用的签约公司设为对应合同的第一个签约公司

-- 3.1 初始化 contract_fee_item 的签约公司
-- 取合同的 sign_company_ids（逗号分隔）中的第一个ID作为默认值
UPDATE contract_fee_item cfi
INNER JOIN merchant_contract mc ON cfi.contract_id = mc.id AND mc.deleted = 0
SET
  cfi.sign_company_id = CAST(
    SUBSTRING_INDEX(mc.sign_company_ids, ',', 1) AS UNSIGNED
  ),
  cfi.sign_company_name = (
    SELECT company_name FROM sys_sign_company
    WHERE id = CAST(SUBSTRING_INDEX(mc.sign_company_ids, ',', 1) AS UNSIGNED)
    AND deleted = 0
    LIMIT 1
  )
WHERE cfi.sign_company_id IS NULL
  AND mc.sign_company_ids IS NOT NULL
  AND mc.sign_company_ids != '';

-- 3.2 初始化 contract_monthly_fee 的签约公司
-- 从对应的 contract_fee_item 继承
UPDATE contract_monthly_fee cmf
INNER JOIN contract_fee_item cfi ON cmf.fee_item_id = cfi.fee_item_id
  AND cmf.contract_id = cfi.contract_id
  AND cfi.sign_company_id IS NOT NULL
SET
  cmf.sign_company_id = cfi.sign_company_id,
  cmf.sign_company_name = cfi.sign_company_name
WHERE cmf.sign_company_id IS NULL;

-- 3.3 对 monthly_fee 中仍未匹配到的，取合同第一个签约公司兜底
UPDATE contract_monthly_fee cmf
INNER JOIN merchant_contract mc ON cmf.contract_id = mc.id AND mc.deleted = 0
SET
  cmf.sign_company_id = CAST(
    SUBSTRING_INDEX(mc.sign_company_ids, ',', 1) AS UNSIGNED
  ),
  cmf.sign_company_name = (
    SELECT company_name FROM sys_sign_company
    WHERE id = CAST(SUBSTRING_INDEX(mc.sign_company_ids, ',', 1) AS UNSIGNED)
    AND deleted = 0
    LIMIT 1
  )
WHERE cmf.sign_company_id IS NULL
  AND mc.sign_company_ids IS NOT NULL
  AND mc.sign_company_ids != '';

-- 3.4 初始化 contract_payment_plan 的签约公司
-- 取该账单关联的月度费用中出现最多的签约公司
UPDATE contract_payment_plan cpp
INNER JOIN (
  SELECT cmf.payment_plan_id, cmf.sign_company_id, cmf.sign_company_name
  FROM contract_monthly_fee cmf
  INNER JOIN (
    SELECT payment_plan_id, sign_company_id, COUNT(*) AS cnt
    FROM contract_monthly_fee
    WHERE payment_plan_id IS NOT NULL AND sign_company_id IS NOT NULL
    GROUP BY payment_plan_id, sign_company_id
  ) t ON cmf.payment_plan_id = t.payment_plan_id AND cmf.sign_company_id = t.sign_company_id
  GROUP BY cmf.payment_plan_id, cmf.sign_company_id, cmf.sign_company_name
  HAVING cmf.sign_company_id = MAX(t.cnt)
) sub ON cpp.id = sub.payment_plan_id
SET
  cpp.sign_company_id = sub.sign_company_id,
  cpp.sign_company_name = sub.sign_company_name
WHERE cpp.sign_company_id IS NULL;

-- 3.5 对 payment_plan 仍未匹配到的，取合同第一个签约公司兜底
UPDATE contract_payment_plan cpp
INNER JOIN merchant_contract mc ON cpp.contract_id = mc.id AND mc.deleted = 0
SET
  cpp.sign_company_id = CAST(
    SUBSTRING_INDEX(mc.sign_company_ids, ',', 1) AS UNSIGNED
  ),
  cpp.sign_company_name = (
    SELECT company_name FROM sys_sign_company
    WHERE id = CAST(SUBSTRING_INDEX(mc.sign_company_ids, ',', 1) AS UNSIGNED)
    AND deleted = 0
    LIMIT 1
  )
WHERE cpp.sign_company_id IS NULL
  AND mc.sign_company_ids IS NOT NULL
  AND mc.sign_company_ids != '';


-- ===================== 第4步: 初始化默认绑定（示例） =====================
-- 根据当前测试库中的签约公司数据，为所有费用项绑定默认签约公司
-- org_id=1001 的两个公司: id=1(物业公司), id=2(乾坤公司)
-- 可根据实际业务调整

-- 租金、推广费 → 咔咔茂物业公司(id=1)
INSERT IGNORE INTO base_fee_item_company (fee_item_id, org_id, sign_company_id)
SELECT bf.id, 1001, 1
FROM base_fee_item bf
WHERE bf.deleted = 0 AND bf.status = 1
  AND bf.item_code IN ('RENT', 'PROMOTION_FEE', 'AD_FEE', 'POS_RENT', 'PARKING_FEE', 'TEMP_STORE_FEE');

-- 物业管理费、空调费 → 咔咔乾坤物业公司(id=2)
INSERT IGNORE INTO base_fee_item_company (fee_item_id, org_id, sign_company_id)
SELECT bf.id, 1001, 2
FROM base_fee_item bf
WHERE bf.deleted = 0 AND bf.status = 1
  AND bf.item_code IN ('PROPERTY_FEE', 'AIRCON_FEE');

-- 水电燃 → 咔咔乾坤物业公司(id=2)
INSERT IGNORE INTO base_fee_item_company (fee_item_id, org_id, sign_company_id)
SELECT bf.id, 1001, 2
FROM base_fee_item bf
WHERE bf.deleted = 0 AND bf.status = 1
  AND bf.item_code IN ('WATER_FEE', 'ELEC_FEE', 'GAS_FEE');

-- 保证金类 → 咔咔茂物业公司(id=1)
INSERT IGNORE INTO base_fee_item_company (fee_item_id, org_id, sign_company_id)
SELECT bf.id, 1001, 1
FROM base_fee_item bf
WHERE bf.deleted = 0 AND bf.status = 1
  AND bf.item_code IN ('DEPOSIT', 'UTILITY_DEPOSIT', 'DECORATION_DEPOSIT');


-- ===================== 第5步: 联营合同费用项签约公司 =====================

-- 5.1 joint_contract_fee_item 增加签约公司字段
ALTER TABLE joint_contract_fee_item
  ADD COLUMN sign_company_id BIGINT DEFAULT NULL COMMENT '签约公司ID（关联sys_sign_company）' AFTER fee_name,
  ADD COLUMN sign_company_name VARCHAR(200) DEFAULT NULL COMMENT '签约公司名称（冗余）' AFTER sign_company_id;

-- 5.2 初始化联营合同费用项的签约公司
-- sign_company_ids 存的是 JSON 数组格式如 [1] 或 [1,2]，需要去掉方括号后取第一个值
UPDATE joint_contract_fee_item jfi
INNER JOIN joint_contract jc ON jfi.contract_id = jc.id AND jc.deleted = 0
SET
  jfi.sign_company_id = CAST(
    TRIM(BOTH '"' FROM SUBSTRING_INDEX(
      REPLACE(REPLACE(jc.sign_company_ids, '[', ''), ']', ''), ',', 1
    )) AS UNSIGNED
  ),
  jfi.sign_company_name = (
    SELECT company_name FROM sys_sign_company
    WHERE id = CAST(
      TRIM(BOTH '"' FROM SUBSTRING_INDEX(
        REPLACE(REPLACE(jc.sign_company_ids, '[', ''), ']', ''), ',', 1
      )) AS UNSIGNED
    )
    AND deleted = 0
    LIMIT 1
  )
WHERE jfi.sign_company_id IS NULL
  AND jc.sign_company_ids IS NOT NULL
  AND jc.sign_company_ids != ''
  AND jc.sign_company_ids != '[]';
