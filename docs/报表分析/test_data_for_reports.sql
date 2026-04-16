-- ============================================================
-- 报表系统测试数据生成脚本（修正版）
-- 铺位编码已与实际数据库对齐
-- 执行前请确保已备份相关表数据
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 第1步：清理旧测试数据（可重复执行）
-- ============================================================
DELETE FROM merchant_sales_report WHERE id BETWEEN 7100000000000000001 AND 7100000000000000200;
DELETE FROM contract_monthly_fee WHERE id BETWEEN 6100000000000000001 AND 6100000000000000600;
DELETE FROM contract_payment_plan WHERE id BETWEEN 5100000000000000001 AND 5100000000000000200;
DELETE FROM wo_work_order WHERE id BETWEEN 9000000000000000001 AND 9000000000000000010;
DELETE FROM merchant_contract WHERE id BETWEEN 8000000000000000001 AND 8000000000000000021;

-- 重置铺位状态（先全部改回 AVAILABLE，再重新分配）
UPDATE asset_shop SET status = 'AVAILABLE', business_type_id = NULL WHERE deleted = 0;

-- ============================================================
-- 第2步：更新铺位 - 分配业态、设置出租状态
-- ============================================================

-- B1F: 大型超市 + 银行 + 餐饮
UPDATE asset_shop SET business_type_id = 106, status = 'RENTED' WHERE shop_code = 'SP-01' AND deleted = 0;   -- 300m² 大型超市
UPDATE asset_shop SET business_type_id = 501, status = 'RENTED' WHERE shop_code = 'SP-02' AND deleted = 0;   -- 200m² 银行
UPDATE asset_shop SET business_type_id = 204, status = 'RENTED' WHERE shop_code = 'SP-03' AND deleted = 0;   -- 80m² 快餐
UPDATE asset_shop SET business_type_id = 205, status = 'RENTED' WHERE shop_code = 'SP-04' AND deleted = 0;   -- 80m² 甜品饮品
UPDATE asset_shop SET business_type_id = 502 WHERE shop_code = 'SP-05' AND deleted = 0;                       -- 停车场(空置)
UPDATE asset_shop SET business_type_id = 101, status = 'RENTED' WHERE shop_code = 'SP-10' AND deleted = 0;   -- 80m² 服装
UPDATE asset_shop SET business_type_id = 102, status = 'RENTED' WHERE shop_code = 'SP-11' AND deleted = 0;   -- 80m² 化妆品
UPDATE asset_shop SET business_type_id = 103, status = 'RENTED' WHERE shop_code = 'SP-12' AND deleted = 0;   -- 80m² 珠宝
UPDATE asset_shop SET business_type_id = 104, status = 'RENTED' WHERE shop_code = 'SP-13' AND deleted = 0;   -- 80m² 数码
UPDATE asset_shop SET business_type_id = 105, status = 'RENTED' WHERE shop_code = 'SP-14' AND deleted = 0;   -- 80m² 家居

-- 1F: 服装/化妆品/数码 (用实际编码)
UPDATE asset_shop SET business_type_id = 101, status = 'RENTED' WHERE shop_code = 'SP1775808817797' AND deleted = 0;  -- 70m²
UPDATE asset_shop SET business_type_id = 101, status = 'RENTED' WHERE shop_code = 'SP1775808817798' AND deleted = 0;  -- 70m²
UPDATE asset_shop SET business_type_id = 205, status = 'RENTED' WHERE shop_code = 'SP1775808817805' AND deleted = 0;  -- 70m² 饮品
UPDATE asset_shop SET business_type_id = 204, status = 'RENTED' WHERE shop_code = 'SP1775808817807' AND deleted = 0;  -- 70m² 快餐
UPDATE asset_shop SET business_type_id = 104, status = 'RENTED' WHERE shop_code = 'SP92189212' AND deleted = 0;       -- 140m² 数码
UPDATE asset_shop SET business_type_id = 101 WHERE shop_code = 'SP1775810528711' AND deleted = 0;                      -- 89m² 空置

-- 2F: 服装/数码/家居/服务
UPDATE asset_shop SET business_type_id = 101, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F11SP0001' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 101, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F11SP0002' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 104, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F11SP0003' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 105, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F11SP0004' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 401, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F11SP0005' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 101 WHERE shop_code = 'BJ001BLD01F11SP0006' AND deleted = 0;  -- 空置

-- 3F: 餐饮+娱乐
UPDATE asset_shop SET business_type_id = 201, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F12SP0001' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 202, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F12SP0002' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 203, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F12SP0003' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 301, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F12SP0009' AND deleted = 0;  -- 220m² 影院
UPDATE asset_shop SET business_type_id = 304, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F12SP0010' AND deleted = 0;  -- 150m² 儿童乐园
UPDATE asset_shop SET business_type_id = 201 WHERE shop_code = 'BJ001BLD01F12SP0004' AND deleted = 0;  -- 空置

-- 4F: 大餐饮+运动
UPDATE asset_shop SET business_type_id = 201, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F13SP0009' AND deleted = 0;  -- 210m² 大餐饮
UPDATE asset_shop SET business_type_id = 305, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F13SP0010' AND deleted = 0;  -- 155m² 运动
UPDATE asset_shop SET business_type_id = 204, status = 'RENTED' WHERE shop_code = 'BJ001BLD01F13SP0001' AND deleted = 0;
UPDATE asset_shop SET business_type_id = 301 WHERE shop_code = 'BJ001BLD01F13SP0002' AND deleted = 0;  -- 空置


-- ============================================================
-- 第3步：插入合同数据 (21个)
-- ============================================================

INSERT INTO merchant_contract
  (id, contract_no, contract_type, org_id, dept_id, merchant_id, brand_id,
   asset_id, lease_area, contract_start, contract_end,
   business_type, rent_calculation, standard_rent, management_fee,
   deposit_amount, deposit_months, payment_method,
   contract_status, approval_status, status, deleted,
   create_by, create_time)
VALUES
-- ===== B1F (4个) =====
(8000000000000000001, 'HT-B1F-001', 'NEW', 1, 1, 1895100001000000004, 1895000000000000010,
 (SELECT id FROM asset_shop WHERE shop_code='SP-01' AND deleted=0), 300.00,
 '2025-01-01', '2027-12-31', 'RETAIL', 'FIXED', 45000.00, 9000.00, 135000.00, 3, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000002, 'HT-B1F-002', 'NEW', 1, 1, 1895100001000000006, 1895000000000000006,
 (SELECT id FROM asset_shop WHERE shop_code='SP-02' AND deleted=0), 200.00,
 '2025-03-01', '2028-02-28', 'FOOD', 'FIXED', 35000.00, 6000.00, 70000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000003, 'HT-B1F-003', 'NEW', 1, 1, 1895100001000000008, 1895000000000000004,
 (SELECT id FROM asset_shop WHERE shop_code='SP-03' AND deleted=0), 80.00,
 '2025-06-01', '2028-05-31', 'FOOD', 'GUARANTEED_HIGHER', 15000.00, 2400.00, 30000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000004, 'HT-B1F-004', 'NEW', 1, 1, 1895100001000000009, 1895000000000000005,
 (SELECT id FROM asset_shop WHERE shop_code='SP-04' AND deleted=0), 80.00,
 '2025-04-01', '2027-03-31', 'FOOD', 'FIXED', 12000.00, 2400.00, 24000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

-- ===== B1F + 服装/化妆品/珠宝/数码/家居 (5个) =====
(8000000000000000005, 'HT-B1F-005', 'NEW', 1, 1, 1895100001000000001, 1895000000000000001,
 (SELECT id FROM asset_shop WHERE shop_code='SP-10' AND deleted=0), 80.00,
 '2025-01-01', '2027-12-31', 'RETAIL', 'FIXED', 25000.00, 5000.00, 50000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000006, 'HT-B1F-006', 'NEW', 1, 1, 1895100001000000002, 1895000000000000002,
 (SELECT id FROM asset_shop WHERE shop_code='SP-11' AND deleted=0), 80.00,
 '2025-02-01', '2027-01-31', 'RETAIL', 'FIXED', 30000.00, 6000.00, 60000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000007, 'HT-B1F-007', 'NEW', 1, 1, 1895100001000000003, 1895000000000000015,
 (SELECT id FROM asset_shop WHERE shop_code='SP-12' AND deleted=0), 80.00,
 '2024-06-01', '2026-05-31', 'RETAIL', 'FIXED', 28000.00, 5600.00, 56000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000008, 'HT-B1F-008', 'NEW', 1, 1, 1895100001000000003, 1895000000000000014,
 (SELECT id FROM asset_shop WHERE shop_code='SP-13' AND deleted=0), 80.00,
 '2025-01-01', '2027-12-31', 'RETAIL', 'FIXED', 22000.00, 4400.00, 44000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000009, 'HT-B1F-009', 'NEW', 1, 1, 1895100001000000005, 1895000000000000001,
 (SELECT id FROM asset_shop WHERE shop_code='SP-14' AND deleted=0), 80.00,
 '2025-03-01', '2028-02-29', 'RETAIL', 'COMMISSION', 0.00, 4000.00, 0.00, 0, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

-- ===== 1F (4个) =====
(8000000000000000010, 'HT-1F-001', 'NEW', 1, 1, 1895100001000000006, 1895000000000000006,
 (SELECT id FROM asset_shop WHERE shop_code='SP1775808817797' AND deleted=0), 70.00,
 '2024-09-01', '2026-08-31', 'FOOD', 'FIXED', 18000.00, 3600.00, 36000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000011, 'HT-1F-002', 'NEW', 1, 1, 1895100001000000001, 1895000000000000001,
 (SELECT id FROM asset_shop WHERE shop_code='SP1775808817798' AND deleted=0), 70.00,
 '2025-01-01', '2027-12-31', 'RETAIL', 'FIXED', 20000.00, 4000.00, 40000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000012, 'HT-1F-003', 'NEW', 1, 1, 1895100001000000004, 1895000000000000009,
 (SELECT id FROM asset_shop WHERE shop_code='SP92189212' AND deleted=0), 140.00,
 '2025-02-01', '2028-01-31', 'RETAIL', 'FIXED', 42000.00, 8400.00, 84000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000013, 'HT-1F-004', 'NEW', 1, 1, 1895100001000000006, 1895000000000000006,
 (SELECT id FROM asset_shop WHERE shop_code='SP1775808817805' AND deleted=0), 70.00,
 '2025-05-01', '2027-04-30', 'FOOD', 'FIXED', 15000.00, 3000.00, 30000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

-- ===== 2F (5个) =====
(8000000000000000014, 'HT-2F-001', 'NEW', 1, 1, 1895100001000000001, 1895000000000000001,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F11SP0001' AND deleted=0), 80.00,
 '2025-04-01', '2027-03-31', 'RETAIL', 'FIXED', 20000.00, 4000.00, 40000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000015, 'HT-2F-002', 'NEW', 1, 1, 1895100001000000004, 1895000000000000010,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F11SP0002' AND deleted=0), 80.00,
 '2025-02-01', '2028-01-31', 'RETAIL', 'FIXED', 18000.00, 3600.00, 36000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000016, 'HT-2F-003', 'NEW', 1, 1, 1895100001000000003, 1895000000000000013,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F11SP0003' AND deleted=0), 80.00,
 '2025-06-01', '2028-05-31', 'RETAIL', 'FIXED', 22000.00, 4400.00, 44000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000017, 'HT-2F-004', 'NEW', 1, 1, 1895100001000000005, 1895000000000000003,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F11SP0004' AND deleted=0), 80.00,
 '2025-03-01', '2027-02-28', 'RETAIL', 'FIXED', 16000.00, 3200.00, 32000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000018, 'HT-2F-005', 'NEW', 1, 1, 1895100001000000010, 1895000000000000011,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F11SP0005' AND deleted=0), 80.00,
 '2025-05-01', '2027-04-30', 'SERVICE', 'FIXED', 12000.00, 2400.00, 24000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

-- ===== 3F (3个) =====
(8000000000000000019, 'HT-3F-001', 'NEW', 1, 1, 1895100001000000008, 1895000000000000004,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F12SP0001' AND deleted=0), 70.00,
 '2025-01-01', '2027-12-31', 'FOOD', 'FIXED', 25000.00, 5000.00, 50000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

(8000000000000000020, 'HT-3F-002', 'NEW', 1, 1, 1895100001000000007, 1895000000000000007,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F12SP0009' AND deleted=0), 220.00,
 '2024-12-01', '2027-11-30', 'ENTERTAINMENT', 'GUARANTEED_HIGHER', 55000.00, 11000.00, 110000.00, 2, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW()),

-- ===== 4F (2个) =====
(8000000000000000021, 'HT-4F-001', 'NEW', 1, 1, 1895100001000000008, 1895000000000000004,
 (SELECT id FROM asset_shop WHERE shop_code='BJ001BLD01F13SP0009' AND deleted=0), 210.00,
 '2025-01-01', '2028-12-31', 'FOOD', 'FIXED', 60000.00, 12000.00, 180000.00, 3, 'MONTHLY',
 'ACTIVE', 'APPROVED', 1, 0, 'admin', NOW())
ON DUPLICATE KEY UPDATE contract_no = VALUES(contract_no);


-- ============================================================
-- 第4步：插入销售数据（6个月）
-- ============================================================

DROP TEMPORARY TABLE IF EXISTS tmp_months;
CREATE TEMPORARY TABLE tmp_months (month_val INT, month_str VARCHAR(7), season_factor DECIMAL(5,2));
INSERT INTO tmp_months VALUES
  (10, '2025-10', 0.85), (11, '2025-11', 0.95), (12, '2025-12', 1.40),
  (1, '2026-01', 0.75), (2, '2026-02', 0.80), (3, '2026-03', 0.90);

SET @row_num = 7100000000000000000;
INSERT INTO merchant_sales_report
  (id, merchant_id, shop_id, contract_id, report_month, period_type, sales_amount,
   report_type, reported_by, report_time, status, create_by, create_time, deleted)
SELECT
  @row_num := @row_num + 1,
  c.merchant_id,
  c.asset_id,
  c.id,
  m.month_str,
  'MONTHLY',
  ROUND(c.lease_area * m.season_factor * (
    CASE c.business_type
      WHEN 'RETAIL' THEN CASE WHEN c.standard_rent >= 30000 THEN 1100 ELSE 750 END
      WHEN 'FOOD' THEN 1400
      WHEN 'ENTERTAINMENT' THEN 450
      WHEN 'SERVICE' THEN 550
      ELSE 650
    END
  ) * (0.8 + RAND() * 0.4), 2),
  'OPERATION_PROXY',
  'admin',
  CONCAT(m.month_str, '-05 10:00:00'),
  'APPROVED',
  'admin',
  CONCAT(m.month_str, '-05 10:00:00'),
  0
FROM merchant_contract c
CROSS JOIN tmp_months m
WHERE c.id BETWEEN 8000000000000000001 AND 8000000000000000021
  AND c.deleted = 0
ORDER BY c.id, m.month_val;

DROP TEMPORARY TABLE tmp_months;


-- ============================================================
-- 第5步：插入月度费用（租金+物业费）
-- ============================================================

DROP TEMPORARY TABLE IF EXISTS tmp_fee_months;
CREATE TEMPORARY TABLE tmp_fee_months (month_val INT, month_str VARCHAR(7), is_paid TINYINT);
INSERT INTO tmp_fee_months VALUES
  (10, '2025-10', 1), (11, '2025-11', 1), (12, '2025-12', 0),
  (1, '2026-01', 1), (2, '2026-02', 1), (3, '2026-03', 0);

-- 固定租金
SET @row_num = 6100000000000000000;
INSERT INTO contract_monthly_fee
  (id, contract_id, fee_source, fee_type, `year_month`, fee_item_name, calc_type,
   fixed_rent_amount, original_amount, actual_amount, status, paid_amount,
   is_free, is_increase_applied, deleted, create_by, create_time)
SELECT
  @row_num := @row_num + 1,
  c.id, 'CONTRACT', 'NORMAL',
  m.month_str,
  '固定租金', 'FIXED',
  c.standard_rent,
  c.standard_rent,
  c.standard_rent,
  CASE WHEN m.is_paid = 1 THEN 'PAID' ELSE 'PENDING' END,
  CASE WHEN m.is_paid = 1 THEN c.standard_rent ELSE 0 END,
  0, 0, 0, 'admin', NOW()
FROM merchant_contract c
CROSS JOIN tmp_fee_months m
WHERE c.id BETWEEN 8000000000000000001 AND 8000000000000000021
  AND c.deleted = 0 AND c.standard_rent > 0
ORDER BY c.id, m.month_val;

-- 物业管理费
INSERT INTO contract_monthly_fee
  (id, contract_id, fee_source, fee_type, `year_month`, fee_item_name, calc_type,
   original_amount, actual_amount, status, paid_amount,
   is_free, is_increase_applied, deleted, create_by, create_time)
SELECT
  @row_num := @row_num + 1,
  c.id, 'CONTRACT', 'NORMAL',
  m.month_str,
  '物业管理费', 'FIXED',
  c.management_fee,
  c.management_fee,
  CASE WHEN m.is_paid = 1 THEN 'PAID' ELSE 'PENDING' END,
  CASE WHEN m.is_paid = 1 THEN c.management_fee ELSE 0 END,
  0, 0, 0, 'admin', NOW()
FROM merchant_contract c
CROSS JOIN tmp_fee_months m
WHERE c.id BETWEEN 8000000000000000001 AND 8000000000000000021
  AND c.deleted = 0 AND c.management_fee > 0
ORDER BY c.id, m.month_val;

DROP TEMPORARY TABLE tmp_fee_months;


-- ============================================================
-- 第6步：插入收付计划（含逾期）
-- ============================================================

DROP TEMPORARY TABLE IF EXISTS tmp_plan_months;
CREATE TEMPORARY TABLE tmp_plan_months (month_val INT, month_str VARCHAR(7), is_paid TINYINT);
INSERT INTO tmp_plan_months VALUES
  (10, '2025-10', 1), (11, '2025-11', 1), (12, '2025-12', 0),
  (1, '2026-01', 1), (2, '2026-02', 1), (3, '2026-03', 0);

SET @row_num = 5100000000000000000;
INSERT INTO contract_payment_plan
  (id, bill_no, fee_source, contract_id, contract_no, merchant_name, brand_name, asset_name,
   plan_date, due_date, plan_amount, paid_amount, status, overdue_days,
   deleted, create_by, create_time)
SELECT
  @row_num := @row_num + 1,
  CONCAT('PP-', c.contract_no, '-', REPLACE(m.month_str, '-', '')),
  'CONTRACT',
  c.id,
  c.contract_no,
  (SELECT merchant_name FROM merchant_info WHERE id = c.merchant_id LIMIT 1),
  (SELECT brand_name FROM merchant_brand WHERE id = c.brand_id LIMIT 1),
  (SELECT shop_name FROM asset_shop WHERE id = c.asset_id LIMIT 1),
  CONCAT(m.month_str, '-01'),
  CONCAT(m.month_str, '-15'),
  c.standard_rent + c.management_fee,
  CASE WHEN m.is_paid = 1 THEN c.standard_rent + c.management_fee ELSE 0 END,
  CASE
    WHEN m.is_paid = 1 THEN 'PAID'
    WHEN c.id IN (8000000000000000007, 8000000000000000010) AND m.month_str IN ('2025-12', '2026-03') THEN 'OVERDUE'
    WHEN c.id = 8000000000000000014 AND m.month_str = '2026-03' THEN 'OVERDUE'
    ELSE 'PENDING'
  END,
  CASE
    WHEN c.id IN (8000000000000000007, 8000000000000000010) AND m.month_str = '2025-12' THEN DATEDIFF('2026-04-16', '2025-12-15')
    WHEN c.id IN (8000000000000000007, 8000000000000000010) AND m.month_str = '2026-03' THEN DATEDIFF('2026-04-16', '2026-03-15')
    WHEN c.id = 8000000000000000014 AND m.month_str = '2026-03' THEN DATEDIFF('2026-04-16', '2026-03-15')
    ELSE 0
  END,
  0, 'admin', NOW()
FROM merchant_contract c
CROSS JOIN tmp_plan_months m
WHERE c.id BETWEEN 8000000000000000001 AND 8000000000000000021
  AND c.deleted = 0 AND c.standard_rent > 0
ORDER BY c.id, m.month_val;

DROP TEMPORARY TABLE tmp_plan_months;


-- ============================================================
-- 第7步：插入维修工单数据
-- ============================================================

INSERT INTO wo_work_order
  (id, order_no, order_type, subtype, title, description, priority, status,
   source, building_id, floor_id, shop_id, assigned_to, deadline,
   location_desc, deleted, create_by, create_time)
VALUES
(9000000000000000001, 'WO-202510-001', 'REPAIR', 'ELECTRICAL', 'B1F超市照明故障', 'B1F大型超市入口照明灯不亮', 'HIGH', 'COMPLETED',
 'INTERNAL', 2042223609020600321, 2042237423061487617,
 (SELECT id FROM asset_shop WHERE shop_code='SP-01' AND deleted=0 LIMIT 1),
 1, '2025-10-15', 'B1F入口处', 0, 'admin', '2025-10-10 09:00:00'),

(9000000000000000002, 'WO-202511-001', 'REPAIR', 'PLUMBING', '1F卫生间水管漏水', '一层东侧卫生间水管破裂', 'URGENT', 'COMPLETED',
 'MERCHANT', 2042223609020600321, 2042237425934585858, NULL,
 1, '2025-11-08', '1F卫生间', 0, 'admin', '2025-11-05 14:30:00'),

(9000000000000000003, 'WO-202511-002', 'REPAIR', 'HVAC', '2F空调不制热', '二层服装区域空调制热效果差', 'NORMAL', 'COMPLETED',
 'INTERNAL', 2042223609020600321, 2042237428853821441, NULL,
 1, '2025-11-20', '2F服装区', 0, 'admin', '2025-11-15 10:00:00'),

(9000000000000000004, 'WO-202512-001', 'REPAIR', 'ELECTRICAL', '3F影院电路跳闸', '三层影院放映厅频繁跳闸', 'HIGH', 'COMPLETED',
 'MERCHANT', 2042223609020600321, 2042237431714336770, NULL,
 1, '2025-12-10', '3F影院', 0, 'admin', '2025-12-05 16:00:00'),

(9000000000000000005, 'WO-202601-001', 'REPAIR', 'FIRE_SAFETY', '4F消防喷淋头损坏', '四层运动馆消防喷淋头老化需更换', 'URGENT', 'COMPLETED',
 'INTERNAL', 2042223609020600321, 2042237434620989442, NULL,
 1, '2026-01-10', '4F运动馆', 0, 'admin', '2026-01-05 08:30:00'),

(9000000000000000006, 'WO-202602-001', 'REPAIR', 'PLUMBING', 'B1F排水管道堵塞', 'B1F餐饮区排水管道严重堵塞', 'HIGH', 'COMPLETED',
 'MERCHANT', 2042223609020600321, 2042237423061487617,
 (SELECT id FROM asset_shop WHERE shop_code='SP-03' AND deleted=0 LIMIT 1),
 1, '2026-02-08', 'B1F餐饮区', 0, 'admin', '2026-02-03 11:00:00'),

(9000000000000000007, 'WO-202602-002', 'MAINTENANCE', 'HVAC', '1F中央空调滤网清洗', '一层空调系统定期维护', 'NORMAL', 'COMPLETED',
 'INTERNAL', 2042223609020600321, 2042237425934585858, NULL,
 1, '2026-02-20', '1F全层', 0, 'admin', '2026-02-15 09:00:00'),

(9000000000000000008, 'WO-202603-001', 'REPAIR', 'ELECTRICAL', '2F扶梯故障停运', '2F扶梯突然停运需紧急维修', 'URGENT', 'IN_PROGRESS',
 'PUBLIC', 2042223609020600321, 2042237428853821441, NULL,
 1, '2026-03-20', '2F电梯口', 0, 'admin', '2026-03-18 07:45:00'),

(9000000000000000009, 'WO-202603-002', 'REPAIR', 'PLUMBING', '3F天花板渗水', '三层中餐厅上方天花板渗水', 'HIGH', 'IN_PROGRESS',
 'MERCHANT', 2042223609020600321, 2042237431714336770, NULL,
 1, '2026-03-25', '3F中餐厅', 0, 'admin', '2026-03-20 13:00:00'),

(9000000000000000010, 'WO-202603-003', 'MAINTENANCE', 'OTHER', '4F墙面翻新维护', '四层公共区域墙面需翻新', 'LOW', 'PENDING',
 'INTERNAL', 2042223609020600321, 2042237434620989442, NULL,
 NULL, '2026-04-15', '4F公共区域', 0, 'admin', '2026-03-25 10:00:00')
ON DUPLICATE KEY UPDATE title = VALUES(title);


-- ============================================================
-- 验证
-- ============================================================

SELECT '=== 铺位状态 ===' AS info;
SELECT status, COUNT(*) AS cnt FROM asset_shop WHERE deleted = 0 GROUP BY status;

SELECT '=== 合同 ===' AS info;
SELECT COUNT(*) AS cnt FROM merchant_contract WHERE deleted = 0 AND id BETWEEN 8000000000000000001 AND 8000000000000000021;

SELECT '=== 销售 ===' AS info;
SELECT report_month, COUNT(*) AS cnt, ROUND(SUM(sales_amount), 0) AS total FROM merchant_sales_report WHERE deleted = 0 GROUP BY report_month ORDER BY report_month;

SELECT '=== 费用 ===' AS info;
SELECT year_month, COUNT(*) AS cnt, ROUND(SUM(actual_amount), 0) AS total FROM contract_monthly_fee WHERE deleted = 0 GROUP BY year_month ORDER BY year_month;

SELECT '=== 收付计划 ===' AS info;
SELECT status, COUNT(*) AS cnt, ROUND(SUM(plan_amount), 0) AS total FROM contract_payment_plan WHERE deleted = 0 GROUP BY status;

SELECT '=== 工单 ===' AS info;
SELECT status, COUNT(*) AS cnt FROM wo_work_order WHERE deleted = 0 GROUP BY status;
