-- ============================================================
-- 测试数据脚本：复用现有空置资产创建广告位/共享空间/仓库/车位合同
-- sign_company_name 通过子查询从 sys_sign_company 获取，不硬编码
-- 执行完成后在系统合同页面手动「生成分解表」生成月度费用
-- ============================================================

-- ============================================================
-- 1. 修改资产类型和名称（复用空置资产）
-- ============================================================

-- 1.1 广告位 (4个，选1F不同面积)
UPDATE asset_shop SET shop_type = 'AD', shop_name = '1F外立面广告位A', area = 50.00, rentable_area = 50.00 WHERE id = 2042929981097971714;
UPDATE asset_shop SET shop_type = 'AD', shop_name = '1F外立面广告位B', area = 30.00, rentable_area = 30.00 WHERE id = 2042922918091333633;
UPDATE asset_shop SET shop_type = 'AD', shop_name = '1F中庭灯箱广告位', area = 8.00, rentable_area = 8.00 WHERE id = 2042929981743894530;
UPDATE asset_shop SET shop_type = 'AD', shop_name = '楼顶大型广告牌', area = 100.00, rentable_area = 100.00 WHERE id = 2042843740117626881;

-- 1.2 共享空间 (3个，选SERVICE类型)
UPDATE asset_shop SET shop_name = '1F共享办公区', status = 'RENTED' WHERE id = 2042523380785377281;   -- SERVICE 90㎡
UPDATE asset_shop SET shop_name = '1F共享会议室', status = 'RENTED' WHERE id = 2042996095949672449;   -- SERVICE 29.11㎡
UPDATE asset_shop SET shop_name = '1F共享活动区', status = 'RENTED' WHERE id = 2042996096528486402;   -- SERVICE 60.89㎡

-- 1.3 仓库 (3个，选B1F RETAIL 80㎡)
UPDATE asset_shop SET shop_type = 'WH', shop_name = 'B1层仓库A01', status = 'RENTED' WHERE id = 2043681297051041794;
UPDATE asset_shop SET shop_type = 'WH', shop_name = 'B1层仓库A02', status = 'RENTED' WHERE id = 2043681298397413377;
UPDATE asset_shop SET shop_type = 'WH', shop_name = 'B1层仓库B01' WHERE id = 2043681299114639362;  -- 保持空置

-- 1.4 车位 (4个，选1F小面积RETAIL)
UPDATE asset_shop SET shop_type = 'SP', shop_name = 'B1层车位A001', area = 12.00, rentable_area = 12.00, status = 'RENTED', floor_id = 2042237423061487617 WHERE id = 2042843740637720577;
UPDATE asset_shop SET shop_type = 'SP', shop_name = 'B1层车位A002', area = 12.00, rentable_area = 12.00, status = 'RENTED', floor_id = 2042237423061487617 WHERE id = 2042936452980346882;
UPDATE asset_shop SET shop_type = 'SP', shop_name = 'B1层车位A003', area = 12.00, rentable_area = 12.00, status = 'RENTED', floor_id = 2042237423061487617 WHERE id = 2042936453433331713;
UPDATE asset_shop SET shop_type = 'SP', shop_name = 'B1层车位B001', area = 12.00, rentable_area = 12.00, status = 'RENTED', floor_id = 2042237423061487617 WHERE id = 2042922917575434242;

-- ============================================================
-- 2. 创建合同 (sign_company 通过子查询获取)
-- ============================================================

-- 2.1 广告位合同
INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000001, 'HT-AD-20260428001', 'NEW', 'ADVERTISING', 1895100001000000003,
    2042929981097971714, 50.00, '2026-03-01', '2027-02-28', 'NATURAL_YEAR',
    'MONTHLY', '1', c.company_name, '2026-02-15', '张志明',
    20000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 1 AND c.deleted = 0 LIMIT 1;

INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000002, 'HT-AD-20260428002', 'NEW', 'ADVERTISING', 1895100001000000013,
    2042922918091333633, 30.00, '2026-01-01', '2026-12-31', 'NATURAL_YEAR',
    'QUARTERLY', '2', c.company_name, '2025-12-20', '李志鹏',
    15000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 2 AND c.deleted = 0 LIMIT 1;

INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000003, 'HT-AD-20260428003', 'NEW', 'ADVERTISING', 1895100001000000017,
    2042929981743894530, 8.00, '2026-04-01', '2027-03-31', 'NATURAL_YEAR',
    'MONTHLY', '1', c.company_name, '2026-03-10', '张悦',
    5000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 1 AND c.deleted = 0 LIMIT 1;

-- 2.2 共享空间合同
INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000004, 'HT-CS-20260428001', 'NEW', 'SHARED_SPACE', 1895100001000000011,
    2042523380785377281, 90.00, '2026-02-01', '2027-01-31', 'NATURAL_YEAR',
    'MONTHLY', '1', c.company_name, '2026-01-15', '王强',
    30000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 1 AND c.deleted = 0 LIMIT 1;

INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000005, 'HT-CS-20260428002', 'NEW', 'SHARED_SPACE', 1895100001000000002,
    2042996095949672449, 29.11, '2026-03-01', '2027-02-28', 'NATURAL_YEAR',
    'QUARTERLY', '2', c.company_name, '2026-02-20', '刘洋',
    10000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 2 AND c.deleted = 0 LIMIT 1;

-- 2.3 仓库合同
INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000006, 'HT-WH-20260428001', 'NEW', 'WAREHOUSE', 1895100001000000001,
    2043681297051041794, 80.00, '2025-06-01', '2027-05-31', 'NATURAL_YEAR',
    'MONTHLY', '1', c.company_name, '2025-05-15', '张伟',
    15000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 1 AND c.deleted = 0 LIMIT 1;

INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000007, 'HT-WH-20260428002', 'NEW', 'WAREHOUSE', 1895100001000000009,
    2043681298397413377, 80.00, '2026-01-01', '2027-12-31', 'NATURAL_YEAR',
    'QUARTERLY', '2', c.company_name, '2025-12-10', '赵明',
    12000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 2 AND c.deleted = 0 LIMIT 1;

-- 2.4 车位合同
INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000008, 'HT-SP-20260428001', 'NEW', 'PARKING', 1895100001000000015,
    2042843740637720577, 12.00, '2025-07-01', '2027-06-30', 'NATURAL_YEAR',
    'MONTHLY', '1', c.company_name, '2025-06-20', '李明',
    3000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 1 AND c.deleted = 0 LIMIT 1;

INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, asset_ids, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000009, 'HT-SP-20260428002', 'NEW', 'PARKING', 1895100001000000016,
    2042936452980346882, '2042936452980346882,2042936453433331713', 24.00, '2026-01-01', '2027-12-31', 'NATURAL_YEAR',
    'QUARTERLY', '2', c.company_name, '2025-12-15', '陈磊',
    6000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 2 AND c.deleted = 0 LIMIT 1;

INSERT INTO merchant_contract (id, contract_no, contract_type, asset_type, merchant_id,
    asset_id, lease_area, contract_start, contract_end, split_type,
    payment_collection_type, sign_company_ids, sign_company, sign_date, sign_person,
    deposit_amount, status, approval_status, contract_status, org_id,
    create_by, create_time, deleted)
SELECT 9001000000000000010, 'HT-SP-20260428003', 'NEW', 'PARKING', 1895100001000000017,
    2042922917575434242, 12.00, '2026-03-01', '2027-02-28', 'NATURAL_YEAR',
    'MONTHLY', '1', c.company_name, '2026-02-25', '张悦',
    3000.00, 1, 'APPROVED', 'ACTIVE', 1001,
    'admin', NOW(), 0
FROM sys_sign_company c WHERE c.id = 1 AND c.deleted = 0 LIMIT 1;

-- ============================================================
-- 3. 创建合同分段配置 (contract_period)
-- ============================================================

INSERT INTO contract_period (id, contract_id, period_index, start_date, end_date, rent_standard, rent_unit, payment_cycle, deleted, create_by, create_time)
VALUES
(9002000000000000001, 9001000000000000001, 1, '2026-03-01', '2027-02-28', 8000.00, 'FIXED_MONTHLY', 'MONTHLY', 0, 'admin', NOW()),
(9002000000000000002, 9001000000000000002, 1, '2026-01-01', '2026-12-31', 6000.00, 'FIXED_MONTHLY', 'QUARTERLY', 0, 'admin', NOW()),
(9002000000000000003, 9001000000000000003, 1, '2026-04-01', '2027-03-31', 3000.00, 'FIXED_MONTHLY', 'MONTHLY', 0, 'admin', NOW()),
(9002000000000000004, 9001000000000000004, 1, '2026-02-01', '2027-01-31', 15000.00, 'FIXED_MONTHLY', 'MONTHLY', 0, 'admin', NOW()),
(9002000000000000005, 9001000000000000005, 1, '2026-03-01', '2027-02-28', 5000.00, 'FIXED_MONTHLY', 'QUARTERLY', 0, 'admin', NOW());

-- 仓库分段（含递增）
INSERT INTO contract_period (id, contract_id, period_index, start_date, end_date, rent_standard, rent_unit, payment_cycle, increase_type, increase_value, deleted, create_by, create_time)
VALUES
(9002000000000000006, 9001000000000000006, 1, '2025-06-01', '2026-05-31', 4000.00, 'SQM_MONTHLY', 'MONTHLY', NULL, NULL, 0, 'admin', NOW()),
(9002000000000000007, 9001000000000000006, 2, '2026-06-01', '2027-05-31', 4000.00, 'SQM_MONTHLY', 'MONTHLY', 'PERCENT', 5.00, 0, 'admin', NOW()),
(9002000000000000008, 9001000000000000007, 1, '2026-01-01', '2026-12-31', 4500.00, 'SQM_MONTHLY', 'QUARTERLY', NULL, NULL, 0, 'admin', NOW()),
(9002000000000000009, 9001000000000000007, 2, '2027-01-01', '2027-12-31', 4500.00, 'SQM_MONTHLY', 'QUARTERLY', 'FIXED', 500.00, 0, 'admin', NOW());

-- 车位分段
INSERT INTO contract_period (id, contract_id, period_index, start_date, end_date, rent_standard, rent_unit, payment_cycle, deleted, create_by, create_time)
VALUES
(9002000000000000012, 9001000000000000008, 1, '2025-07-01', '2027-06-30', 1500.00, 'FIXED_MONTHLY', 'MONTHLY', 0, 'admin', NOW()),
(9002000000000000013, 9001000000000000009, 1, '2026-01-01', '2027-12-31', 1200.00, 'FIXED_MONTHLY', 'QUARTERLY', 0, 'admin', NOW()),
(9002000000000000014, 9001000000000000010, 1, '2026-03-01', '2027-02-28', 1500.00, 'FIXED_MONTHLY', 'MONTHLY', 0, 'admin', NOW());

-- ============================================================
-- 4. 创建分段费用项 (contract_fee_item)
-- sign_company_name 通过子查询获取
-- ============================================================

-- 广告位 → 广告位费(23011)
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000001, 9001000000000000001, 9002000000000000001, 23011, '广告位费', 'FIXED_MONTHLY', 8000.00, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000002, 9001000000000000002, 9002000000000000002, 23011, '广告位费', 'FIXED_MONTHLY', 6000.00, 2, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 2 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000003, 9001000000000000003, 9002000000000000003, 23011, '广告位费', 'FIXED_MONTHLY', 3000.00, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;

-- 共享空间 → 物业管理费(23002)
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000004, 9001000000000000004, 9002000000000000004, 23002, '物业管理费', 'SQM_MONTHLY', 166.67, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000005, 9001000000000000005, 9002000000000000005, 23002, '物业管理费', 'SQM_MONTHLY', 171.77, 2, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 2 LIMIT 1;

-- 仓库 → 临时仓库费(23012)
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000006, 9001000000000000006, 9002000000000000006, 23012, '临时仓库费', 'SQM_MONTHLY', 50.00, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000007, 9001000000000000006, 9002000000000000007, 23012, '临时仓库费', 'SQM_MONTHLY', 50.00, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000008, 9001000000000000007, 9002000000000000008, 23012, '临时仓库费', 'SQM_MONTHLY', 56.25, 2, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 2 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000009, 9001000000000000007, 9002000000000000009, 23012, '临时仓库费', 'SQM_MONTHLY', 56.25, 2, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 2 LIMIT 1;

-- 车位 → 停车位费(23010)
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000013, 9001000000000000008, 9002000000000000012, 23010, '停车位费', 'FIXED_MONTHLY', 1500.00, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000014, 9001000000000000009, 9002000000000000013, 23010, '停车位费', 'FIXED_MONTHLY', 1200.00, 2, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 2 LIMIT 1;
INSERT INTO contract_fee_item (id, contract_id, period_id, fee_item_id, fee_item_name, calc_type, calc_value, sign_company_id, sign_company_name, deleted, create_by, create_time)
SELECT 9003000000000000015, 9001000000000000010, 9002000000000000014, 23010, '停车位费', 'FIXED_MONTHLY', 1500.00, 1, c.company_name, 0, 'admin', NOW() FROM sys_sign_company c WHERE c.id = 1 LIMIT 1;

-- ============================================================
-- 5. 费用项-签约公司关联 (base_fee_item_company)
-- 字段: fee_item_id, org_id, sign_company_id
-- org_id = 1001
-- ============================================================
INSERT INTO base_fee_item_company (fee_item_id, org_id, sign_company_id) VALUES
(23010, 1001, 1), (23010, 1001, 2),
(23011, 1001, 1), (23011, 1001, 2),
(23012, 1001, 1), (23012, 1001, 2)
ON DUPLICATE KEY UPDATE sign_company_id = VALUES(sign_company_id);

-- ============================================================
-- 执行后需在系统里对每份合同「生成分解表」生成月度费用
-- 合同列表: http://localhost:5001/merchant/contract
-- ============================================================
