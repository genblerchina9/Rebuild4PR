-- =============================================
-- 01 系统核心数据初始化脚本
-- 目标数据库: mall_manage_system_test
-- 生成时间: 2026-04-07
-- 说明: 所有编码字段遵循 sys_code_rule 中定义的规则
--   - DEPT: HIERARCHICAL(2,2,2,2,2,3) → 01, 0101, 010101
--   - USER: PURE_SEQ(6位) → 000001
-- =============================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- 1. sys_user（系统用户）
-- 密码: 123456 的 BCrypt hash
-- user_code 遵循 USER 规则: PURE_SEQ, 6位
-- ============================================

INSERT INTO sys_user (id, username, user_code, password, realname, email, phone, sex, avatar, dept_id, org_id, org_path, org_level, status, deleted, login_ip, login_date, create_by, create_time, update_by, update_time, remark, wx_openid, wx_nickname, wx_avatar, user_type, merchant_id) VALUES
(1, 'admin', '000001', '$2b$10$RcSVjqunYaYZhohK74Q2UuTFZN6cxc.9Q54gWsPMEs37xjT4y6o0m', '系统管理员', 'admin@mall.com', '13800138000', '0', NULL, 1101, 1001, '1/1001/1101', 2, 1, 0, NULL, NULL, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL, NULL, NULL, NULL, 'STAFF', NULL);

-- ============================================
-- 2. sys_role（系统角色）
-- ============================================

INSERT INTO sys_role (id, role_name, role_key, role_sort, data_scope, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(1,  '超级管理员', 'admin',                1,  '1', 1, 0, 'admin',  '2026-01-25 23:31:25', 'admin', '2026-04-07 10:00:00', NULL),
(2,  '招商经理',   'recruitment_manager',   2,  '3', 1, 0, 'admin',  '2026-01-25 23:31:25', 'admin', '2026-03-31 21:40:31', NULL),
(3,  '营运经理',   'operation_manager',     3,  '3', 1, 0, 'admin',  '2026-01-25 23:31:25', 'admin', '2026-03-20 10:15:44', NULL),
(4,  '财务经理',   'finance_manager',       4,  '3', 1, 0, 'admin',  '2026-01-25 23:31:25', 'admin', '2026-03-10 20:13:20', NULL),
(5,  '普通员工',   'employee',             5,  '4', 1, 0, 'admin',  '2026-01-25 23:31:25', '',      '2026-01-25 23:31:25', NULL),
(6,  '物业主管',   'property_supervisor',   6,  '1', 1, 0, 'system', '2026-03-04 08:16:35', 'admin', '2026-03-10 13:24:43', '负责物业巡检、报修处理等操作'),
(10, '仓库管理员', 'warehouse_manager',    10,  '1', 1, 0, 'admin',  '2026-03-12 16:52:43', 'admin', '2026-03-12 16:52:43', '负责仓库入库、出库、盘点等操作'),
(11, '采购专员',   'purchase_staff',       11,  '1', 1, 0, 'admin',  '2026-03-12 16:52:43', 'admin', '2026-03-12 16:52:43', '负责采购申请、订单管理等操作'),
(12, '销售专员',   'sales_staff',          12,  '1', 1, 0, 'admin',  '2026-03-12 16:52:43', 'admin', '2026-03-12 16:52:43', '负责销售订单、客户管理等操作'),
(2027714023949492226, '招商专员', 'recruitment_user', 1, '1', 1, 0, 'admin', '2026-02-28 19:54:31', 'admin', '2026-03-31 15:56:30', '');

-- ============================================
-- 3. sys_user_role（用户角色关联）
-- ============================================

INSERT INTO sys_user_role (user_id, role_id) VALUES
(1, 1);

-- ============================================
-- 4. sys_user_login_org（用户可登录组织）
-- ============================================

INSERT INTO sys_user_login_org (id, user_id, org_id, is_default, create_time, update_time) VALUES
(18, 1, 1,    1, '2026-01-25 23:32:15', '2026-01-25 23:32:15'),
(19, 1, 1001, 0, '2026-01-25 23:32:15', '2026-01-25 23:32:15'),
(20, 1, 1002, 0, '2026-01-25 23:32:15', '2026-01-25 23:32:15'),
(21, 1, 1003, 0, '2026-01-25 23:32:15', '2026-01-25 23:32:15'),
(22, 1, 1004, 0, '2026-01-25 23:32:15', '2026-01-25 23:32:15'),
(23, 1, 1005, 0, '2026-01-25 23:32:15', '2026-01-25 23:32:15');

-- ============================================
-- 5. sys_organization（组织机构）
-- ============================================

INSERT INTO sys_organization (id, org_name, org_code, org_level, parent_id, org_path, sort_order, leader, leader_phone, contact_phone, address, business_scope, status, create_by, create_time, update_by, update_time, remark, total_area, rentable_area) VALUES
(1,    '万达集团',       'HQ',   1, NULL, '1',         1, NULL, NULL, NULL, NULL,    NULL, 1, '',  '2026-01-25 23:31:25', '',  '2026-01-25 23:31:25', NULL, NULL, NULL),
(1001, '北京朝阳店',     'BJ001', 2, 1,    '1/1001',    1, NULL, NULL, NULL, '北京市朝阳区建国路93号', NULL, 1, '',  '2026-01-25 23:31:25', '',  '2026-01-25 23:31:25', NULL, 85000.00, 62000.00),
(1002, '上海浦东店',     'SH001', 2, 1,    '1/1002',    2, NULL, NULL, NULL, '上海市浦东新区陆家嘴环路1000号', NULL, 1, '',  '2026-01-25 23:31:25', '',  '2026-01-25 23:31:25', NULL, 72000.00, 53000.00),
(1003, '深圳南山店',     'SZ001', 2, 1,    '1/1003',    3, NULL, NULL, NULL, '深圳市南山区后海大道', NULL, 1, '',  '2026-01-25 23:31:25', '',  '2026-01-25 23:31:25', NULL, 60000.00, 45000.00),
(1004, '广州天河店',     'GZ001', 2, 1,    '1/1004',    4, NULL, NULL, NULL, '广州市天河区体育西路', NULL, 1, '',  '2026-01-25 23:31:25', '',  '2026-01-25 23:31:25', NULL, 55000.00, 40000.00),
(1005, '成都春熙路店',   'CD001', 2, 1,    '1/1005',    5, NULL, NULL, NULL, '成都市锦江区春熙路', NULL, 1, '',  '2026-01-25 23:31:25', '',  '2026-01-25 23:31:25', NULL, 48000.00, 35000.00);

-- ============================================
-- 6. sys_dept（部门）
-- dept_code 遵循 DEPT HIERARCHICAL 规则: (2,2,2,2,2,3)
-- 层级: 01 → 0101 → 010101 → ...
-- ============================================
-- 结构说明:
-- 01  万达集团
-- ├── 0101  招商部         (集团直管)
-- ├── 0102  财务部         (集团直管)
-- ├── 0103  战略规划部     (集团直管)
-- ├── 0104  销售部         (集团直管)
-- ├── 0105  采购部         (集团直管)
-- ├── 0106  仓储部         (集团直管)
-- ├── 0107  北京朝阳Mall   (门店-1001)
-- │   ├── 010701  运营部
-- │   ├── 010702  信息部
-- │   ├── 010703  总经理办公室
-- │   ├── 010704  招商部
-- │   ├── 010705  财务部
-- │   ├── 010706  物业部
-- │   └── 010707  安保部
-- └── 0108  上海浦东Mall   (门店-1002)
--     ├── 010801  运营部
--     ├── 010802  招商部
--     ├── 010803  财务部
--     └── 010804  物业部
-- ============================================

-- Level 1: 根节点
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, dept_category, is_leaf, org_id, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(1, 0, '万达集团', '01', 1, '', '', '', 'HEADQUARTERS', 0, 1, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', '集团根节点');

-- Level 2: 集团直管部门
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, dept_category, is_leaf, org_id, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(2,                      1, '招商部',     '0101', 1, '', '', '', 'SALES',      1, 1,    1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(4,                      1, '财务部',     '0102', 2, '', '', '', 'FINANCE',    1, 1,    1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2026520739864584194,   1, '战略规划部', '0103', 3, '', '', '', 'NORMAL',     1, 1,    1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2028800000000000001,   1, '销售部',     '0104', 4, '', '', '', 'SALES',      1, 1,    1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2028800000000000002,   1, '采购部',     '0105', 5, '', '', '', 'PURCHASE',   1, 1,    1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2028800000000000003,   1, '仓储部',     '0106', 6, '', '', '', 'WAREHOUSE',  1, 1,    1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL);

-- Level 2: 门店节点
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, dept_category, is_leaf, org_id, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(2019989843049058306, 1, '北京朝阳Mall', '0107', 7, '', '', '', 'STORE', 0, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2019990949716168705, 1, '上海浦东Mall', '0108', 8, '', '', '', 'STORE', 0, 1002, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL);

-- Level 3: 北京朝阳Mall 下属部门
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, dept_category, is_leaf, org_id, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(1101,                    2019989843049058306, '运营部',       '010701', 1, '', '', '', 'NORMAL',       1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2026527362544771074,    2019989843049058306, '信息部',       '010702', 2, '', '', '', 'NORMAL',       1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(2028704130064146433,    2019989843049058306, '总经理办公室', '010703', 3, '', '', '', 'NORMAL',       1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1102,                    2019989843049058306, '招商部',       '010704', 4, '', '', '', 'SALES',        1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1103,                    2019989843049058306, '财务部',       '010705', 5, '', '', '', 'FINANCE',      1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1104,                    2019989843049058306, '物业部',       '010706', 6, '', '', '', 'PROPERTY',     1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1105,                    2019989843049058306, '安保部',       '010707', 7, '', '', '', 'SECURITY',     1, 1001, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL);

-- Level 3: 上海浦东Mall 下属部门
INSERT INTO sys_dept (id, parent_id, dept_name, dept_code, sort_order, leader, phone, email, dept_category, is_leaf, org_id, status, deleted, create_by, create_time, update_by, update_time, remark) VALUES
(1201, 2019990949716168705, '运营部', '010801', 1, '', '', '', 'NORMAL',   1, 1002, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1202, 2019990949716168705, '招商部', '010802', 2, '', '', '', 'SALES',    1, 1002, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1203, 2019990949716168705, '财务部', '010803', 3, '', '', '', 'FINANCE',  1, 1002, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL),
(1204, 2019990949716168705, '物业部', '010804', 4, '', '', '', 'PROPERTY', 1, 1002, 1, 0, '', '2026-01-25 23:31:25', '', '2026-04-07 10:00:00', NULL);

-- ============================================
-- 7. sys_dict（数据字典）
-- ============================================

INSERT INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time, update_by, update_time, remark) VALUES
(1, '用户性别',   'sys_user_sex',      1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(2, '菜单状态',   'sys_show_hide',     1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(3, '系统开关',   'sys_normal_disable', 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(4, '任务状态',   'sys_job_status',    1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(5, '商户状态',   'merchant_status',   1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(6, '资产状态',   'asset_status',      1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(7, '部门分类',   'dept_category',     1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL);

-- ============================================
-- 8. sys_dict_item（字典项 - dept_category）
-- ============================================

INSERT INTO sys_dict_item (id, dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time, update_by, update_time, remark) VALUES
(1, 7, 1, '总部',   'HEADQUARTERS', NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(2, 7, 2, '项目',   'PROJECT',      NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(3, 7, 3, '门店',   'STORE',        NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(4, 7, 4, '普通部门', 'NORMAL',      NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(5, 7, 5, '销售部门', 'SALES',      NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(6, 7, 6, '采购部门', 'PURCHASE',    NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(7, 7, 7, '仓储部门', 'WAREHOUSE',   NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(8, 7, 8, '财务部门', 'FINANCE',     NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL),
(9, 7, 9, '运营部门', 'OPERATION',    NULL, NULL, 0, 1, '', '2026-01-25 23:31:25', '', '2026-01-25 23:31:25', NULL);

-- ============================================
-- 9. sys_code_rule（编码规则）
-- separator 是 MySQL 保留字，必须用反引号
-- ============================================

INSERT INTO sys_code_rule (id, rule_code, rule_name, biz_type, gen_mode, code_pattern, prefix, `separator`, date_format, seq_length, reset_cycle, level_lengths, max_level, pattern_desc, example, status, is_system, remark, create_by, create_time, update_by, update_time) VALUES
(1,    'DEPT',     '部门编码', 'DEPT',     'AUTO',   'HIERARCHICAL', '',    '', '', 0, 'NEVER', '2,2,2,2,2,3', 6, '层级编码：父级编码+本级段，各级位数可配置',          '01->0101->010101',                        1, 1, NULL, NULL, '2026-04-02 14:22:03', NULL, '2026-04-02 14:22:03'),
(2,    'PRODUCT',  '商品编码', 'PRODUCT',  'AUTO',   'PURE_SEQ',     'PRD', '-', '', 6, 'NEVER', NULL,          NULL, '前缀+分隔符+序列号，永不重置',                       'PRD-000001',                              1, 1, NULL, NULL, '2026-04-02 14:22:03', NULL, '2026-04-02 14:22:03'),
(3,    'USER',     '用户编码', 'USER',     'MANUAL', 'PURE_SEQ',     '',    '', '', 6, 'NEVER', NULL,          NULL, '前缀+分隔符+序列号，永不重置',                       '000001',                                  1, 1, NULL, NULL, '2026-04-02 14:22:03', NULL, '2026-04-02 14:22:03'),
(13,   'MERCHANT', '商户编码', 'MERCHANT', 'AUTO',   'PURE_SEQ',     'MCH', '-', '', 6, 'NEVER', NULL,          NULL, '前缀+分隔符+序列号，永不重置',                       'MCH-000001',                              1, 1, NULL, NULL, '2026-04-02 18:39:43', NULL, '2026-04-02 18:39:43'),
(14,   'CATEGORY', '品类编码', 'CATEGORY', 'AUTO',   'HIERARCHICAL', '',    '', '', 0, 'NEVER', '2,2,2',       3,    '层级编码：按品类分级，支持3级',                      '01->0101->010101',                        1, 1, NULL, NULL, '2026-04-02 18:39:43', NULL, '2026-04-02 18:39:43'),
(15,   'BRAND',    '品牌编码', 'BRAND',    'AUTO',   'PURE_SEQ',     'BRD', '-', '', 4, 'NEVER', NULL,          NULL, '前缀+分隔符+序列号，永不重置',                       'BRD-0001',                                1, 1, NULL, NULL, '2026-04-02 18:39:43', NULL, '2026-04-02 18:39:43'),
(16,   'REGION',   '地区编码', 'REGION',   'AUTO',   'HIERARCHICAL', '',    '', '', 0, 'NEVER', '2,2,2,2',     4,    '层级编码：省-市-区-街道，支持4级',                   '01->0101->010101->01010101',              1, 1, NULL, NULL, '2026-04-02 18:39:43', NULL, '2026-04-02 18:39:43');

-- ============================================
-- 10. sys_sign_company（签章公司）
-- ============================================

INSERT INTO sys_sign_company (id, org_id, company_name, company_code, legal_person, contact_phone, address, bank_name, bank_account, business_scope, sort_order, status, remark, deleted, create_by, create_time, update_by, update_time) VALUES
(1, 1001, '深圳茂盛物业管理有限公司', '9028728391221', '张华', NULL, NULL, NULL, NULL, NULL, 0, 1, '', 0, 'admin', '2026-02-25 10:20:41', 'admin', '2026-02-25 10:20:41'),
(2, 1001, '深圳乾坤物业管理有限公司', '212x221213', 'lis', NULL, NULL, NULL, NULL, NULL, 0, 1, '', 0, 'admin', '2026-02-25 10:21:55', 'admin', '2026-02-25 10:21:55');

-- ============================================
-- 11. sys_code_sequence（编码序列初始值）
-- USER: 已有 admin(000001)，下一个从 000002 开始
-- ============================================

INSERT INTO sys_code_sequence (rule_id, sequence_key, current_val, create_time, update_time) VALUES
(3, '', 1, NOW(), NOW());

SET FOREIGN_KEY_CHECKS = 1;
