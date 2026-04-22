-- =====================================================
-- 批量更新 merchant_contract 缺失字段
-- 填充：sign_person, sign_person_id, sign_company, sign_company_ids,
--        sales_dept_id, sales_dept_name, category_id, category_name,
--        business_type_name, sales_collection_method, payment_collection_type
-- =====================================================

-- 公共字段值说明:
-- sign_person_id = 1 (系统管理员 admin)
-- sign_person = '系统管理员'
-- sign_company = '北京华茂商业管理有限公司'
-- sign_company_ids = '1'
-- dept_id = 2 (招商部)

-- B1F 合同 (HT-B1F-001 ~ HT-B1F-010): 零售 RETAIL, 分类=服装鞋帽(101)
UPDATE merchant_contract SET
  dept_id = 2,
  sign_person = '系统管理员',
  sign_person_id = 1,
  sign_company = '北京华茂商业管理有限公司',
  sign_company_ids = '1',
  sales_dept_id = 2042066018625847297,
  sales_dept_name = 'Dior',
  business_type = 'RETAIL',
  business_type_name = '零售',
  category_id = 101,
  category_name = '服装鞋帽',
  sales_collection_method = 'POS',
  payment_collection_type = 'UNIFIED'
WHERE contract_no IN ('HT-B1F-001','HT-B1F-002','HT-B1F-003','HT-B1F-004','HT-B1F-005',
                      'HT-B1F-006','HT-B1F-007','HT-B1F-008','HT-B1F-009','HT-B1F-010');

-- 1F 合同 (HT-1F-001 ~ HT-1F-004): 零售 RETAIL, 分类=化妆品(102)
UPDATE merchant_contract SET
  dept_id = 2,
  sign_person = '系统管理员',
  sign_person_id = 1,
  sign_company = '北京华茂商业管理有限公司',
  sign_company_ids = '1',
  sales_dept_id = 2042067272630468610,
  sales_dept_name = '优衣库',
  business_type = 'RETAIL',
  business_type_name = '零售',
  category_id = 102,
  category_name = '化妆品',
  sales_collection_method = 'POS',
  payment_collection_type = 'UNIFIED'
WHERE contract_no IN ('HT-1F-001','HT-1F-002','HT-1F-003','HT-1F-004');

-- 2F 合同 (HT-2F-001 ~ HT-2F-005): 餐饮 FOOD, 分类=中餐(201)
UPDATE merchant_contract SET
  dept_id = 2,
  sign_person = '系统管理员',
  sign_person_id = 1,
  sign_company = '北京华茂商业管理有限公司',
  sign_company_ids = '1',
  sales_dept_id = 2042067378691833858,
  sales_dept_name = 'MUJI',
  business_type = 'FOOD',
  business_type_name = '餐饮',
  category_id = 201,
  category_name = '中餐',
  sales_collection_method = 'MERCHANT_REPORT',
  payment_collection_type = 'UNIFIED'
WHERE contract_no IN ('HT-2F-001','HT-2F-002','HT-2F-003','HT-2F-004','HT-2F-005');

-- 3F 合同 (HT-3F-001 ~ HT-3F-002): 娱乐 ENTERTAINMENT, 分类=影院(301)
UPDATE merchant_contract SET
  dept_id = 2,
  sign_person = '系统管理员',
  sign_person_id = 1,
  sign_company = '北京华茂商业管理有限公司',
  sign_company_ids = '1',
  sales_dept_id = 2042066655069536258,
  sales_dept_name = 'YSL',
  business_type = 'ENTERTAINMENT',
  business_type_name = '娱乐',
  category_id = 301,
  category_name = '影院',
  sales_collection_method = 'POS',
  payment_collection_type = 'SELF'
WHERE contract_no IN ('HT-3F-001','HT-3F-002');

-- 4F 合同 (HT-4F-001): 服务 SERVICE, 分类=教育培训(402)
UPDATE merchant_contract SET
  dept_id = 2,
  sign_person = '系统管理员',
  sign_person_id = 1,
  sign_company = '北京华茂商业管理有限公司',
  sign_company_ids = '1',
  sales_dept_id = 2042068525905281025,
  sales_dept_name = '肯德基',
  business_type = 'SERVICE',
  business_type_name = '服务',
  category_id = 402,
  category_name = '教育培训',
  sales_collection_method = 'AUTO_COLLECT',
  payment_collection_type = 'UNIFIED'
WHERE contract_no = 'HT-4F-001';
