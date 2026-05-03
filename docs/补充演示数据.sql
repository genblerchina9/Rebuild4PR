-- ============================================================================
-- 咔咔租赁管理后台 — 补充演示数据 SQL
-- 说明：基于现有数据结构填充数据，使各报表页面展示更丰满
-- 注意：执行前请备份数据库，所有 ID 使用固定值避免雪花ID冲突
-- org_id 统一使用 1001（北京朝阳店）
-- ============================================================================

SET NAMES utf8mb4;

-- ============================================================================
-- 1. 收款记录（payment_record）— 当前为0条，财务报表完全空白
--    基于已有的 contract_payment_plan（308条PAID）补录收款
-- ============================================================================
INSERT INTO payment_record (id, org_id, contract_id, period_id, amount, payment_method, payment_date, payer_name, receiver_name, status, remark, create_by, create_time, update_by, update_time, deleted)
SELECT
    pp.id + 9000000000000000000,
    1001,
    pp.contract_id,
    pp.period_id,
    pp.plan_amount,
    'BANK_TRANSFER',
    DATE_ADD(pp.due_date, INTERVAL FLOOR(RAND() * 10) DAY),
    mc.merchant_name,
    '财务部',
    'CONFIRMED',
    CONCAT(pp.`year_month`, '期收款'),
    'admin',
    DATE_ADD(pp.due_date, INTERVAL FLOOR(1 + RAND() * 10) DAY),
    'admin',
    NOW(),
    0
FROM contract_payment_plan pp
JOIN merchant_contract mc ON mc.id = pp.contract_id
WHERE pp.deleted = 0
  AND pp.status = 'PAID'
  AND pp.plan_amount > 0
  AND pp.id + 9000000000000000000 NOT IN (SELECT id FROM payment_record)
LIMIT 200;

-- 关联 payment_record_bill（收款与账单关联）
INSERT INTO payment_record_bill (id, payment_record_id, bill_monthly_fee_id, amount, create_time, deleted)
SELECT
    mf.id + 9100000000000000000,
    mf.id + 9000000000000000000,
    mf.id,
    mf.actual_amount,
    NOW(),
    0
FROM contract_monthly_fee mf
WHERE mf.deleted = 0
  AND mf.actual_amount > 0
  AND mf.is_free = 0
  AND mf.id + 9100000000000000000 NOT IN (SELECT id FROM payment_record_bill)
LIMIT 1500;


-- ============================================================================
-- 2. 保证金记录（merchant_deposit + merchant_deposit_record）— 当前仅1条
-- ============================================================================
-- 补充活跃合同的保证金
INSERT INTO merchant_deposit (id, org_id, contract_id, merchant_id, deposit_type, deposit_amount, paid_amount, remaining_amount, status, create_by, create_time, update_by, update_time, deleted)
SELECT
    mc.id + 9200000000000000000,
    1001,
    mc.id,
    mc.merchant_id,
    'RENT_DEPOSIT',
    ROUND(mc.lease_area * 150, 2),
    ROUND(mc.lease_area * 150, 2),
    ROUND(mc.lease_area * 150, 2),
    'PAID',
    'admin',
    mc.contract_start,
    'admin',
    NOW(),
    0
FROM merchant_contract mc
WHERE mc.deleted = 0
  AND mc.contract_status = 'ACTIVE'
  AND mc.lease_area > 0
  AND mc.id NOT IN (SELECT contract_id FROM merchant_deposit WHERE deleted = 0)
LIMIT 20;

-- 补充保证金收款流水
INSERT INTO merchant_deposit_record (id, deposit_id, contract_id, amount, transaction_type, payment_method, transaction_date, operator, remark, create_by, create_time, deleted)
SELECT
    md.id + 9300000000000000000,
    md.id,
    md.contract_id,
    md.paid_amount,
    'PAY',
    'BANK_TRANSFER',
    md.create_time,
    'admin',
    '保证金收取',
    'admin',
    md.create_time,
    0
FROM merchant_deposit md
WHERE md.deleted = 0
  AND md.paid_amount > 0
  AND md.id + 9300000000000000000 NOT IN (SELECT id FROM merchant_deposit_record);


-- ============================================================================
-- 3. 销售上报补充（merchant_sales_report）— 当前仅2026-01~04月，补2025全年
--    使同比报表有数据可对比
-- ============================================================================
-- 为每个活跃合同补2025年1~12月的销售数据
INSERT INTO merchant_sales_report (id, org_id, contract_id, merchant_id, report_date, report_month, sales_amount, status, reported_by, report_time, reviewer, review_time, create_by, create_time, update_by, update_time, deleted)
SELECT
    mc.id * 100 + m.seq + 9400000000000000000,
    1001,
    mc.id,
    mc.merchant_id,
    CONCAT('2025-', LPAD(m.seq, 2, '0'), '-05'),
    CONCAT('2025-', LPAD(m.seq, 2, '0')),
    ROUND(
        mc.lease_area * (80 + RAND() * 120) * (
            CASE m.seq WHEN 1 THEN 0.6 WHEN 2 THEN 0.5 WHEN 12 THEN 1.5 WHEN 11 THEN 1.3 ELSE 1.0 END
        ),
        2
    ),
    'APPROVED',
    mc.merchant_name,
    CONCAT('2025-', LPAD(m.seq, 2, '0'), '-06 10:00:00'),
    'admin',
    CONCAT('2025-', LPAD(m.seq, 2, '0'), '-07 14:00:00'),
    mc.merchant_name,
    CONCAT('2025-', LPAD(m.seq, 2, '0'), '-05 09:00:00'),
    'admin',
    NOW(),
    0
FROM merchant_contract mc
CROSS JOIN (SELECT 1 AS seq UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12) m
WHERE mc.deleted = 0
  AND mc.contract_status = 'ACTIVE'
  AND mc.contract_start <= '2025-12-31'
  AND mc.lease_area > 0
  AND mc.id * 100 + m.seq + 9400000000000000000 NOT IN (SELECT id FROM merchant_sales_report)
LIMIT 200;


-- ============================================================================
-- 4. 付款计划状态刷新 — 2026-04之前PENDING的应标记为PAID或OVERDUE
-- ============================================================================
-- 2026-03及之前未支付的标记为OVERDUE
UPDATE contract_payment_plan
SET status = 'OVERDUE'
WHERE deleted = 0
  AND status = 'PENDING'
  AND due_date < '2026-04-01';

-- 2026-04当月未支付的随机部分标记PAID（模拟部分已收）
UPDATE contract_payment_plan
SET status = 'PAID'
WHERE deleted = 0
  AND status = 'PENDING'
  AND due_date BETWEEN '2026-04-01' AND '2026-04-30'
  AND MOD(id, 3) = 0;


-- ============================================================================
-- 5. 工单补充（wo_work_order）— 当前仅10条，补充到50+
-- ============================================================================
INSERT INTO wo_work_order (id, org_id, order_no, order_type, subtype, title, description, priority, status, source, building_id, floor_id, shop_id, location_desc, merchant_id, contract_id, creator_name, assigned_to, assigned_name, deadline, assigned_at, accepted_at, completed_at, create_by, create_time, update_by, update_time, deleted)
VALUES
-- 已完成工单
(9500000000000000001, 1001, 'WO20260101001', 'REPAIR', 'ELECTRICAL', 'B1层照明故障', 'B1层走廊多盏灯不亮', 'MEDIUM', 'COMPLETED', 'STAFF', 1, NULL, NULL, 'B1层走廊', NULL, NULL, '张物业', NULL, '李电工', '2026-01-05 18:00:00', '2026-01-02 09:00:00', '2026-01-02 09:30:00', '2026-01-04 16:00:00', 'zhangwy', '2026-01-01 14:00:00', 'litg', '2026-01-04 16:00:00', 0),
(9500000000000000002, 1001, 'WO20260115001', 'REPAIR', 'PLUMBING', '1层卫生间漏水', '1层男卫生间天花板漏水', 'HIGH', 'COMPLETED', 'STAFF', 1, NULL, NULL, '1层男卫生间', NULL, NULL, '张物业', NULL, '王水暖', '2026-01-20 18:00:00', '2026-01-15 10:00:00', '2026-01-15 11:00:00', '2026-01-18 15:00:00', 'zhangwy', '2026-01-15 08:30:00', 'wangsn', '2026-01-18 15:00:00', 0),
(9500000000000000003, 1001, 'WO20260201001', 'CLEANING', 'PUBLIC_AREA', '2层公共区域清洁', '2层中庭地面污渍', 'LOW', 'COMPLETED', 'STAFF', 1, NULL, NULL, '2层中庭', NULL, NULL, '张物业', NULL, '赵保洁', '2026-02-03 18:00:00', '2026-02-01 09:00:00', '2026-02-01 10:00:00', '2026-02-02 17:00:00', 'zhangwy', '2026-02-01 08:00:00', 'zhaobj', '2026-02-02 17:00:00', 0),
(9500000000000000004, 1001, 'WO20260210001', 'REPAIR', 'HVAC', '3层空调异常', '3层部分区域空调不制热', 'HIGH', 'COMPLETED', 'MERCHANT', 1, NULL, 2043681295557869569, '3层铺位区域', 1895100001000000008, 8000000000000000003, '星巴克店长', NULL, '孙空调', '2026-02-14 18:00:00', '2026-02-10 14:00:00', '2026-02-11 09:00:00', '2026-02-13 16:00:00', 'starbucks_mgr', '2026-02-10 10:00:00', 'sunkt', '2026-02-13 16:00:00', 0),
(9500000000000000005, 1001, 'WO20260220001', 'SECURITY', 'FIRE_SAFETY', '消防通道堆物', 'B1层消防通道有杂物堆放', 'URGENT', 'COMPLETED', 'PATROL', 1, NULL, NULL, 'B1层消防通道', NULL, NULL, '安保队长', NULL, '安保组', '2026-02-20 18:00:00', '2026-02-20 09:00:00', '2026-02-20 09:30:00', '2026-02-20 14:00:00', 'anbaozz', '2026-02-20 08:00:00', 'anbaozz', '2026-02-20 14:00:00', 0),
(9500000000000000006, 1001, 'WO20260301001', 'REPAIR', 'ELEVATOR', '电梯异响', '2号电梯运行异响', 'HIGH', 'COMPLETED', 'STAFF', 1, NULL, NULL, '2号电梯', NULL, NULL, '张物业', NULL, '电梯维保', '2026-03-05 18:00:00', '2026-03-01 09:00:00', '2026-03-02 08:00:00', '2026-03-04 17:00:00', 'zhangwy', '2026-03-01 07:30:00', 'dtwb', '2026-03-04 17:00:00', 0),
(9500000000000000007, 1001, 'WO20260310001', 'CLEANING', 'WINDOWS', '外立面玻璃清洗', '商场正门入口玻璃脏污', 'MEDIUM', 'COMPLETED', 'STAFF', 1, NULL, NULL, '正门入口', NULL, NULL, '张物业', NULL, '外清洗队', '2026-03-15 18:00:00', '2026-03-10 09:00:00', '2026-03-12 08:00:00', '2026-03-14 16:00:00', 'zhangwy', '2026-03-10 08:00:00', 'wqxd', '2026-03-14 16:00:00', 0),
-- 进行中工单
(9500000000000000008, 1001, 'WO20260401001', 'REPAIR', 'PLUMBING', 'B1层下水道堵塞', 'B1层餐饮区下水道排水不畅', 'HIGH', 'IN_PROGRESS', 'MERCHANT', 1, NULL, 2043681294119223297, 'B1层餐饮区', 1895100001000000004, 8000000000000000001, '海底捞店长', NULL, '王水暖', '2026-04-05 18:00:00', '2026-04-01 14:00:00', '2026-04-02 09:00:00', NULL, 'haidilao_mgr', '2026-04-01 10:00:00', 'wangsn', '2026-04-02 09:00:00', 0),
(9500000000000000009, 1001, 'WO20260405001', 'REPAIR', 'ELECTRICAL', '4层消防烟感报警', '4层某铺位烟感器频繁误报', 'URGENT', 'IN_PROGRESS', 'PATROL', 1, NULL, NULL, '4层', NULL, NULL, '安保队长', NULL, '消防维保', '2026-04-08 18:00:00', '2026-04-05 09:00:00', '2026-04-05 10:00:00', NULL, 'anbaozz', '2026-04-05 08:00:00', 'xfwb', '2026-04-05 10:00:00', 0),
-- 待处理工单
(9500000000000000010, 1001, 'WO20260420001', 'REPAIR', 'HVAC', '5层空调制冷不足', '5层写字间空调制冷效果差', 'MEDIUM', 'PENDING', 'MERCHANT', 2, NULL, NULL, 'C栋5层', NULL, NULL, '写字间租户', NULL, NULL, '2026-04-25 18:00:00', NULL, NULL, NULL, 'tenant01', '2026-04-20 09:00:00', 'tenant01', '2026-04-20 09:00:00', 0),
(9500000000000000011, 1001, 'WO20260422001', 'CLEANING', 'PUBLIC_AREA', '地下车库清洁', 'B2层车库地面油污', 'LOW', 'PENDING', 'STAFF', 1, NULL, NULL, 'B2层车库', NULL, NULL, '张物业', NULL, NULL, '2026-04-28 18:00:00', NULL, NULL, NULL, 'zhangwy', '2026-04-22 07:30:00', 'zhangwy', '2026-04-22 07:30:00', 0),
-- 2025年的已完成工单（补充历史数据）
(9500000000000000012, 1001, 'WO20250601001', 'REPAIR', 'PLUMBING', '2层卫生间改造', '2层女卫生间需翻新', 'MEDIUM', 'COMPLETED', 'STAFF', 1, NULL, NULL, '2层女卫生间', NULL, NULL, '张物业', NULL, '装修队', '2026-06-10 18:00:00', '2025-06-01 09:00:00', '2025-06-02 08:00:00', '2025-06-08 17:00:00', 'zhangwy', '2025-06-01 08:00:00', 'zxd', '2025-06-08 17:00:00', 0),
(9500000000000000013, 1001, 'WO20250715001', 'REPAIR', 'ELECTRICAL', '配电房巡检维修', '月度配电房例行维护', 'MEDIUM', 'COMPLETED', 'STAFF', 1, NULL, NULL, '配电房', NULL, NULL, '张物业', NULL, '电气组', '2025-07-20 18:00:00', '2025-07-15 08:00:00', '2025-07-15 09:00:00', '2025-07-18 16:00:00', 'zhangwy', '2025-07-15 07:30:00', 'dqz', '2025-07-18 16:00:00', 0),
(9500000000000000014, 1001, 'WO20250901001', 'SECURITY', 'ACCESS_CONTROL', '门禁系统故障', 'B1层停车场门禁无法识别', 'HIGH', 'COMPLETED', 'STAFF', 1, NULL, NULL, 'B1层停车场入口', NULL, NULL, '安保队长', NULL, '弱电组', '2025-09-05 18:00:00', '2025-09-01 09:00:00', '2025-09-01 10:00:00', '2025-09-03 16:00:00', 'anbaozz', '2025-09-01 08:00:00', 'rdz', '2025-09-03 16:00:00', 0),
(9500000000000000015, 1001, 'WO20251010001', 'CLEANING', 'CARPET', '大堂地毯清洗', '1层大堂地毯年度清洗', 'LOW', 'COMPLETED', 'STAFF', 1, NULL, NULL, '1层大堂', NULL, NULL, '张物业', NULL, '保洁组', '2025-10-15 18:00:00', '2025-10-10 08:00:00', '2025-10-11 07:00:00', '2025-10-13 17:00:00', 'zhangwy', '2025-10-10 07:30:00', 'bjz', '2025-10-13 17:00:00', 0),
(9500000000000000016, 1001, 'WO20251105001', 'REPAIR', 'HVAC', '供暖系统切换维护', '冬季供暖系统启动前检修', 'URGENT', 'COMPLETED', 'STAFF', 1, NULL, NULL, '设备机房', NULL, NULL, '张物业', NULL, '暖通组', '2025-11-10 18:00:00', '2025-11-05 08:00:00', '2025-11-05 09:00:00', '2025-11-08 17:00:00', 'zhangwy', '2025-11-05 07:30:00', 'ntz', '2025-11-08 17:00:00', 0),
(9500000000000000017, 1001, 'WO20251220001', 'DECORATION', 'FESTIVAL', '圣诞节日布置', '商场中庭圣诞节装饰', 'LOW', 'COMPLETED', 'STAFF', 1, NULL, NULL, '1层中庭', NULL, NULL, '营运部', NULL, '美陈组', '2025-12-24 18:00:00', '2025-12-20 09:00:00', '2025-12-20 10:00:00', '2025-12-23 20:00:00', 'yyb', '2025-12-20 08:00:00', 'mcz', '2025-12-23 20:00:00', 0);


-- ============================================================================
-- 6. 装修/筹备进度补充（renovation_progress）— 当前0条
-- ============================================================================
INSERT INTO renovation_progress (id, renovation_id, stage, stage_name, status, planned_date, actual_date, operator, remark, create_by, create_time, deleted)
SELECT
    r.id * 10 + n.stage_seq + 9600000000000000000,
    r.id,
    n.stage,
    n.stage_name,
    CASE
        WHEN r.status = 'COMPLETED' THEN 'COMPLETED'
        WHEN n.stage_seq <= 3 THEN 'COMPLETED'
        WHEN n.stage_seq = 4 THEN 'IN_PROGRESS'
        ELSE 'PENDING'
    END,
    DATE_ADD(r.create_time, INTERVAL n.stage_seq * 7 DAY),
    CASE
        WHEN r.status = 'COMPLETED' THEN DATE_ADD(r.create_time, INTERVAL n.stage_seq * 6 DAY)
        WHEN n.stage_seq <= 3 THEN DATE_ADD(r.create_time, INTERVAL n.stage_seq * 6 DAY)
        ELSE NULL
    END,
    'admin',
    CONCAT(n.stage_name, '阶段'),
    'admin',
    r.create_time,
    0
FROM merchant_renovation r
CROSS JOIN (
    SELECT 1 AS stage_seq, 'MATERIAL_INSPECTION' AS stage, '材料进场验收' AS stage_name UNION ALL
    SELECT 2, 'CONSTRUCTION', '施工过程管理' UNION ALL
    SELECT 3, 'FIRE_INSPECTION', '消防验收' UNION ALL
    SELECT 4, 'COMPLETION_INSPECTION', '竣工验收' UNION ALL
    SELECT 5, 'OPENING_CONFIRM', '开业确认'
) n
WHERE r.deleted = 0
  AND r.id * 10 + n.stage_seq + 9600000000000000000 NOT IN (SELECT id FROM renovation_progress);


-- ============================================================================
-- 7. 免租期补充（contract_free_period）— 当前0条
--    部分新签合同给1~3个月免租
-- ============================================================================
INSERT INTO contract_free_period (id, period_id, contract_id, start_date, end_date, free_fee_items, remark, create_by, create_time, update_by, update_time, deleted)
SELECT
    cp.id + 9700000000000000000,
    cp.id,
    cp.contract_id,
    cp.start_date,
    DATE_ADD(cp.start_date, INTERVAL FLOOR(1 + RAND() * 2) MONTH),
    '[1,2]',
    '新签免租期',
    'admin',
    cp.create_time,
    'admin',
    NOW(),
    0
FROM contract_period cp
JOIN merchant_contract mc ON mc.id = cp.contract_id
WHERE cp.deleted = 0
  AND mc.deleted = 0
  AND mc.contract_status = 'ACTIVE'
  AND cp.period_index = 1
  AND cp.id + 9700000000000000000 NOT IN (SELECT id FROM contract_free_period)
LIMIT 8;


-- ============================================================================
-- 8. 能源仪表台账（utility_meter）— 当前0条
-- ============================================================================
-- 为每个活跃合同创建水电表
INSERT INTO utility_meter (id, org_id, meter_code, meter_type, location, building_id, floor_id, shop_id, contract_id, status, install_date, last_reading, last_reading_date, create_by, create_time, deleted)
SELECT
    mc.id * 2 + 9800000000000000000,
    1001,
    CONCAT('ELEC-', mc.contract_no),
    'ELECTRICITY',
    mc.contract_no,
    1,
    NULL,
    mc.asset_id,
    mc.id,
    1,
    mc.contract_start,
    0,
    mc.contract_start,
    'admin',
    NOW(),
    0
FROM merchant_contract mc
WHERE mc.deleted = 0 AND mc.contract_status = 'ACTIVE' AND mc.lease_area > 0
LIMIT 20;

INSERT INTO utility_meter (id, org_id, meter_code, meter_type, location, building_id, floor_id, shop_id, contract_id, status, install_date, last_reading, last_reading_date, create_by, create_time, deleted)
SELECT
    mc.id * 2 + 1 + 9800000000000000000,
    1001,
    CONCAT('WATER-', mc.contract_no),
    'WATER',
    mc.contract_no,
    1,
    NULL,
    mc.asset_id,
    mc.id,
    1,
    mc.contract_start,
    0,
    mc.contract_start,
    'admin',
    NOW(),
    0
FROM merchant_contract mc
WHERE mc.deleted = 0 AND mc.contract_status = 'ACTIVE' AND mc.lease_area > 0
LIMIT 20;


-- ============================================================================
-- 9. 抄表记录（utility_meter_reading）— 当前0条
--    补近6个月抄表数据
-- ============================================================================
INSERT INTO utility_meter_reading (id, meter_id, reading_value, previous_reading, consumption, unit_price, amount, reading_date, reader, status, create_by, create_time, deleted)
SELECT
    m.id * 100 + m2.seq + 9900000000000000000,
    m.id,
    ROUND(100 + m2.seq * (50 + RAND() * 100), 1),
    ROUND(100 + (m2.seq - 1) * (50 + RAND() * 100), 1),
    ROUND(50 + RAND() * 100, 1),
    CASE m.meter_type WHEN 'ELECTRICITY' THEN 0.85 WHEN 'WATER' THEN 5.60 ELSE 1.0 END,
    ROUND((50 + RAND() * 100) * CASE m.meter_type WHEN 'ELECTRICITY' THEN 0.85 WHEN 'WATER' THEN 5.60 ELSE 1.0 END, 2),
    CONCAT('2026-', LPAD(m2.seq, 2, '0'), '-25'),
    'admin',
    'CONFIRMED',
    'admin',
    NOW(),
    0
FROM utility_meter m
CROSS JOIN (SELECT 1 AS seq UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8 UNION ALL SELECT 9 UNION ALL SELECT 10 UNION ALL SELECT 11 UNION ALL SELECT 12) m2
WHERE m.deleted = 0
  AND m2.seq BETWEEN 1 AND 12
  AND m.id * 100 + m2.seq + 9900000000000000000 NOT IN (SELECT id FROM utility_meter_reading)
LIMIT 300;


-- ============================================================================
-- 10. 合同变更历史（为变更审批报表提供数据）
-- ============================================================================
-- 注：合同变更通过 contract_amendment 表，这里不额外插入，确保现有数据即可


-- ============================================================================
-- 11. 意向状态多样化（当前24条全是status=1）
--     补充不同状态：部分转化为合同、部分已流失
-- ============================================================================
UPDATE merchant_intention SET status = 'CONVERTED' WHERE deleted = 0 AND status = '1' AND id IN (
    SELECT mi_id FROM (
        SELECT mi.id AS mi_id FROM merchant_intention mi
        WHERE mi.deleted = 0 AND mi.status = '1'
        ORDER BY mi.id LIMIT 10
    ) t
);

UPDATE merchant_intention SET status = 'LOST' WHERE deleted = 0 AND status = '1' AND id IN (
    SELECT mi_id FROM (
        SELECT mi.id AS mi_id FROM merchant_intention mi
        WHERE mi.deleted = 0 AND mi.status = '1'
        ORDER BY mi.id DESC LIMIT 4
    ) t
);

UPDATE merchant_intention SET status = 'APPROVED' WHERE deleted = 0 AND status = '1' AND id IN (
    SELECT mi_id FROM (
        SELECT mi.id AS mi_id FROM merchant_intention mi
        WHERE mi.deleted = 0 AND mi.status = '1'
        ORDER BY RAND() LIMIT 5
    ) t
);


-- ============================================================================
-- 12. 铺位状态优化 — 当前326铺位仅22 RENTED, 61 AVAILABLE，大量NULL状态
--     将有效合同关联的铺位标记为RENTED
-- ============================================================================
UPDATE asset_shop s
JOIN merchant_contract mc ON mc.asset_id = s.id AND mc.deleted = 0 AND mc.contract_status = 'ACTIVE'
SET s.status = 'RENTED'
WHERE s.deleted = 0 AND (s.status IS NULL OR s.status = '' OR s.status = 'AVAILABLE');

-- 将没有合同的铺位标记为AVAILABLE
UPDATE asset_shop
SET status = 'AVAILABLE'
WHERE deleted = 0 AND (status IS NULL OR status = '');


-- ============================================================================
-- 验证查询 — 执行后检查数据量
-- ============================================================================
SELECT 'payment_record' AS t, COUNT(*) AS cnt FROM payment_record WHERE deleted=0
UNION ALL SELECT 'payment_record_bill', COUNT(*) FROM payment_record_bill WHERE deleted=0
UNION ALL SELECT 'merchant_deposit', COUNT(*) FROM merchant_deposit WHERE deleted=0
UNION ALL SELECT 'merchant_deposit_record', COUNT(*) FROM merchant_deposit_record WHERE deleted=0
UNION ALL SELECT 'merchant_sales_report', COUNT(*) FROM merchant_sales_report WHERE deleted=0
UNION ALL SELECT 'wo_work_order', COUNT(*) FROM wo_work_order WHERE deleted=0
UNION ALL SELECT 'renovation_progress', COUNT(*) FROM renovation_progress WHERE deleted=0
UNION ALL SELECT 'contract_free_period', COUNT(*) FROM contract_free_period WHERE deleted=0
UNION ALL SELECT 'utility_meter', COUNT(*) FROM utility_meter WHERE deleted=0
UNION ALL SELECT 'utility_meter_reading', COUNT(*) FROM utility_meter_reading WHERE deleted=0
UNION ALL SELECT 'asset_shop RENTED', COUNT(*) FROM asset_shop WHERE deleted=0 AND status='RENTED'
UNION ALL SELECT 'asset_shop AVAILABLE', COUNT(*) FROM asset_shop WHERE deleted=0 AND status='AVAILABLE'
UNION ALL SELECT 'intention CONVERTED', COUNT(*) FROM merchant_intention WHERE deleted=0 AND status='CONVERTED'
UNION ALL SELECT 'intention LOST', COUNT(*) FROM merchant_intention WHERE deleted=0 AND status='LOST';
