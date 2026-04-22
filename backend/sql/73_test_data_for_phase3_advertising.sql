-- ============================================================
-- 第三阶段报表测试数据：广告位
-- ============================================================

SET NAMES utf8mb4;

-- 清理旧测试数据
DELETE FROM asset_advertising WHERE id >= 9100000000000000001 AND id <= 9100000000000000030;

-- 楼栋ID
SET @BUILDING_ID = 2042223609020600321;
-- 楼层ID
SET @B1F_ID = 2042237423061487617;
SET @F1_ID = 2042237425934585858;
SET @F2_ID = 2042237428853821441;
SET @F3_ID = 2042237431714336770;
SET @F4_ID = 2042237434620989442;

-- B1F 广告位 (5个)
INSERT INTO asset_advertising (id, advertising_code, advertising_name, building_id, floor_id, advertising_type, display_type, width, height, area, rentable_area, monthly_fee, status, sort_order, deleted, create_by, create_time)
VALUES
(9100000000000000001, 'AD-B1F-001', 'B1F大型超市入口灯箱', @BUILDING_ID, @B1F_ID, 'INDOOR', 'DIGITAL', 3.00, 2.00, 6.00, 6.00, 3000.00, 'RENTED', 1, 0, 'admin', NOW()),
(9100000000000000002, 'AD-B1F-002', 'B1F扶梯上方看板', @BUILDING_ID, @B1F_ID, 'INDOOR', 'STATIC', 4.00, 3.00, 12.00, 12.00, 4500.00, 'RENTED', 2, 0, 'admin', NOW()),
(9100000000000000003, 'AD-B1F-003', 'B1F停车场入口LED', @BUILDING_ID, @B1F_ID, 'OUTDOOR', 'LED', 6.00, 4.00, 24.00, 24.00, 8000.00, 'RENTED', 3, 0, 'admin', NOW()),
(9100000000000000004, 'AD-B1F-004', 'B1F电梯等候区屏幕', @BUILDING_ID, @B1F_ID, 'ELEVATOR', 'DIGITAL', 2.00, 2.50, 5.00, 5.00, 2500.00, 'AVAILABLE', 4, 0, 'admin', NOW()),
(9100000000000000005, 'AD-B1F-005', 'B1F走廊看板', @BUILDING_ID, @B1F_ID, 'COMMON_AREA', 'STATIC', 3.00, 2.00, 6.00, 6.00, 1800.00, 'MAINTENANCE', 5, 0, 'admin', NOW());

-- 1F 广告位 (6个)
INSERT INTO asset_advertising (id, advertising_code, advertising_name, building_id, floor_id, advertising_type, display_type, width, height, area, rentable_area, monthly_fee, status, sort_order, deleted, create_by, create_time)
VALUES
(9100000000000000006, 'AD-1F-001', '1F主入口门头灯箱', @BUILDING_ID, @F1_ID, 'OUTDOOR', 'LED', 8.00, 5.00, 40.00, 40.00, 15000.00, 'RENTED', 1, 0, 'admin', NOW()),
(9100000000000000007, 'AD-1F-002', '1F中庭吊幔广告位', @BUILDING_ID, @F1_ID, 'INDOOR', 'STATIC', 5.00, 3.00, 15.00, 15.00, 6000.00, 'RENTED', 2, 0, 'admin', NOW()),
(9100000000000000008, 'AD-1F-003', '1F扶梯侧立柱灯箱', @BUILDING_ID, @F1_ID, 'INDOOR', 'STATIC', 1.50, 2.40, 3.60, 3.60, 2000.00, 'RENTED', 3, 0, 'admin', NOW()),
(9100000000000000009, 'AD-1F-004', '1F电梯等候区屏幕', @BUILDING_ID, @F1_ID, 'ELEVATOR', 'DIGITAL', 2.20, 2.20, 4.84, 4.84, 2800.00, 'AVAILABLE', 4, 0, 'admin', NOW()),
(9100000000000000010, 'AD-1F-005', '1F公共走廊看板A', @BUILDING_ID, @F1_ID, 'COMMON_AREA', 'STATIC', 3.00, 2.00, 6.00, 6.00, 2200.00, 'RESERVED', 5, 0, 'admin', NOW()),
(9100000000000000011, 'AD-1F-006', '1F服务台旁广告位', @BUILDING_ID, @F1_ID, 'INDOOR', 'DIGITAL', 2.00, 3.00, 6.00, 6.00, 3500.00, 'AVAILABLE', 6, 0, 'admin', NOW());

-- 2F 广告位 (5个)
INSERT INTO asset_advertising (id, advertising_code, advertising_name, building_id, floor_id, advertising_type, display_type, width, height, area, rentable_area, monthly_fee, status, sort_order, deleted, create_by, create_time)
VALUES
(9100000000000000012, 'AD-2F-001', '2F女装区入口灯箱', @BUILDING_ID, @F2_ID, 'INDOOR', 'STATIC', 3.00, 2.50, 7.50, 7.50, 3200.00, 'RENTED', 1, 0, 'admin', NOW()),
(9100000000000000013, 'AD-2F-002', '2F数码体验区广告屏', @BUILDING_ID, @F2_ID, 'INDOOR', 'DIGITAL', 4.00, 3.00, 12.00, 12.00, 5500.00, 'RENTED', 2, 0, 'admin', NOW()),
(9100000000000000014, 'AD-2F-003', '2F电梯等候区屏幕', @BUILDING_ID, @F2_ID, 'ELEVATOR', 'DIGITAL', 2.20, 2.20, 4.84, 4.84, 2600.00, 'AVAILABLE', 3, 0, 'admin', NOW()),
(9100000000000000015, 'AD-2F-004', '2F公共走廊看板B', @BUILDING_ID, @F2_ID, 'COMMON_AREA', 'STATIC', 3.00, 2.00, 6.00, 6.00, 2000.00, 'MAINTENANCE', 4, 0, 'admin', NOW()),
(9100000000000000016, 'AD-2F-005', '2F扶梯上方看板', @BUILDING_ID, @F2_ID, 'INDOOR', 'STATIC', 4.00, 2.50, 10.00, 10.00, 4000.00, 'AVAILABLE', 5, 0, 'admin', NOW());

-- 3F 广告位 (5个)
INSERT INTO asset_advertising (id, advertising_code, advertising_name, building_id, floor_id, advertising_type, display_type, width, height, area, rentable_area, monthly_fee, status, sort_order, deleted, create_by, create_time)
VALUES
(9100000000000000017, 'AD-3F-001', '3F影院入口LED大屏', @BUILDING_ID, @F3_ID, 'OUTDOOR', 'LED', 10.00, 6.00, 60.00, 60.00, 20000.00, 'RENTED', 1, 0, 'admin', NOW()),
(9100000000000000018, 'AD-3F-002', '3F餐饮区入口灯箱', @BUILDING_ID, @F3_ID, 'INDOOR', 'STATIC', 3.00, 2.00, 6.00, 6.00, 2800.00, 'RENTED', 2, 0, 'admin', NOW()),
(9100000000000000019, 'AD-3F-003', '3F儿童乐园旁看板', @BUILDING_ID, @F3_ID, 'INDOOR', 'STATIC', 3.50, 2.50, 8.75, 8.75, 3500.00, 'AVAILABLE', 3, 0, 'admin', NOW()),
(9100000000000000020, 'AD-3F-004', '3F电梯等候区屏幕', @BUILDING_ID, @F3_ID, 'ELEVATOR', 'DIGITAL', 2.20, 2.20, 4.84, 4.84, 2500.00, 'RESERVED', 4, 0, 'admin', NOW()),
(9100000000000000021, 'AD-3F-005', '3F公共走廊看板C', @BUILDING_ID, @F3_ID, 'COMMON_AREA', 'STATIC', 3.00, 2.00, 6.00, 6.00, 2100.00, 'MAINTENANCE', 5, 0, 'admin', NOW());

-- 4F 广告位 (4个)
INSERT INTO asset_advertising (id, advertising_code, advertising_name, building_id, floor_id, advertising_type, display_type, width, height, area, rentable_area, monthly_fee, status, sort_order, deleted, create_by, create_time)
VALUES
(9100000000000000022, 'AD-4F-001', '4F运动品牌区入口灯箱', @BUILDING_ID, @F4_ID, 'INDOOR', 'STATIC', 4.00, 3.00, 12.00, 12.00, 4800.00, 'RENTED', 1, 0, 'admin', NOW()),
(9100000000000000023, 'AD-4F-002', '4F电梯等候区屏幕', @BUILDING_ID, @F4_ID, 'ELEVATOR', 'DIGITAL', 2.20, 2.20, 4.84, 4.84, 2400.00, 'AVAILABLE', 2, 0, 'admin', NOW()),
(9100000000000000024, 'AD-4F-003', '4F公共走廊看板D', @BUILDING_ID, @F4_ID, 'COMMON_AREA', 'STATIC', 3.00, 2.00, 6.00, 6.00, 1900.00, 'AVAILABLE', 3, 0, 'admin', NOW()),
(9100000000000000025, 'AD-4F-004', '4F天台外立面LED', @BUILDING_ID, @F4_ID, 'OUTDOOR', 'LED', 12.00, 8.00, 96.00, 96.00, 30000.00, 'RENTED', 4, 0, 'admin', NOW());

-- 验证
SELECT '=== 广告位统计 ===' AS info;
SELECT status, COUNT(*) AS cnt, SUM(area) AS total_area, SUM(monthly_fee) AS total_rent
FROM asset_advertising WHERE deleted = 0
GROUP BY status;

SELECT '=== 广告位按类型 ===' AS info;
SELECT advertising_type, COUNT(*) AS cnt FROM asset_advertising WHERE deleted = 0 GROUP BY advertising_type;

SELECT '=== 广告位按展示形式 ===' AS info;
SELECT display_type, COUNT(*) AS cnt FROM asset_advertising WHERE deleted = 0 GROUP BY display_type;
