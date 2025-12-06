USE mall_manage_system;

-- ----------------------------
-- 矩阵式数据权限系统 - 初始化数据
-- ----------------------------

-- ----------------------------
-- 1. 初始化资源权限范围规则
-- ----------------------------
INSERT INTO sys_resource_scope_rule (
    resource_type, scope_type, rule_name, scope_expression,
    sql_condition_template, condition_params, priority, is_system_rule, status, description
) VALUES
-- 部门权限规则
('DEPT', 1, '全部部门权限', 'ALL_DEPARTMENTS', '1=1', '{}', 100, 1, 1, '可以访问所有部门数据'),
('DEPT', 2, '自定义部门权限', 'CUSTOM_DEPARTMENTS', 'dept_id IN (#{deptIds})', '{"deptIds": "逗号分隔的部门ID列表"}', 90, 1, 1, '只能访问指定部门的数据'),
('DEPT', 3, '本部门权限', 'OWN_DEPARTMENT', 'dept_id = #{currentUserDeptId}', '{}', 80, 1, 1, '只能访问本部门的数据'),
('DEPT', 4, '本部门及下级权限', 'OWN_AND_CHILD_DEPARTMENTS', 'dept_path LIKE CONCAT(#{currentUserDeptPath}, \'%\')', '{}', 70, 1, 1, '可以访问本部门及所有下级部门的数据'),
('DEPT', 5, '个人部门权限', 'PERSONAL_DEPARTMENT', 'leader_id = #{currentUserId}', '{}', 60, 1, 1, '只能访问自己负责的部门数据'),

-- 资产权限规则
('ASSET_BUILDING', 1, '全部建筑权限', 'ALL_BUILDINGS', '1=1', '{}', 100, 1, 1, '可以访问所有建筑数据'),
('ASSET_BUILDING', 2, '自定义建筑权限', 'CUSTOM_BUILDINGS', 'id IN (#{buildingIds})', '{"buildingIds": "逗号分隔的建筑ID列表"}', 90, 1, 1, '只能访问指定的建筑'),
('ASSET_BUILDING', 3, '本部门建筑权限', 'OWN_DEPT_BUILDINGS', 'dept_id = #{currentUserDeptId}', '{}', 80, 1, 1, '只能访问本部门的建筑'),
('ASSET_BUILDING', 4, '本部门及下级建筑权限', 'OWN_AND_CHILD_BUILDINGS', 'dept_id IN (#{accessibleDeptIds})', '{"accessibleDeptIds": "可访问的部门ID列表"}', 70, 1, 1, '可以访问本部门及下级部门的建筑'),
('ASSET_BUILDING', 5, '个人负责建筑权限', 'PERSONAL_BUILDINGS', 'manager_id = #{currentUserId}', '{}', 60, 1, 1, '只能访问自己负责的建筑'),

('ASSET_FLOOR', 1, '全部楼层权限', 'ALL_FLOORS', '1=1', '{}', 100, 1, 1, '可以访问所有楼层'),
('ASSET_FLOOR', 2, '自定义楼层权限', 'CUSTOM_FLOORS', 'id IN (#{floorIds})', '{"floorIds": "逗号分隔的楼层ID列表"}', 90, 1, 1, '只能访问指定楼层'),
('ASSET_FLOOR', 3, '本部门楼层权限', 'OWN_DEPT_FLOORS', 'dept_id = #{currentUserDeptId}', '{}', 80, 1, 1, '只能访问本部门的楼层'),
('ASSET_FLOOR', 4, '本部门及下级楼层权限', 'OWN_AND_CHILD_FLOORS', 'dept_id IN (#{accessibleDeptIds})', '{"accessibleDeptIds": "可访问的部门ID列表"}', 70, 1, 1, '可以访问本部门及下级部门的楼层'),
('ASSET_FLOOR', 5, '个人负责楼层权限', 'PERSONAL_FLOORS', 'manager_id = #{currentUserId}', '{}', 60, 1, 1, '只能访问自己负责的楼层'),

('ASSET_SHOP', 1, '全部铺位权限', 'ALL_SHOPS', '1=1', '{}', 100, 1, 1, '可以访问所有铺位'),
('ASSET_SHOP', 2, '自定义铺位权限', 'CUSTOM_SHOPS', 'id IN (#{shopIds})', '{"shopIds": "逗号分隔的铺位ID列表"}', 90, 1, 1, '只能访问指定铺位'),
('ASSET_SHOP', 3, '本部门铺位权限', 'OWN_DEPT_SHOPS', 'dept_id = #{currentUserDeptId}', '{}', 80, 1, 1, '只能访问本部门的铺位'),
('ASSET_SHOP', 4, '本部门及下级铺位权限', 'OWN_AND_CHILD_SHOPS', 'dept_id IN (#{accessibleDeptIds})', '{"accessibleDeptIds": "可访问的部门ID列表"}', 70, 1, 1, '可以访问本部门及下级部门的铺位'),
('ASSET_SHOP', 5, '个人负责铺位权限', 'PERSONAL_SHOPS', 'manager_id = #{currentUserId}', '{}', 60, 1, 1, '只能访问自己负责的铺位'),

-- 商户权限规则
('MERCHANT', 1, '全部商户权限', 'ALL_MERCHANTS', '1=1', '{}', 100, 1, 1, '可以访问所有商户'),
('MERCHANT', 2, '自定义商户权限', 'CUSTOM_MERCHANTS', 'id IN (#{merchantIds})', '{"merchantIds": "逗号分隔的商户ID列表"}', 90, 1, 1, '只能访问指定商户'),
('MERCHANT', 3, '本部门商户权限', 'OWN_DEPT_MERCHANTS', 'dept_id = #{currentUserDeptId}', '{}', 80, 1, 1, '只能访问本部门的商户'),
('MERCHANT', 4, '本部门及下级商户权限', 'OWN_AND_CHILD_MERCHANTS', 'dept_id IN (#{accessibleDeptIds})', '{"accessibleDeptIds": "可访问的部门ID列表"}', 70, 1, 1, '可以访问本部门及下级部门的商户'),
('MERCHANT', 5, '个人负责商户权限', 'PERSONAL_MERCHANTS', 'manager_id = #{currentUserId}', '{}', 60, 1, 1, '只能访问自己负责的商户'),

-- 合同权限规则
('CONTRACT', 1, '全部合同权限', 'ALL_CONTRACTS', '1=1', '{}', 100, 1, 1, '可以访问所有合同'),
('CONTRACT', 2, '自定义合同权限', 'CUSTOM_CONTRACTS', 'id IN (#{contractIds})', '{"contractIds": "逗号分隔的合同ID列表"}', 90, 1, 1, '只能访问指定合同'),
('CONTRACT', 3, '本部门合同权限', 'OWN_DEPT_CONTRACTS', 'dept_id = #{currentUserDeptId}', '{}', 80, 1, 1, '只能访问本部门的合同'),
('CONTRACT', 4, '本部门及下级合同权限', 'OWN_AND_CHILD_CONTRACTS', 'dept_id IN (#{accessibleDeptIds})', '{"accessibleDeptIds": "可访问的部门ID列表"}', 70, 1, 1, '可以访问本部门及下级部门的合同'),
('CONTRACT', 5, '个人负责合同权限', 'PERSONAL_CONTRACTS', 'manager_id = #{currentUserId}', '{}', 60, 1, 1, '只能访问自己负责的合同');

-- ----------------------------
-- 2. 初始化超级管理员权限矩阵（默认拥有全部权限）
-- ----------------------------
INSERT INTO sys_permission_matrix (
    subject_type, subject_id, resource_type, operation_type, permission_scope,
    description, status, create_by, create_time
) SELECT
    'ROLE',
    r.id,
    dict_item.dict_value,
    op.dict_value,
    1, -- 全部数据权限
    CONCAT('超级管理员对', dict_item.dict_label, op.dict_label, '的全部权限'),
    1,
    'system',
    NOW()
FROM sys_role r
CROSS JOIN sys_dict_item dict_item
CROSS JOIN sys_dict_item op
WHERE r.role_key = 'admin'
  AND dict_item.dict_type = 'permission_resource_type'
  AND op.dict_type = 'permission_operation_type';

-- ----------------------------
-- 3. 初始化默认角色权限矩阵（部门管理员、营运经理、财务经理等）
-- ----------------------------
-- 部门管理员权限（可以管理部门相关数据）
INSERT INTO sys_permission_matrix (
    subject_type, subject_id, resource_type, operation_type, permission_scope,
    description, status, create_by, create_time
) SELECT
    'ROLE',
    r.id,
    'DEPT',
    op.dict_value,
    3, -- 本部门数据权限
    CONCAT(r.role_name, '对部门', op.dict_label, '的本部门权限'),
    1,
    'system',
    NOW()
FROM sys_role r
CROSS JOIN sys_dict_item op
WHERE r.role_key IN ('dept_manager', 'operation_manager')
  AND op.dict_type = 'permission_operation_type'
  AND op.dict_value IN ('CREATE', 'READ', 'UPDATE');

-- 营运经理权限（可以管理资产和商户）
INSERT INTO sys_permission_matrix (
    subject_type, subject_id, resource_type, operation_type, permission_scope,
    description, status, create_by, create_time
) SELECT
    'ROLE',
    r.id,
    resource_type,
    op.dict_value,
    3, -- 本部门数据权限
    CONCAT(r.role_name, '对', dict_item.dict_label, op.dict_label, '的本部门权限'),
    1,
    'system',
    NOW()
FROM sys_role r
CROSS JOIN sys_dict_item dict_item
CROSS JOIN sys_dict_item op
WHERE r.role_key = 'operation_manager'
  AND dict_item.dict_type = 'permission_resource_type'
  AND dict_item.dict_value IN ('ASSET_BUILDING', 'ASSET_FLOOR', 'ASSET_SHOP', 'MERCHANT')
  AND op.dict_type = 'permission_operation_type'
  AND op.dict_value IN ('CREATE', 'READ', 'UPDATE', 'DELETE');

-- 财务经理权限（可以查看合同和缴费信息）
INSERT INTO sys_permission_matrix (
    subject_type, subject_id, resource_type, operation_type, permission_scope,
    description, status, create_by, create_time
) SELECT
    'ROLE',
    r.id,
    resource_type,
    op.dict_value,
    4, -- 本部门及下级数据权限
    CONCAT(r.role_name, '对', dict_item.dict_label, op.dict_label, '的本部门及下级权限'),
    1,
    'system',
    NOW()
FROM sys_role r
CROSS JOIN sys_dict_item dict_item
CROSS JOIN sys_dict_item op
WHERE r.role_key = 'finance_manager'
  AND dict_item.dict_type = 'permission_resource_type'
  AND dict_item.dict_value IN ('CONTRACT', 'PAYMENT')
  AND op.dict_type = 'permission_operation_type'
  AND op.dict_value IN ('READ', 'UPDATE');

-- ----------------------------
-- 4. 更新现有角色启用权限矩阵
-- ----------------------------
UPDATE sys_role SET
    permission_matrix_enabled = 1,
    multi_data_scope_config = JSON_OBJECT(
        'DEPT', JSON_OBJECT('enabled', true, 'default_scope', 3),
        'ASSET_BUILDING', JSON_OBJECT('enabled', true, 'default_scope', 3),
        'ASSET_FLOOR', JSON_OBJECT('enabled', true, 'default_scope', 3),
        'ASSET_SHOP', JSON_OBJECT('enabled', true, 'default_scope', 3),
        'MERCHANT', JSON_OBJECT('enabled', true, 'default_scope', 3),
        'CONTRACT', JSON_OBJECT('enabled', true, 'default_scope', 4),
        'PAYMENT', JSON_OBJECT('enabled', true, 'default_scope', 4)
    )
WHERE role_key IN ('admin', 'dept_manager', 'operation_manager', 'finance_manager');

-- ----------------------------
-- 5. 初始化示例用户资源权限（用于演示精细化权限）
-- ----------------------------
-- 假设用户ID为1的管理员拥有特定商户的权限
INSERT INTO sys_user_resource_permission (
    user_id, resource_type, resource_id, permission_type,
    grant_type, status, create_by, create_time, remark
) VALUES
(1, 'MERCHANT', 1, 'READ', 'SYSTEM', 1, 'system', NOW(), '系统管理员可以查看商户ID为1的信息'),
(1, 'MERCHANT', 1, 'UPDATE', 'SYSTEM', 1, 'system', NOW(), '系统管理员可以修改商户ID为1的信息'),
(1, 'ASSET_SHOP', 1, 'READ', 'SYSTEM', 1, 'system', NOW(), '系统管理员可以查看铺位ID为1的信息'),
(1, 'ASSET_SHOP', 1, 'UPDATE', 'SYSTEM', 1, 'system', NOW(), '系统管理员可以修改铺位ID为1的信息');

-- ----------------------------
-- 6. 验证初始化数据
-- ----------------------------
SELECT 'Permission matrix initialization completed!' as status;

-- 显示初始化统计信息
SELECT
    '权限矩阵配置' as item_type,
    COUNT(*) as count,
    '条记录' as unit
FROM sys_permission_matrix
UNION ALL
SELECT
    '资源权限规则' as item_type,
    COUNT(*) as count,
    '条记录' as unit
FROM sys_resource_scope_rule
UNION ALL
SELECT
    '用户资源权限' as item_type,
    COUNT(*) as count,
    '条记录' as unit
FROM sys_user_resource_permission
UNION ALL
SELECT
    '启用权限矩阵的角色' as item_type,
    COUNT(*) as count,
    '个角色' as unit
FROM sys_role
WHERE permission_matrix_enabled = 1;