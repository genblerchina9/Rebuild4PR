-- ============================================================
-- 第二阶段报表测试数据
-- 用于验证：意向转化漏斗、品牌与业态结构、销售额统计、开业筹备进度
-- ============================================================

-- 1. 先查看有哪些铺位可用
-- SELECT id, shop_name FROM asset_shop WHERE deleted = 0 LIMIT 20;

-- ============================================================
-- PART 1: merchant_renovation（开业筹备进度）- 当前为空
-- ============================================================

-- 插入装修进度数据（使用已有的合同）
INSERT INTO merchant_renovation (id, contract_id, shop_id, brand_id, merchant_id, apply_date,
    planned_start_date, planned_end_date, actual_start_date, actual_end_date,
    renovation_type, renovation_budget, renovation_manager, status,
    blueprint_review_result, blueprint_review_date, acceptance_result, opening_date,
    create_time, update_time, deleted)
SELECT
    9000000000000000001 + ROW_NUMBER() OVER() * 10,
    c.id,
    c.asset_id,
    c.brand_id,
    c.merchant_id,
    DATE_SUB(c.contract_start, INTERVAL 20 DAY),  -- apply_date
    c.contract_start,  -- planned_start_date
    DATE_ADD(c.contract_start, INTERVAL 30 DAY),  -- planned_end_date
    CASE (ROW_NUMBER() OVER() % 5)
        WHEN 0 THEN DATE_ADD(c.contract_start, INTERVAL 2 DAY)  -- delayed
        WHEN 1 THEN DATE_ADD(c.contract_start, INTERVAL 0 DAY)  -- on time
        ELSE DATE_ADD(c.contract_start, INTERVAL -1 DAY)  -- early
    END,  -- actual_start_date
    CASE (ROW_NUMBER() OVER() % 4)
        WHEN 0 THEN DATE_ADD(DATE_ADD(c.contract_start, INTERVAL 30 DAY), INTERVAL 5 DAY)  -- delayed
        WHEN 1 THEN DATE_ADD(DATE_ADD(c.contract_start, INTERVAL 30 DAY), INTERVAL -2 DAY)  -- early
        ELSE DATE_ADD(c.contract_start, INTERVAL 30 DAY)  -- on time
    END,  -- actual_end_date
    CASE (ROW_NUMBER() OVER() % 3)
        WHEN 0 THEN 'STANDARD'
        WHEN 1 THEN 'SIMPLE'
        ELSE 'MAJOR'
    END,  -- renovation_type
    CASE (ROW_NUMBER() OVER() % 3)
        WHEN 0 THEN 50000.00
        WHEN 1 THEN 30000.00
        ELSE 80000.00
    END,  -- renovation_budget
    '张工',
    CASE (ROW_NUMBER() OVER() % 6)
        WHEN 0 THEN 'RENOVATING'
        WHEN 1 THEN 'PENDING_ACCEPTANCE'
        WHEN 2 THEN 'PENDING_OPENING'
        WHEN 3 THEN 'OPENED'
        WHEN 4 THEN 'COMPLETED'
        ELSE 'PENDING_ACCEPTANCE'
    END,  -- status
    'PASS',  -- blueprint_review_result
    DATE_ADD(c.contract_start, INTERVAL -10 DAY),  -- blueprint_review_date
    CASE
        WHEN ROW_NUMBER() OVER() % 6 IN (1, 2) THEN 'PASS'
        WHEN ROW_NUMBER() OVER() % 6 = 3 THEN 'FAIL'
        ELSE 'PENDING'
    END,  -- acceptance_result
    DATE_ADD(c.contract_start, INTERVAL 45 DAY),  -- opening_date
    NOW(), NOW(), 0
FROM (
    SELECT id, asset_id, brand_id, merchant_id, contract_start
    FROM merchant_contract
    WHERE deleted = 0 AND contract_status = 'ACTIVE'
    LIMIT 15
) c;

-- ============================================================
-- PART 2: merchant_intention（意向转化漏斗）- 数据太少
-- ============================================================

-- 当前只有1条ACTIVE意向，需要补充各状态数据
-- 先获取已有的铺位ID
INSERT INTO merchant_intention (id, intention_no, merchant_id, merchant_name, asset_id, asset_name,
    brand_id, brand_name, business_type_id, intention_date, proposed_rent, proposed_area,
    proposed_start_date, proposed_end_date, intention_status, contract_id,
    create_time, update_time, deleted)
SELECT
    9001000000000000001 + n * 10,
    CONCAT('YG', DATE_FORMAT(NOW(), '%Y%m'), LPAD(n, 4, '0')),
    m.id,
    m.merchant_name,
    s.id,
    s.shop_name,
    b.id,
    b.brand_name,
    s.business_type_id,
    DATE_SUB(CURDATE(), INTERVAL (n * 15 + 5) DAY),  -- intention_date 分散在过去几个月
    ROUND(30 + RAND() * 50, 2),  -- proposed_rent
    ROUND(50 + RAND() * 200, 2),  -- proposed_area
    DATE_ADD(CURDATE(), INTERVAL (30 + n * 10) DAY),  -- proposed_start_date
    DATE_ADD(CURDATE(), INTERVAL (365 + n * 30) DAY),  -- proposed_end_date
    CASE n
        WHEN 1 THEN 'CONVERTED'  -- 已转化
        WHEN 2 THEN 'CONVERTED'
        WHEN 3 THEN 'CANCELLED'  -- 已取消
        WHEN 4 THEN 'EXPIRED'  -- 已过期
        WHEN 5 THEN 'ACTIVE'  -- 有效意向
        WHEN 6 THEN 'ACTIVE'
        WHEN 7 THEN 'ACTIVE'
        ELSE 'ACTIVE'
    END,  -- intention_status
    CASE WHEN n <= 2 THEN  -- CONVERTED的关联合同
        (SELECT id FROM merchant_contract WHERE deleted = 0 AND contract_status = 'ACTIVE' LIMIT 1)
        ELSE NULL
    END,
    NOW(), NOW(), 0
FROM (
    SELECT 1 AS n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4
    UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8
) nums
CROSS JOIN (
    SELECT id, merchant_name FROM merchant_info WHERE deleted = 0 LIMIT 5
) m
CROSS JOIN (
    SELECT id, shop_name, business_type_id FROM asset_shop WHERE deleted = 0 AND status = 'AVAILABLE' LIMIT 5
) s
CROSS JOIN (
    SELECT id, brand_name FROM merchant_brand WHERE deleted = 0 LIMIT 5
) b
WHERE m.id IS NOT NULL AND s.id IS NOT NULL AND b.id IS NOT NULL
LIMIT 40;

-- ============================================================
-- PART 3: merchant_negotiation（洽谈记录）
-- ============================================================

INSERT INTO merchant_negotiation (id, merchant_id, brand_id, brand_name, asset_id,
    intention_id, negotiation_date, negotiation_type, negotiation_round,
    location, location_type, result, agreement_status, probability,
    create_time, update_time, deleted)
SELECT
    9002000000000000001 + n * 10,
    m.id,
    b.id,
    b.brand_name,
    s.id,
    i.id,
    DATE_SUB(CURDATE(), INTERVAL (n * 7 + 1) DAY),  -- negotiation_date
    CASE (n % 3) WHEN 0 THEN 'VISIT' WHEN 1 THEN 'PHONE' ELSE 'ONLINE' END,  -- negotiation_type
    CONCAT('第', (n % 3 + 1), '轮'),  -- negotiation_round
    '商场招商部',  -- location
    'OFFICE',  -- location_type
    CASE (n % 4)
        WHEN 0 THEN 'VISITED'
        WHEN 1 THEN 'INTERESTED'
        WHEN 2 THEN 'NEGOTIATING'
        ELSE 'NO_INTEREST'
    END,  -- result
    CASE (n % 3)
        WHEN 0 THEN 'AGREED'
        WHEN 1 THEN 'PENDING'
        ELSE 'NONE'
    END,  -- agreement_status
    ROUND(30 + RAND() * 60, 0),  -- probability
    NOW(), NOW(), 0
FROM (
    SELECT 1 AS n UNION SELECT 2 UNION SELECT 3 UNION SELECT 4
    UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8
    UNION SELECT 9 UNION SELECT 10
) nums
CROSS JOIN (
    SELECT id, merchant_name FROM merchant_info WHERE deleted = 0 LIMIT 5
) m
CROSS JOIN (
    SELECT id, brand_name FROM merchant_brand WHERE deleted = 0 LIMIT 5
) b
CROSS JOIN (
    SELECT id, shop_name FROM asset_shop WHERE deleted = 0 LIMIT 5
) s
CROSS JOIN (
    SELECT id FROM merchant_intention WHERE deleted = 0 AND intention_status = 'ACTIVE' LIMIT 5
) i
WHERE m.id IS NOT NULL AND b.id IS NOT NULL AND s.id IS NOT NULL
LIMIT 50;

-- ============================================================
-- 验证数据
-- ============================================================
-- SELECT COUNT(*) FROM merchant_renovation WHERE deleted = 0;
-- SELECT COUNT(*), intention_status FROM merchant_intention WHERE deleted = 0 GROUP BY intention_status;
-- SELECT COUNT(*) FROM merchant_negotiation WHERE deleted = 0;
