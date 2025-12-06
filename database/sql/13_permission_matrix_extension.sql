USE mall_manage_system;

-- ----------------------------
-- 矩阵式数据权限系统扩展 - 表结构创建
-- ----------------------------

-- ----------------------------
-- 1. 权限矩阵核心表
-- ----------------------------
DROP TABLE IF EXISTS sys_permission_matrix;
CREATE TABLE sys_permission_matrix (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '权限矩阵ID',
    subject_type VARCHAR(20) NOT NULL COMMENT '主体类型：USER用户/ROLE角色',
    subject_id BIGINT NOT NULL COMMENT '主体ID：用户ID或角色ID',
    resource_type VARCHAR(50) NOT NULL COMMENT '资源类型：DEPT/ASSET/MERCHANT/CONTRACT等',
    operation_type VARCHAR(20) NOT NULL COMMENT '操作类型：CREATE/READ/UPDATE/DELETE/EXPORT等',
    permission_scope INT NOT NULL COMMENT '权限范围：1全部数据 2自定义数据 3本部门数据 4本部门及以下 5个人数据',
    custom_scope_config JSON COMMENT '自定义权限范围配置',
    description VARCHAR(500) COMMENT '权限描述',
    status TINYINT DEFAULT 1 COMMENT '状态：0停用 1正常',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',

    -- 索引
    INDEX idx_subject (subject_type, subject_id),
    INDEX idx_resource_type (resource_type),
    INDEX idx_operation_type (operation_type),
    INDEX idx_permission_scope (permission_scope),
    INDEX idx_status (status),
    UNIQUE KEY uk_permission_matrix (subject_type, subject_id, resource_type, operation_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限矩阵核心表';

-- ----------------------------
-- 2. 资源权限范围规则表（扩展现有sys_data_permission_rule的使用）
-- ----------------------------
DROP TABLE IF EXISTS sys_resource_scope_rule;
CREATE TABLE sys_resource_scope_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '规则ID',
    resource_type VARCHAR(50) NOT NULL COMMENT '资源类型',
    scope_type INT NOT NULL COMMENT '权限范围类型',
    rule_name VARCHAR(100) NOT NULL COMMENT '规则名称',
    scope_expression TEXT COMMENT '权限范围表达式',
    sql_condition_template TEXT COMMENT 'SQL条件模板（支持参数替换）',
    condition_params JSON COMMENT '条件参数配置',
    priority INT DEFAULT 0 COMMENT '优先级（数字越大优先级越高）',
    is_system_rule TINYINT DEFAULT 0 COMMENT '是否系统规则：0否 1是',
    status TINYINT DEFAULT 1 COMMENT '状态：0停用 1正常',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    description VARCHAR(500) COMMENT '规则描述',

    -- 索引
    INDEX idx_resource_type (resource_type),
    INDEX idx_scope_type (scope_type),
    INDEX idx_priority (priority),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资源权限范围规则表';

-- ----------------------------
-- 3. 用户资源权限关联表（支持精细化个人权限）
-- ----------------------------
DROP TABLE IF EXISTS sys_user_resource_permission;
CREATE TABLE sys_user_resource_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    resource_type VARCHAR(50) NOT NULL COMMENT '资源类型',
    resource_id BIGINT NOT NULL COMMENT '资源ID',
    permission_type VARCHAR(20) NOT NULL COMMENT '权限类型：READ/WRITE/DELETE/EXPORT等',
    grant_type VARCHAR(20) DEFAULT 'MANUAL' COMMENT '授权类型：SYSTEM系统/AUTO自动/MANUAL手动',
    grantor_id BIGINT COMMENT '授权人ID',
    grant_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    expire_time DATETIME COMMENT '过期时间（NULL表示永不过期）',
    status TINYINT DEFAULT 1 COMMENT '状态：0停用 1正常',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',

    -- 索引
    INDEX idx_user_id (user_id),
    INDEX idx_resource (resource_type, resource_id),
    INDEX idx_permission_type (permission_type),
    INDEX idx_grantor_id (grantor_id),
    INDEX idx_expire_time (expire_time),
    INDEX idx_status (status),
    UNIQUE KEY uk_user_resource_permission (user_id, resource_type, resource_id, permission_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户资源权限关联表';

-- ----------------------------
-- 4. 角色资源权限关联表（支持角色级别的精细权限）
-- ----------------------------
DROP TABLE IF EXISTS sys_role_resource_permission;
CREATE TABLE sys_role_resource_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    resource_type VARCHAR(50) NOT NULL COMMENT '资源类型',
    resource_id BIGINT NOT NULL COMMENT '资源ID',
    permission_type VARCHAR(20) NOT NULL COMMENT '权限类型：READ/WRITE/DELETE/EXPORT等',
    permission_scope INT DEFAULT 3 COMMENT '权限范围：1全部 2自定义 3本部门 4本部门及以下 5个人',
    custom_scope_config JSON COMMENT '自定义权限范围配置',
    status TINYINT DEFAULT 1 COMMENT '状态：0停用 1正常',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',

    -- 索引
    INDEX idx_role_id (role_id),
    INDEX idx_resource (resource_type, resource_id),
    INDEX idx_permission_type (permission_type),
    INDEX idx_permission_scope (permission_scope),
    INDEX idx_status (status),
    UNIQUE KEY uk_role_resource_permission (role_id, resource_type, resource_id, permission_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色资源权限关联表';

-- ----------------------------
-- 5. 扩展角色表，支持多数据权限配置
-- ----------------------------
ALTER TABLE sys_role
ADD COLUMN multi_data_scope_config JSON COMMENT '多数据权限配置' AFTER data_scope,
ADD COLUMN permission_matrix_enabled TINYINT DEFAULT 0 COMMENT '是否启用权限矩阵：0否 1是' AFTER multi_data_scope_config;

-- ----------------------------
-- 6. 扩展用户表，支持个性化权限配置
-- ----------------------------
ALTER TABLE sys_user
ADD COLUMN permission_matrix_enabled TINYINT DEFAULT 0 COMMENT '是否启用权限矩阵：0否 1是' AFTER org_level,
ADD COLUMN custom_permission_config JSON COMMENT '个性化权限配置' AFTER permission_matrix_enabled;

-- ----------------------------
-- 7. 创建数据字典 - 资源类型
-- ----------------------------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(20, '资源类型', 'permission_resource_type', 1, 'system', NOW());

INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(20, 1, '部门', 'DEPT', 'primary', 'primary', 0, 1, 'system', NOW()),
(20, 2, '用户', 'USER', 'primary', 'primary', 0, 1, 'system', NOW()),
(20, 3, '角色', 'ROLE', 'primary', 'primary', 0, 1, 'system', NOW()),
(20, 4, '菜单', 'MENU', 'success', 'success', 0, 1, 'system', NOW()),
(20, 5, '资产-建筑', 'ASSET_BUILDING', 'info', 'info', 0, 1, 'system', NOW()),
(20, 6, '资产-楼层', 'ASSET_FLOOR', 'info', 'info', 0, 1, 'system', NOW()),
(20, 7, '资产-铺位', 'ASSET_SHOP', 'info', 'info', 0, 1, 'system', NOW()),
(20, 8, '资产-广告位', 'ASSET_ADVERTISING', 'info', 'info', 0, 1, 'system', NOW()),
(20, 9, '商户', 'MERCHANT', 'warning', 'warning', 0, 1, 'system', NOW()),
(20, 10, '合同', 'CONTRACT', 'warning', 'warning', 0, 1, 'system', NOW'),
(20, 11, '缴费', 'PAYMENT', 'danger', 'danger', 0, 1, 'system', NOW()),
(20, 12, '报表', 'REPORT', 'danger', 'danger', 0, 1, 'system', NOW());

-- ----------------------------
-- 8. 创建数据字典 - 操作类型
-- ----------------------------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(21, '操作类型', 'permission_operation_type', 1, 'system', NOW());

INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(21, 1, '创建', 'CREATE', 'primary', 'primary', 0, 1, 'system', NOW()),
(21, 2, '查询', 'READ', 'success', 'success', 0, 1, 'system', NOW()),
(21, 3, '更新', 'UPDATE', 'warning', 'warning', 0, 1, 'system', NOW()),
(21, 4, '删除', 'DELETE', 'danger', 'danger', 0, 1, 'system', NOW()),
(21, 5, '导出', 'EXPORT', 'info', 'info', 0, 1, 'system', NOW()),
(21, 6, '导入', 'IMPORT', 'info', 'info', 0, 1, 'system', NOW()),
(21, 7, '审核', 'APPROVE', 'warning', 'warning', 0, 1, 'system', NOW()),
(21, 8, '驳回', 'REJECT', 'danger', 'danger', 0, 1, 'system', NOW());

-- ----------------------------
-- 9. 创建数据字典 - 权限范围（扩展原有数据权限范围）
-- ----------------------------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(22, '权限范围', 'permission_scope', 1, 'system', NOW());

INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(22, 1, '全部数据权限', '1', 'primary', 'primary', 0, 1, 'system', NOW()),
(22, 2, '自定义数据权限', '2', 'success', 'success', 0, 1, 'system', NOW()),
(22, 3, '本部门数据权限', '3', 'warning', 'warning', 0, 1, 'system', NOW()),
(22, 4, '本部门及以下数据权限', '4', 'warning', 'warning', 0, 1, 'system', NOW()),
(22, 5, '个人数据权限', '5', 'info', 'info', 0, 1, 'system', NOW());

-- ----------------------------
-- 10. 创建视图 - 用户权限矩阵视图
-- ----------------------------
CREATE OR REPLACE VIEW v_user_permission_matrix AS
SELECT
    u.id as user_id,
    u.username,
    u.realname,
    pm.resource_type,
    pm.operation_type,
    pm.permission_scope,
    pm.custom_scope_config,
    pm.description,
    pm.status as permission_status,
    r.role_name,
    r.data_scope as role_data_scope
FROM sys_user u
LEFT JOIN sys_user_role ur ON u.id = ur.user_id
LEFT JOIN sys_role r ON ur.role_id = r.id
LEFT JOIN sys_permission_matrix pm ON (
    pm.subject_type = 'USER' AND pm.subject_id = u.id
    OR (pm.subject_type = 'ROLE' AND pm.subject_id = r.id)
)
WHERE u.deleted = 0 AND r.deleted = 0 AND (pm.id IS NOT NULL OR r.id IS NOT NULL);

-- ----------------------------
-- 11. 创建视图 - 角色权限矩阵视图
-- ----------------------------
CREATE OR REPLACE VIEW v_role_permission_matrix AS
SELECT
    r.id as role_id,
    r.role_name,
    r.role_key,
    pm.resource_type,
    pm.operation_type,
    pm.permission_scope,
    pm.custom_scope_config,
    pm.description,
    pm.status as permission_status
FROM sys_role r
LEFT JOIN sys_permission_matrix pm ON (
    pm.subject_type = 'ROLE' AND pm.subject_id = r.id
)
WHERE r.deleted = 0;

-- 表创建完成提示
SELECT 'Matrix permission system tables created successfully!' as status;