-- ============================================================
-- 合同必录项数据修复脚本
-- 修复范围: 租赁合同(merchant_contract) + 联营合同(joint_contract)
-- 执行前请先备份数据
-- ============================================================

-- ===================== 一、租赁合同(merchant_contract) =====================

-- 问题汇总(共24条):
--   sign_date为空:        24条 (用 contract_start 前1个月填充)
--   asset_type为空:       24条 (全部为铺位, 固定填充 'SHOP')
--   brand_ids为空:        24条 (有brand_id, 从brand_id派生)
--   main_brand_id为空:    24条 (同brand_id)
--   opening_date为空:     24条 (用 contract_start 填充)
--   sign_company_ids为空:  2条 (变更历史合同, 从原合同继承)
--   org_id为空:            2条 (变更历史合同, 固定填充 1001)
--   dept_id为空:           2条 (变更历史合同, 固定填充 1102)
--   category_id为空:       2条 (变更历史合同, 固定填充 101)
--   category_name为空:     2条 (变更历史合同, 固定填充 '服装鞋帽')

-- 1.1 填充 asset_type = 'SHOP' (所有记录的 asset_id 都关联 asset_shop)
UPDATE merchant_contract
SET asset_type = 'SHOP'
WHERE deleted = 0
  AND (asset_type IS NULL OR asset_type = '');

-- 1.2 填充 sign_date (取 contract_start 前1个月作为签订日期)
UPDATE merchant_contract
SET sign_date = DATE_SUB(contract_start, INTERVAL 1 MONTH)
WHERE deleted = 0
  AND sign_date IS NULL
  AND contract_start IS NOT NULL;

-- 1.3 填充 brand_ids 和 main_brand_id (从已有 brand_id 派生)
UPDATE merchant_contract
SET brand_ids = CAST(brand_id AS CHAR),
    main_brand_id = brand_id
WHERE deleted = 0
  AND (brand_ids IS NULL OR brand_ids = '')
  AND brand_id IS NOT NULL;

-- 1.4 填充 opening_date (用 contract_start 代替)
UPDATE merchant_contract
SET opening_date = contract_start
WHERE deleted = 0
  AND opening_date IS NULL
  AND contract_start IS NOT NULL;

-- 1.5 修复变更历史合同(HT-B1F-003-H1, HT-B1F-003-H2): 继承原合同数据
-- 这两条是 id 9000000000000000001 和 9000000000000000002
UPDATE merchant_contract
SET org_id = 1001,
    dept_id = 1102,
    sign_company_ids = '1',
    sign_company = '咔咔茂物业管理有限公司',
    sign_person = '系统管理员',
    sign_person_id = 1,
    category_id = 101,
    category_name = '服装鞋帽'
WHERE deleted = 0
  AND id IN (9000000000000000001, 9000000000000000002)
  AND (org_id IS NULL OR sign_company_ids IS NULL OR category_id IS NULL);


-- ===================== 二、联营合同(joint_contract) =====================

-- 问题汇总(共1条):
--   sign_date为空: 1条 (JT2026030004, 用 start_date 前1个月填充)
--   opening_date为空: 1条 (JT2026030004, 用 start_date 填充)

-- 2.1 填充 sign_date
UPDATE joint_contract
SET sign_date = DATE_SUB(start_date, INTERVAL 1 MONTH)
WHERE deleted = 0
  AND sign_date IS NULL
  AND start_date IS NOT NULL;

-- 2.2 填充 opening_date (用 start_date 填充)
UPDATE joint_contract
SET opening_date = start_date
WHERE deleted = 0
  AND opening_date IS NULL
  AND start_date IS NOT NULL;
