-- ============================================================
-- 报表中心菜单配置
-- 将原 "报表查询"(id=60) 改为 "报表中心"，新增子菜单
-- ============================================================

-- 1. 更新父菜单名称和图标
UPDATE sys_menu SET menu_name = '报表中心', icon = 'DataAnalysis' WHERE id = 60;

-- 2. 新增二级目录：资产报表
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6010, '资产报表', 60, 1, 'asset', NULL, 'M', NULL, 'Box', 1, 1);

-- 3. 资产报表 - 子页面
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6011, '铺位台账', 6010, 1, 'shop-ledger', 'report/asset/ShopLedger', 'C', 'report:asset:ledger', 'List', 1, 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6012, '出租率分析', 6010, 2, 'lease-rate', 'report/asset/LeaseRateAnalysis', 'C', 'report:asset:leaseRate', 'TrendCharts', 1, 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6013, '到期预警', 6010, 3, 'contract-expiry', 'report/asset/ContractExpiry', 'C', 'report:asset:expiry', 'Bell', 1, 1);

-- 4. 新增二级目录：招商报表
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6020, '招商报表', 60, 2, 'leasing', NULL, 'M', NULL, 'TrendCharts', 1, 1);

-- 5. 招商报表 - 子页面
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6021, '招商进度', 6020, 1, 'progress', 'report/leasing/ProgressOverview', 'C', 'report:leasing:progress', 'DataBoard', 1, 1);

-- 6. 新增二级目录：财务报表
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6030, '财务报表', 60, 3, 'finance', NULL, 'M', NULL, 'money', 1, 1);

-- 7. 财务报表 - 子页面
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6031, '收入月报', 6030, 1, 'revenue', 'report/finance/RevenueMonthly', 'C', 'report:finance:revenue', 'Histogram', 1, 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (6032, '收缴预警', 6030, 2, 'collection', 'report/finance/CollectionAlert', 'C', 'report:finance:collection', 'Bell', 1, 1);

-- 8. 将原有子菜单(61,62,63)排序调后
UPDATE sys_menu SET order_num = 10 WHERE id = 61;
UPDATE sys_menu SET order_num = 11 WHERE id = 62;
UPDATE sys_menu SET order_num = 12 WHERE id = 63;

-- 9. 给超级管理员角色分配报表权限（如有角色权限表）
-- 如果使用 sys_role_menu 关联表，为管理员角色(id=1)添加权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id IN (6010, 6011, 6012, 6013, 6020, 6021, 6030, 6031, 6032);
