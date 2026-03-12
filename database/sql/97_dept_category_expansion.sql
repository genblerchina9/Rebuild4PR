-- ============================================================
-- 部门类型扩展迁移脚本（最终修正版）
-- 版本: 1.2.0
-- 日期: 2026-03-12
-- 前置条件：sys_dict id=7 (dept_category) 已插入，从步骤2开始执行
-- ============================================================

-- 2. 插入字典项：9种部门类型
-- sys_dict_item 无自增，id 手动指定（表为空，从1开始）
INSERT INTO sys_dict_item (id, dict_id, dict_sort, dict_label, dict_value, status, remark, create_by, create_time, update_by, update_time) VALUES
(1, 7, 1, '总部',     'HEADQUARTERS', 1, '集团/公司总部管理部门', 'admin', NOW(), 'admin', NOW()),
(2, 7, 2, '项目',     'PROJECT',      1, '项目/商场级管理部门',   'admin', NOW(), 'admin', NOW()),
(3, 7, 3, '门店',     'STORE',        1, '门店级管理部门',        'admin', NOW(), 'admin', NOW()),
(4, 7, 4, '普通部门', 'NORMAL',       1, '通用职能部门',          'admin', NOW(), 'admin', NOW()),
(5, 7, 5, '销售部门', 'SALES',        1, '负责销售业务的部门',    'admin', NOW(), 'admin', NOW()),
(6, 7, 6, '采购部门', 'PURCHASE',     1, '负责采购业务的部门',    'admin', NOW(), 'admin', NOW()),
(7, 7, 7, '仓储部门', 'WAREHOUSE',    1, '负责仓储管理的部门',    'admin', NOW(), 'admin', NOW()),
(8, 7, 8, '财务部门', 'FINANCE',      1, '负责财务管理的部门',    'admin', NOW(), 'admin', NOW()),
(9, 7, 9, '运营部门', 'OPERATION',    1, '负责运营管理的部门',    'admin', NOW(), 'admin', NOW());

-- 3. 更新现有部门的 dept_category（按实际业务含义修正，当前全为 NORMAL）
UPDATE sys_dept SET dept_category = 'SALES'     WHERE id = 2;
UPDATE sys_dept SET dept_category = 'OPERATION' WHERE id = 3;
UPDATE sys_dept SET dept_category = 'FINANCE'   WHERE id = 4;

-- 4. 插入进销存示例部门（使用雪花 ID，parent_id=1 挂在根部门下）
INSERT INTO sys_dept (id, dept_name, dept_code, parent_id, org_id, sort_order, dept_category, status, deleted, create_by, create_time, update_by, update_time)
SELECT 2028800000000000001, '销售部', 'DEPT_SALES',    1, org_id, 10, 'SALES',    1, 0, 'admin', NOW(), 'admin', NOW() FROM sys_dept WHERE id = 1;

INSERT INTO sys_dept (id, dept_name, dept_code, parent_id, org_id, sort_order, dept_category, status, deleted, create_by, create_time, update_by, update_time)
SELECT 2028800000000000002, '采购部', 'DEPT_PURCHASE', 1, org_id, 11, 'PURCHASE', 1, 0, 'admin', NOW(), 'admin', NOW() FROM sys_dept WHERE id = 1;

INSERT INTO sys_dept (id, dept_name, dept_code, parent_id, org_id, sort_order, dept_category, status, deleted, create_by, create_time, update_by, update_time)
SELECT 2028800000000000003, '仓储部', 'DEPT_WAREHOUSE',1, org_id, 12, 'WAREHOUSE',1, 0, 'admin', NOW(), 'admin', NOW() FROM sys_dept WHERE id = 1;

-- 5. 插入进销存相关角色（id 使用小整数，与现有 1-6 不冲突）
INSERT INTO sys_role (id, role_name, role_key, role_sort, status, deleted, remark, create_by, create_time, update_by, update_time) VALUES
(10, '仓库管理员', 'warehouse_manager', 10, 1, 0, '负责仓库入库、出库、盘点等操作', 'admin', NOW(), 'admin', NOW()),
(11, '采购专员',   'purchase_staff',    11, 1, 0, '负责采购申请、订单管理等操作',   'admin', NOW(), 'admin', NOW()),
(12, '销售专员',   'sales_staff',       12, 1, 0, '负责销售订单、客户管理等操作',   'admin', NOW(), 'admin', NOW());
