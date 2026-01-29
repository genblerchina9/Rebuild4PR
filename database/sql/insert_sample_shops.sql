-- 插入示例铺位数据
-- 为万达广场A座的一层（F1）创建示例铺位

-- 清空可能存在的测试数据（可选）
-- DELETE FROM asset_shop WHERE building_id = 1 AND floor_id = 1;

-- 插入铺位数据（一层 - 零售区域）
INSERT INTO asset_shop (
    shop_code, shop_name, building_id, floor_id, shop_type,
    area, rentable_area, position, planned_business,
    min_rent, standard_rent, management_fee, status,
    sort_order, deleted, create_by, create_time, update_by, update_time
) VALUES
-- 1. 奢侈品店铺
('A-F1-001', 'LV旗舰店', 1, 1, 'RETAIL',
 200.00, 180.00, '{"x":50,"y":50,"width":180,"height":150}', '奢侈品零售',
 50000, 60000, 5000, 'RENTED',
 1, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-002', 'GUCCI专柜', 1, 1, 'RETAIL',
 180.00, 160.00, '{"x":250,"y":50,"width":160,"height":150}', '奢侈品零售',
 45000, 55000, 4500, 'RENTED',
 2, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-003', 'CHANEL专卖店', 1, 1, 'RETAIL',
 150.00, 130.00, '{"x":430,"y":50,"width":130,"height":150}', '奢侈品零售',
 40000, 48000, 4000, 'RENTED',
 3, 0, 'admin', NOW(), 'admin', NOW()),

-- 2. 服装零售
('A-F1-004', 'ZARA旗舰店', 1, 1, 'RETAIL',
 300.00, 280.00, '{"x":50,"y":220,"width":280,"height":180}', '快时尚服饰',
 30000, 35000, 3000, 'RENTED',
 4, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-005', 'H&M', 1, 1, 'RETAIL',
 250.00, 230.00, '{"x":350,"y":220,"width":230,"height":180}', '快时尚服饰',
 25000, 30000, 2500, 'AVAILABLE',
 5, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-006', 'UNIQLO优衣库', 1, 1, 'RETAIL',
 280.00, 260.00, '{"x":600,"y":50,"width":260,"height":350}', '休闲服饰',
 28000, 33000, 2800, 'RENTED',
 6, 0, 'admin', NOW(), 'admin', NOW()),

-- 3. 鞋类零售
('A-F1-007', 'Nike旗舰店', 1, 1, 'RETAIL',
 200.00, 180.00, '{"x":50,"y":420,"width":180,"height":150}', '运动鞋服',
 22000, 26000, 2200, 'RENTED',
 7, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-008', 'Adidas专卖店', 1, 1, 'RETAIL',
 180.00, 160.00, '{"x":250,"y":420,"width":160,"height":150}', '运动鞋服',
 20000, 24000, 2000, 'AVAILABLE',
 8, 0, 'admin', NOW(), 'admin', NOW()),

-- 4. 美妆零售
('A-F1-009', '雅诗兰黛专柜', 1, 1, 'RETAIL',
 80.00, 70.00, '{"x":430,"y":420,"width":70,"height":80}', '化妆品',
 15000, 18000, 1500, 'RENTED',
 9, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-010', '兰蔻专柜', 1, 1, 'RETAIL',
 80.00, 70.00, '{"x":520,"y":420,"width":70,"height":80}', '化妆品',
 14000, 17000, 1400, 'RENTED',
 10, 0, 'admin', NOW(), 'admin', NOW()),

-- 5. 珠宝饰品
('A-F1-011', '周大福珠宝', 1, 1, 'RETAIL',
 100.00, 90.00, '{"x":50,"y":590,"width":90,"height":100}', '珠宝首饰',
 25000, 30000, 2500, 'RENTED',
 11, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-012', '潘多拉', 1, 1, 'RETAIL',
 60.00, 50.00, '{"x":160,"y":590,"width":50,"height":100}', '时尚饰品',
 12000, 15000, 1200, 'AVAILABLE',
 12, 0, 'admin', NOW(), 'admin', NOW()),

-- 6. 数码电子（维护中）
('A-F1-013', 'Apple Store', 1, 1, 'RETAIL',
 250.00, 230.00, '{"x":230,"y":590,"width":230,"height":100}', '数码电子',
 35000, 40000, 3500, 'MAINTENANCE',
 13, 0, 'admin', NOW(), 'admin', NOW()),

-- 7. 餐饮（预留位置）
('A-F1-014', '星巴克', 1, 1, 'FOOD',
 120.00, 100.00, '{"x":480,"y":520,"width":100,"height":120}', '咖啡饮品',
 18000, 22000, 1800, 'RESERVED',
 14, 0, 'admin', NOW(), 'admin', NOW()),

('A-F1-015', '喜茶', 1, 1, 'FOOD',
 80.00, 70.00, '{"x":600,"y":520,"width":70,"height":80}', '茶饮',
 15000, 18000, 1500, 'AVAILABLE',
 15, 0, 'admin', NOW(), 'admin', NOW());

-- 验证插入结果
SELECT
    shop_code,
    shop_name,
    shop_type,
    CONCAT(area, '㎡') AS area_display,
    status,
    CASE status
        WHEN 'AVAILABLE' THEN '可租'
        WHEN 'RENTED' THEN '已租'
        WHEN 'MAINTENANCE' THEN '维护中'
        WHEN 'RESERVED' THEN '预留'
    END AS status_name
FROM asset_shop
WHERE building_id = 1 AND floor_id = 1
ORDER BY sort_order;
