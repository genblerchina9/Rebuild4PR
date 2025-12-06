USE mall_manage_system;

-- ----------------------------
-- 组织架构数据初始化脚本
-- ----------------------------

-- 清理现有组织架构数据（保留原有部门数据作为兼容）
DELETE FROM sys_organization WHERE id >= 1000;

-- ----------------------------
-- 1. 初始化组织架构数据
-- ----------------------------

-- 总部
INSERT INTO sys_organization (id, org_name, org_code, org_level, parent_id, org_path, sort_order, leader, leader_phone, contact_phone, address, business_scope, status, create_by, create_time, remark) VALUES
(1, '购物中心总部', 'HQ', 1, NULL, '1', 1, '董事长', '400-888-8888', '400-888-8888', '北京市朝阳区建国路88号', '商业地产开发、购物中心运营管理', 1, 'system', NOW(), '购物中心总部');

-- 门店/项目
INSERT INTO sys_organization (id, org_name, org_code, org_level, parent_id, org_path, sort_order, leader, leader_phone, contact_phone, address, business_scope, status, create_by, create_time, remark) VALUES
(1001, '北京朝阳店', 'BJ001', 2, 1, '1/1001', 1, '张总经理', '138-0000-1001', '010-8888-1001', '北京市朝阳区建国路88号', '购物中心运营管理', 1, 'system', NOW(), '北京朝阳大悦城'),
(1002, '上海浦东店', 'SH001', 2, 1, '1/1002', 2, '李总经理', '138-0000-1002', '021-8888-1002', '上海市浦东新区陆家嘴环路1000号', '购物中心运营管理', 1, 'system', NOW(), '上海浦东正大广场'),
(1003, '深圳南山店', 'SZ001', 2, 1, '1/1003', 3, '王总经理', '138-0000-1003', '0755-8888-1003', '深圳市南山区海德三道195号', '购物中心运营管理', 1, 'system', NOW(), '深圳海岸城'),
(1004, '广州天河店', 'GZ001', 2, 1, '1/1004', 4, '刘总经理', '138-0000-1004', '020-8888-1004', '广州市天河区天河路208号', '购物中心运营管理', 1, 'system', NOW(), '广州太古汇'),
(1005, '成都春熙路店', 'CD001', 2, 1, '1/1005', 5, '陈总经理', '138-0000-1005', '028-8888-1005', '成都市锦江区春熙路北段8号', '购物中心运营管理', 1, 'system', NOW(), '成都IFS');

-- 北京朝阳店部门
INSERT INTO sys_organization (id, org_name, org_code, org_level, parent_id, org_path, sort_order, leader, leader_phone, contact_phone, address, business_scope, status, create_by, create_time, remark) VALUES
(1101, '运营部', 'BJ001_OP', 3, 1001, '1/1001/1101', 1, '运营总监', '138-1001-1101', '010-8888-1101', '北京市朝阳区建国路88号', '商场运营管理、活动策划', 1, 'system', NOW(), '北京朝阳店运营部'),
(1102, '招商部', 'BJ001_RE', 3, 1001, '1/1001/1102', 2, '招商总监', '138-1001-1102', '010-8888-1102', '北京市朝阳区建国路88号', '商户招商、品牌管理', 1, 'system', NOW(), '北京朝阳店招商部'),
(1103, '财务部', 'BJ001_FI', 3, 1001, '1/1001/1103', 3, '财务总监', '138-1001-1103', '010-8888-1103', '北京市朝阳区建国路88号', '财务管理、账务处理', 1, 'system', NOW(), '北京朝阳店财务部'),
(1104, '物业部', 'BJ001_PM', 3, 1001, '1/1001/1104', 4, '物业总监', '138-1001-1104', '010-8888-1104', '北京市朝阳区建国路88号', '物业管理、设施维护', 1, 'system', NOW(), '北京朝阳店物业部'),
(1105, '安保部', 'BJ001_SC', 3, 1001, '1/1001/1105', 5, '安保总监', '138-1001-1105', '010-8888-1105', '北京市朝阳区建国路88号', '安全管理、应急预案', 1, 'system', NOW(), '北京朝阳店安保部');

-- 上海浦东店部门
INSERT INTO sys_organization (id, org_name, org_code, org_level, parent_id, org_path, sort_order, leader, leader_phone, contact_phone, address, business_scope, status, create_by, create_time, remark) VALUES
(1201, '运营部', 'SH001_OP', 3, 1002, '1/1002/1201', 1, '运营总监', '138-1002-1201', '021-8888-1201', '上海市浦东新区陆家嘴环路1000号', '商场运营管理、活动策划', 1, 'system', NOW(), '上海浦东店运营部'),
(1202, '招商部', 'SH001_RE', 3, 1002, '1/1002/1202', 2, '招商总监', '138-1002-1202', '021-8888-1202', '上海市浦东新区陆家嘴环路1000号', '商户招商、品牌管理', 1, 'system', NOW(), '上海浦东店招商部'),
(1203, '财务部', 'SH001_FI', 3, 1002, '1/1002/1203', 3, '财务总监', '138-1002-1203', '021-8888-1203', '上海市浦东新区陆家嘴环路1000号', '财务管理、账务处理', 1, 'system', NOW(), '上海浦东店财务部'),
(1204, '物业部', 'SH001_PM', 3, 1002, '1/1002/1204', 4, '物业总监', '138-1002-1204', '021-8888-1204', '上海市浦东新区陆家嘴环路1000号', '物业管理、设施维护', 1, 'system', NOW(), '上海浦东店物业部');

-- 深圳南山店部门
INSERT INTO sys_organization (id, org_name, org_code, org_level, parent_id, org_path, sort_order, leader, leader_phone, contact_phone, address, business_scope, status, create_by, create_time, remark) VALUES
(1301, '运营部', 'SZ001_OP', 3, 1003, '1/1003/1301', 1, '运营总监', '138-1003-1301', '0755-8888-1301', '深圳市南山区海德三道195号', '商场运营管理、活动策划', 1, 'system', NOW(), '深圳南山店运营部'),
(1302, '招商部', 'SZ001_RE', 3, 1003, '1/1003/1302', 2, '招商总监', '138-1003-1302', '0755-8888-1302', '深圳市南山区海德三道195号', '商户招商、品牌管理', 1, 'system', NOW(), '深圳南山店招商部'),
(1303, '财务部', 'SZ001_FI', 3, 1003, '1/1003/1303', 3, '财务总监', '138-1003-1303', '0755-8888-1303', '深圳市南山区海德三道195号', '财务管理、账务处理', 1, 'system', NOW(), '深圳南山店财务部');

-- ----------------------------
-- 2. 更新用户表的组织信息
-- ----------------------------

-- 更新admin用户的组织信息（总部）
UPDATE sys_user SET org_id = 1, org_path = '1', org_level = 1 WHERE id = 1;

-- 更新部门用户的组织信息（迁移到新的组织架构）
UPDATE sys_user SET org_id = 1101, org_path = '1/1001/1101', org_level = 3 WHERE dept_id = 1; -- 总经办 -> 运营部
UPDATE sys_user SET org_id = 1102, org_path = '1/1001/1102', org_level = 3 WHERE dept_id = 2; -- 运营部 -> 招商部
UPDATE sys_user SET org_id = 1103, org_path = '1/1001/1103', org_level = 3 WHERE dept_id = 3; -- 财务部 -> 财务部

-- ----------------------------
-- 3. 为用户分配组织登录权限
-- ----------------------------

-- 清理现有用户组织权限
DELETE FROM sys_user_login_org;

-- 为admin用户分配总部权限（默认）
INSERT INTO sys_user_login_org (user_id, org_id, is_default, create_time) VALUES
(1, 1, 1, NOW());  -- admin用户默认登录总部

-- 为admin用户分配所有门店权限
INSERT INTO sys_user_login_org (user_id, org_id, is_default, create_time) VALUES
(1, 1001, 0, NOW()),  -- 北京朝阳店
(1, 1002, 0, NOW()),  -- 上海浦东店
(1, 1003, 0, NOW()),  -- 深圳南山店
(1, 1004, 0, NOW()),  -- 广州天河店
(1, 1005, 0, NOW());  -- 成都春熙路店

-- 创建一些示例用户并分配组织权限
INSERT IGNORE INTO sys_user (id, username, password, realname, email, phone, sex, org_id, org_path, org_level, dept_id, status, create_by, create_time) VALUES
(10, 'bj_manager', '$2a$10$7JB720yubVSOfvWbfqn', '北京朝阳店经理', 'bj.manager@mall.com', '138-1001-0001', '0', 1001, '1/1001', 2, 1101, 1, 'admin', NOW()),
(11, 'sh_manager', '$2a$10$7JB720yubVSOfvWbfqn', '上海浦东店经理', 'sh.manager@mall.com', '138-1002-0001', '0', 1002, '1/1002', 2, 1201, 1, 'admin', NOW()),
(12, 'sz_manager', '$2a$10$7JB720yubVSOfvWbfqn', '深圳南山店经理', 'sz.manager@mall.com', '138-1003-0001', '0', 1003, '1/1003', 2, 1301, 1, 'admin', NOW()),
(13, 'bj_operation', '$2a$10$7JB720yubVSOfvWbfqn', '北京运营主管', 'bj.operation@mall.com', '138-1001-1101', '0', 1101, '1/1001/1101', 3, 1101, 1, 'admin', NOW()),
(14, 'bj_recruitment', '$2a$10$7JB720yubVSOfvWbfqn', '北京招商主管', 'bj.recruitment@mall.com', '138-1001-1102', '0', 1102, '1/1001/1102', 3, 1102, 1, 'admin', NOW());

-- 为示例用户分配组织权限
INSERT INTO sys_user_login_org (user_id, org_id, is_default, create_time) VALUES
-- 北京朝阳店经理
(10, 1001, 1, NOW()),  -- 默认登录北京朝阳店
(10, 1, 0, NOW()),    -- 也可登录总部

-- 上海浦东店经理
(11, 1002, 1, NOW()),  -- 默认登录上海浦东店
(11, 1, 0, NOW()),    -- 也可登录总部

-- 深圳南山店经理
(12, 1003, 1, NOW()),  -- 默认登录深圳南山店
(12, 1, 0, NOW()),    -- 也可登录总部

-- 北京运营主管（只能登录北京朝阳店和下属部门）
(13, 1001, 1, NOW()),  -- 默认登录北京朝阳店
(13, 1101, 0, NOW()),  -- 也可登录运营部

-- 北京招商主管（只能登录北京朝阳店和下属部门）
(14, 1001, 1, NOW()),  -- 默认登录北京朝阳店
(14, 1102, 0, NOW());  -- 也可登录招商部

-- ----------------------------
-- 4. 初始化数据权限规则
-- ----------------------------

INSERT INTO sys_data_permission_rule (id, rule_name, control_object, org_level_control, data_scope_type, scope_expression, sql_condition, description, status, create_by, create_time) VALUES
-- 总部权限规则
(1, '总部全部数据权限', 'USER', '{"1": "HQ_ALL", "2": "HQ_STORES"}', 1, '1=1', NULL, '总部用户可查看所有数据', 1, 'system', NOW()),
(2, '总部门店数据权限', 'ASSET', '{"1": "HQ_STORES"}', 2, 'org_level IN (1,2)', NULL, '总部用户可查看所有门店资产数据', 1, 'system', NOW()),
(3, '总部商户数据权限', 'MERCHANT', '{"1": "HQ_STORES"}', 2, 'org_level IN (1,2)', NULL, '总部用户可查看所有门店商户数据', 1, 'system', NOW()),

-- 门店权限规则
(4, '门店全部数据权限', 'USER', '{"2": "STORE_ALL", "3": "DEPT_ALL"}', 10, 'org_id = :currentOrgId OR org_id IN (SELECT id FROM sys_organization WHERE parent_id = :currentOrgId)', NULL, '门店用户可查看本门店所有数据', 1, 'system', NOW()),
(5, '门店部门数据权限', 'USER', '{"2": "STORE_DEPTS", "3": "DEPT_SELF"}', 11, 'org_path LIKE :currentOrgPath || "%"', NULL, '门店用户可查看本门店所有部门数据', 1, 'system', NOW()),
(6, '门店资产数据权限', 'ASSET', '{"2": "STORE_ALL"}', 12, 'org_id = :currentOrgId', NULL, '门店用户只能查看本门店资产', 1, 'system', NOW()),
(7, '门店商户数据权限', 'MERCHANT', '{"2": "STORE_ALL"}', 12, 'org_id = :currentOrgId', NULL, '门店用户只能查看本门店商户', 1, 'system', NOW()),

-- 部门权限规则
(8, '部门本部门数据权限', 'USER', '{"3": "DEPT_SELF"}', 21, 'org_id = :currentOrgId', NULL, '部门用户只能查看本部门数据', 1, 'system', NOW()),
(9, '部门及下级部门权限', 'USER', '{"3": "DEPT_CHILD"}', 22, 'org_path LIKE :currentOrgPath || "%"', NULL, '部门用户可查看本部门及下级部门数据', 1, 'system', NOW()),

-- 特殊数据权限规则
(10, '价格数据权限', 'PRICE', '{"2": "STORE_DEPTS", "3": "DEPT_SELF"}', 50, '(org_path LIKE :currentOrgPath || "%" AND price_type = "sale") OR (org_path LIKE :currentOrgPath || "%" AND price_type = "purchase" AND has_permission(:currentUser, "price:purchase:view"))', NULL, '价格数据权限：销售价格按组织架构控制，采购价格需要额外权限', 1, 'system', NOW()),
(11, 'POS机数据权限', 'POS', '{"2": "STORE_DEPTS", "3": "DEPT_SELF"}', 60, 'org_id IN (SELECT merchant_id FROM merchant_info WHERE org_id = :currentOrgId)', NULL, 'POS机权限基于商户归属', 1, 'system', NOW()),
(12, '合同数据权限', 'CONTRACT', '{"2": "STORE_DEPTS", "3": "DEPT_SELF"}', 70, 'org_id = :currentOrgId OR merchant_id IN (SELECT id FROM merchant_info WHERE org_id = :currentOrgId)', NULL, '合同数据基于门店和商户权限控制', 1, 'system', NOW());

-- ----------------------------
-- 5. 为角色分配数据权限
-- ----------------------------

-- 清理现有角色数据权限
DELETE FROM sys_role_data_permission;

-- 超级管理员权限（所有权限）
INSERT INTO sys_role_data_permission (role_id, rule_id, org_id, create_time) VALUES
(1, 1, 1, NOW()),  -- 总部全部数据权限
(1, 2, 1, NOW()),  -- 总部门店数据权限
(1, 3, 1, NOW());  -- 总部商户数据权限

-- 运营经理权限（门店级权限）
INSERT INTO sys_role_data_permission (role_id, rule_id, org_id, create_time) VALUES
(2, 4, 1001, NOW()),  -- 北京朝阳店全部数据权限
(2, 4, 1002, NOW()),  -- 上海浦东店全部数据权限
(2, 5, 1001, NOW()),  -- 北京朝阳店部门数据权限
(2, 5, 1002, NOW()),  -- 上海浦东店部门数据权限
(2, 6, 1001, NOW()),  -- 北京朝阳店资产数据权限
(2, 6, 1002, NOW()),  -- 上海浦东店资产数据权限
(2, 7, 1001, NOW()),  -- 北京朝阳店商户数据权限
(2, 7, 1002, NOW());  -- 上海浦东店商户数据权限

-- 招商经理权限（门店级+部门级权限）
INSERT INTO sys_role_data_permission (role_id, rule_id, org_id, create_time) VALUES
(3, 4, 1001, NOW()),  -- 北京朝阳店全部数据权限
(3, 5, 1001, NOW()),  -- 北京朝阳店部门数据权限
(3, 6, 1001, NOW()),  -- 北京朝阳店资产数据权限
(3, 7, 1001, NOW()),  -- 北京朝阳店商户数据权限
(3, 12, 1001, NOW()); -- 北京朝阳店合同数据权限

-- 财务经理权限（门店级+特殊权限）
INSERT INTO sys_role_data_permission (role_id, rule_id, org_id, create_time) VALUES
(4, 4, 1001, NOW()),  -- 北京朝阳店全部数据权限
(4, 5, 1001, NOW()),  -- 北京朝阳店部门数据权限
(4, 6, 1001, NOW()),  -- 北京朝阳店资产数据权限
(4, 7, 1001, NOW()),  -- 北京朝阳店商户数据权限
(4, 10, 1001, NOW()), -- 北京朝阳店价格数据权限（包含采购价格权限）
(4, 12, 1001, NOW()); -- 北京朝阳店合同数据权限

-- 普通员工权限（部门级权限）
INSERT INTO sys_role_data_permission (role_id, rule_id, org_id, create_time) VALUES
(5, 8, 1101, NOW()),  -- 北京朝阳店运营部本部门数据权限
(5, 9, 1101, NOW()),  -- 北京朝阳店运营部及下级部门权限（如果有下级部门）
(5, 11, 1101, NOW()); -- 北京朝阳店运营部POS机数据权限

COMMIT;

-- ----------------------------
-- 数据验证
-- ----------------------------
SELECT '=== 组织架构数据初始化完成 ===' as info;

SELECT '=== 总部数据 ===' as info;
SELECT id, org_name, org_code, org_level, parent_id, org_path, leader, status FROM sys_organization WHERE org_level = 1;

SELECT '=== 门店数据 ===' as info;
SELECT id, org_name, org_code, org_level, parent_id, org_path, leader, status FROM sys_organization WHERE org_level = 2 ORDER BY sort_order;

SELECT '=== 部门数据（前10个） ===' as info;
SELECT id, org_name, org_code, org_level, parent_id, org_path, leader, status FROM sys_organization WHERE org_level = 3 ORDER BY org_path, sort_order LIMIT 10;

SELECT '=== 用户组织信息 ===' as info;
SELECT id, username, realname, org_id, org_path, org_level FROM sys_user WHERE org_id IS NOT NULL ORDER BY id LIMIT 10;

SELECT '=== 用户登录组织权限 ===' as info;
SELECT ulo.user_id, u.username, u.realname, ulo.org_id, o.org_name, o.org_path, ulo.is_default
FROM sys_user_login_org ulo
JOIN sys_user u ON ulo.user_id = u.id
JOIN sys_organization o ON ulo.org_id = o.id
ORDER BY ulo.user_id, ulo.is_default DESC;

SELECT '=== 数据权限规则 ===' as info;
SELECT id, rule_name, control_object, data_scope_type, description, status FROM sys_data_permission_rule ORDER BY id;

SELECT '=== 角色数据权限关联 ===' as info;
SELECT rdp.role_id, r.role_name, rdp.rule_id, dpr.rule_name, o.org_name, rdp.org_id
FROM sys_role_data_permission rdp
JOIN sys_role r ON rdp.role_id = r.id
JOIN sys_data_permission_rule dpr ON rdp.rule_id = dpr.id
LEFT JOIN sys_organization o ON rdp.org_id = o.id
ORDER BY rdp.role_id, rdp.rule_id;

SELECT '=== 组织架构初始化成功 ===' as info;