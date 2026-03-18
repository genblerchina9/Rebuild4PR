-- ============================================================
-- 部门类型扩展完整迁移脚本
-- 版本: 1.0.0
-- 日期: 2026-03-12
-- 说明: 完整的部门类型扩展，包含所有必要的数据库更改
-- ============================================================

-- 1. 添加 dept_category 列到 sys_dept 表
-- 注意：如果列已存在会报错，可以忽略或先手动执行: ALTER TABLE sys_dept ADD COLUMN dept_category ...
ALTER TABLE sys_dept
ADD COLUMN dept_category VARCHAR(20) DEFAULT 'NORMAL' COMMENT '部门类型' AFTER status;

-- 2. 插入部门类型字典
INSERT INTO sys_dict (id, dict_name, dict_type, status, remark, create_by, create_time, update_by, update_time)
VALUES (7, '部门类型', 'dept_category', 1, '部门类型分类', 'admin', NOW(), 'admin', NOW())
ON DUPLICATE KEY UPDATE dict_name = '部门类型';

-- 3. 插入字典项：9种部门类型
INSERT IGNORE INTO sys_dict_item (id, dict_id, dict_sort, dict_label, dict_value, status, remark, create_by, create_time, update_by, update_time) VALUES
(1, 7, 1, '总部',     'HEADQUARTERS', 1, '集团/公司总部管理部门', 'admin', NOW(), 'admin', NOW()),
(2, 7, 2, '项目',     'PROJECT',      1, '项目/商场级管理部门',   'admin', NOW(), 'admin', NOW()),
(3, 7, 3, '门店',     'STORE',        1, '门店级管理部门',        'admin', NOW(), 'admin', NOW()),
(4, 7, 4, '普通部门', 'NORMAL',       1, '通用职能部门',          'admin', NOW(), 'admin', NOW()),
(5, 7, 5, '销售部门', 'SALES',        1, '负责销售业务的部门',    'admin', NOW(), 'admin', NOW()),
(6, 7, 6, '采购部门', 'PURCHASE',     1, '负责采购业务的部门',    'admin', NOW(), 'admin', NOW()),
(7, 7, 7, '仓储部门', 'WAREHOUSE',    1, '负责仓储管理的部门',    'admin', NOW(), 'admin', NOW()),
(8, 7, 8, '财务部门', 'FINANCE',      1, '负责财务管理的部门',    'admin', NOW(), 'admin', NOW()),
(9, 7, 9, '运营部门', 'OPERATION',    1, '负责运营管理的部门',    'admin', NOW(), 'admin', NOW());

-- 4. 更新现有部门的 dept_category（设置为默认值）
UPDATE sys_dept SET dept_category = 'NORMAL' WHERE dept_category IS NULL OR dept_category = '';

-- 5. 插入进销存示例部门（使用雪花 ID，parent_id=1 挂在根部门下）
INSERT IGNORE INTO sys_dept (id, dept_name, dept_code, parent_id, org_id, sort_order, dept_category, status, deleted, create_by, create_time, update_by, update_time)
SELECT 2028800000000000001, '销售部', 'DEPT_SALES',    1, org_id, 10, 'SALES',    1, 0, 'admin', NOW(), 'admin', NOW() FROM sys_dept WHERE id = 1;

INSERT IGNORE INTO sys_dept (id, dept_name, dept_code, parent_id, org_id, sort_order, dept_category, status, deleted, create_by, create_time, update_by, update_time)
SELECT 2028800000000000002, '采购部', 'DEPT_PURCHASE', 1, org_id, 11, 'PURCHASE', 1, 0, 'admin', NOW(), 'admin', NOW() FROM sys_dept WHERE id = 1;

INSERT IGNORE INTO sys_dept (id, dept_name, dept_code, parent_id, org_id, sort_order, dept_category, status, deleted, create_by, create_time, update_by, update_time)
SELECT 2028800000000000003, '仓储部', 'DEPT_WAREHOUSE',1, org_id, 12, 'WAREHOUSE',1, 0, 'admin', NOW(), 'admin', NOW() FROM sys_dept WHERE id = 1;

-- 6. 插入进销存相关角色（id 使用小整数，与现有 1-6 不冲突）
INSERT IGNORE INTO sys_role (id, role_name, role_key, role_sort, status, deleted, remark, create_by, create_time, update_by, update_time) VALUES
(10, '仓库管理员', 'warehouse_manager', 10, 1, 0, '负责仓库入库、出库、盘点等操作', 'admin', NOW(), 'admin', NOW()),
(11, '采购专员',   'purchase_staff',    11, 1, 0, '负责采购申请、订单管理等操作',   'admin', NOW(), 'admin', NOW()),
(12, '销售专员',   'sales_staff',       12, 1, 0, '负责销售订单、客户管理等操作',   'admin', NOW(), 'admin', NOW());

-- 7. 验证脚本执行结果
SELECT '部门类型扩展完成' AS status;
SELECT COUNT(*) AS dict_count FROM sys_dict WHERE dict_type = 'dept_category';
SELECT COUNT(*) AS item_count FROM sys_dict_item WHERE dict_id = 7;
SELECT COUNT(*) AS dept_count FROM sys_dept WHERE dept_category IS NOT NULL;
SELECT dept_name, dept_category FROM sys_dept LIMIT 10;
