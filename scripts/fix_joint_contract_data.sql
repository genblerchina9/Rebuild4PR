-- ================================================================
-- 修复联营合同测试数据
-- 问题1: sign_department 存的是"招商部"(名称), org过滤修复后能正确匹配
-- 问题2: sign_user_id 为 NULL, 设置为 admin (id=1)
-- 问题3: business_type 值错误 (APPAREL/COSMETICS/DIGITAL/CATERING → RETAIL/FOOD)
-- 问题4: category_id/category_name 为 NULL
-- 问题5: sales_dept_id 部分合同指向总部部门(id=2), 应指向门店销售部门
-- 问题6: 合同关联的铺位全部已删除(deleted=1), 需替换为有效铺位
-- ================================================================

-- 1. 修复 business_type: APPAREL/COSMETICS/DIGITAL → RETAIL, CATERING → FOOD
--    同时设置对应的 category
UPDATE joint_contract SET business_type = 'RETAIL', category_id = 101, category_name = '服装配饰' WHERE business_type = 'APPAREL' AND deleted = 0;
UPDATE joint_contract SET business_type = 'RETAIL', category_id = 102, category_name = '美妆品' WHERE business_type = 'COSMETICS' AND deleted = 0;
UPDATE joint_contract SET business_type = 'RETAIL', category_id = 104, category_name = '数码电子' WHERE business_type = 'DIGITAL' AND deleted = 0;
UPDATE joint_contract SET business_type = 'FOOD', category_id = 204, category_name = '快餐简餐' WHERE business_type = 'CATERING' AND deleted = 0;

-- 2. 修复 sign_user_id: 设置为 admin 用户 (id=1, realname=系统管理员)
UPDATE joint_contract SET sign_user_id = 1, sign_user_name = '系统管理员' WHERE sign_user_id IS NULL AND deleted = 0;

-- 3. 修复 sales_dept_id: 合同1,2 指向总部部门(id=2), 改为门店销售部门
UPDATE joint_contract SET sales_dept_id = 2042066018625847297, sales_dept_name = 'Dior' WHERE id = 3000000000000000001 AND deleted = 0;
UPDATE joint_contract SET sales_dept_id = 2042066655069536258, sales_dept_name = 'YSL' WHERE id = 3000000000000000002 AND deleted = 0;

-- 4. 修复铺位: 旧铺位全部 deleted=1, 替换为有效铺位
--    有效铺位: SP1775808817799(2042516342344806402), SP1775808817800(2042516343837978625), SP1775808817801(2042516345524088834), SP1775808817802(2042516347390554113), SP1775808817803(2042516349198299138)

-- 先删除旧关联
DELETE FROM joint_contract_shop WHERE contract_id IN (
  SELECT id FROM joint_contract WHERE deleted = 0
);

-- 重新关联有效铺位 (每个合同1个铺位, 合同2给2个铺位)
INSERT INTO joint_contract_shop (id, contract_id, shop_id) VALUES
(3000000000000001001, 3000000000000000001, 2042516342344806402),
(3000000000000001002, 3000000000000000002, 2042516343837978625),
(3000000000000001003, 3000000000000000002, 2042516345524088834),
(3000000000000001004, 3000000000000000003, 2042516347390554113),
(3000000000000001005, 3000000000000000004, 2042516349198299138);

-- 5. 验证
SELECT c.id, c.contract_no, c.business_type, c.category_id, c.category_name,
       c.sales_dept_id, c.sales_dept_name, c.sign_user_id, c.sign_user_name,
       s.shop_id
FROM joint_contract c
LEFT JOIN joint_contract_shop s ON s.contract_id = c.id
WHERE c.deleted = 0
ORDER BY c.id, s.shop_id;
