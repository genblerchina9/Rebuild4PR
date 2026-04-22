-- ========================================
-- 快速导入演示数据脚本
-- 执行此SQL即可在资产管理页面看到效果
-- ========================================

USE mall_manage_system;

-- 第一步：物理删除所有A-F1开头的测试数据（包括逻辑删除的）
DELETE FROM asset_shop WHERE shop_code LIKE 'A-F1-%';

-- 第二步：插入15个示例铺位
INSERT INTO asset_shop (
    shop_code, shop_name, building_id, floor_id, shop_type,
    area, rentable_area, position, planned_business,
    min_rent, standard_rent, management_fee, status,
    sort_order, deleted, create_by, create_time, update_by, update_time
) VALUES
('A-F1-001', 'Shop 001', 1, 1, 'RETAIL', 110.00, 100.00, '{"x":50,"y":50,"width":105,"height":123}', 'Retail', 17000, 22000, 1700, 'RENTED', 1, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-002', 'Shop 002', 1, 1, 'RETAIL', 120.00, 110.00, '{"x":200,"y":50,"width":110,"height":126}', 'Retail', 19000, 24000, 1900, 'RENTED', 2, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-003', 'Shop 003', 1, 1, 'RETAIL', 130.00, 120.00, '{"x":350,"y":50,"width":115,"height":129}', 'Retail', 21000, 26000, 2100, 'RENTED', 3, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-004', 'Shop 004', 1, 1, 'RETAIL', 140.00, 130.00, '{"x":500,"y":50,"width":120,"height":132}', 'Retail', 23000, 28000, 2300, 'AVAILABLE', 4, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-005', 'Shop 005', 1, 1, 'RETAIL', 150.00, 140.00, '{"x":650,"y":50,"width":125,"height":135}', 'Retail', 25000, 30000, 2500, 'RENTED', 5, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-006', 'Shop 006', 1, 1, 'RETAIL', 160.00, 150.00, '{"x":50,"y":250,"width":130,"height":138}', 'Retail', 27000, 32000, 2700, 'RENTED', 6, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-007', 'Shop 007', 1, 1, 'RETAIL', 170.00, 160.00, '{"x":200,"y":250,"width":135,"height":141}', 'Retail', 29000, 34000, 2900, 'RENTED', 7, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-008', 'Shop 008', 1, 1, 'RETAIL', 180.00, 170.00, '{"x":350,"y":250,"width":140,"height":144}', 'Retail', 31000, 36000, 3100, 'AVAILABLE', 8, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-009', 'Shop 009', 1, 1, 'RETAIL', 190.00, 180.00, '{"x":500,"y":250,"width":145,"height":147}', 'Retail', 33000, 38000, 3300, 'RENTED', 9, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-010', 'Shop 010', 1, 1, 'RETAIL', 200.00, 190.00, '{"x":650,"y":250,"width":150,"height":150}', 'Retail', 35000, 40000, 3500, 'RENTED', 10, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-011', 'Shop 011', 1, 1, 'RETAIL', 210.00, 200.00, '{"x":50,"y":450,"width":155,"height":153}', 'Retail', 37000, 42000, 3700, 'RENTED', 11, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-012', 'Shop 012', 1, 1, 'RETAIL', 220.00, 210.00, '{"x":200,"y":450,"width":160,"height":156}', 'Retail', 39000, 44000, 3900, 'AVAILABLE', 12, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-013', 'Shop 013', 1, 1, 'RETAIL', 230.00, 220.00, '{"x":350,"y":450,"width":165,"height":159}', 'Retail', 41000, 46000, 4100, 'MAINTENANCE', 13, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-014', 'Shop 014', 1, 1, 'FOOD', 240.00, 230.00, '{"x":500,"y":450,"width":170,"height":162}', 'Food', 43000, 48000, 4300, 'RESERVED', 14, 0, 'admin', NOW(), 'admin', NOW()),
('A-F1-015', 'Shop 015', 1, 1, 'FOOD', 250.00, 240.00, '{"x":650,"y":450,"width":175,"height":165}', 'Food', 45000, 50000, 4500, 'AVAILABLE', 15, 0, 'admin', NOW(), 'admin', NOW());

-- 第三步：验证导入结果
SELECT
    COUNT(*) AS '总数',
    SUM(CASE WHEN status = 'RENTED' THEN 1 ELSE 0 END) AS '已租',
    SUM(CASE WHEN status = 'AVAILABLE' THEN 1 ELSE 0 END) AS '可租',
    SUM(CASE WHEN status = 'MAINTENANCE' THEN 1 ELSE 0 END) AS '维护中',
    SUM(CASE WHEN status = 'RESERVED' THEN 1 ELSE 0 END) AS '预留'
FROM asset_shop
WHERE building_id = 1 AND floor_id = 1 AND deleted = 0;

-- 第四步：查看详细列表
SELECT
    shop_code AS '编码',
    shop_name AS '名称',
    CONCAT(area, ' ㎡') AS '面积',
    status AS '状态'
FROM asset_shop
WHERE building_id = 1 AND floor_id = 1 AND deleted = 0
ORDER BY sort_order;

-- 完成！现在访问 http://localhost:3002/asset/index 即可查看效果
