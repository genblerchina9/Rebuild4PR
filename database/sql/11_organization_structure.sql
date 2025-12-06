USE mall_manage_system;

-- ----------------------------
-- 组织架构权限管控系统 - 表结构创建
-- ----------------------------

-- ----------------------------
-- 1. 组织架构表（替代原部门表）
-- ----------------------------
DROP TABLE IF EXISTS sys_organization;
CREATE TABLE sys_organization (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '组织ID',
    org_name VARCHAR(100) NOT NULL COMMENT '组织名称',
    org_code VARCHAR(50) NOT NULL COMMENT '组织编码',
    org_level INT NOT NULL COMMENT '组织层级：1总部 2门店/项目 3部门 4团队',
    parent_id BIGINT COMMENT '父组织ID',
    org_path VARCHAR(500) COMMENT '组织路径：1/1001/1001',
    sort_order INT DEFAULT 0 COMMENT '显示排序',
    leader VARCHAR(50) COMMENT '负责人',
    leader_phone VARCHAR(20) COMMENT '负责人电话',
    contact_phone VARCHAR(20) COMMENT '联系电话',
    address VARCHAR(200) COMMENT '地址',
    business_scope TEXT COMMENT '业务范围',
    status INT DEFAULT 1 COMMENT '状态：0停用 1正常',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark VARCHAR(500) COMMENT '备注',

    INDEX idx_parent_id (parent_id),
    INDEX idx_org_level (org_level),
    INDEX idx_org_code (org_code),
    INDEX idx_org_path (org_path),
    INDEX idx_status (status),
    UNIQUE KEY uk_org_code (org_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='组织架构表';

-- ----------------------------
-- 2. 用户登录组织选择表
-- ----------------------------
DROP TABLE IF EXISTS sys_user_login_org;
CREATE TABLE sys_user_login_org (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    org_id BIGINT NOT NULL COMMENT '可登录组织ID',
    is_default INT DEFAULT 0 COMMENT '是否默认登录组织：0否 1是',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_user_id (user_id),
    INDEX idx_org_id (org_id),
    UNIQUE KEY uk_user_org (user_id, org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录组织权限表';

-- ----------------------------
-- 3. 数据权限规则配置表
-- ----------------------------
DROP TABLE IF EXISTS sys_data_permission_rule;
CREATE TABLE sys_data_permission_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    rule_name VARCHAR(100) NOT NULL COMMENT '规则名称',
    control_object VARCHAR(50) NOT NULL COMMENT '控制对象：USER/DEPT/ASSET/MERCHANT/POS/PRICE/CONTRACT',
    org_level_control JSON COMMENT '组织层级权限配置',
    data_scope_type INT NOT NULL COMMENT '数据权限范围类型',
    scope_expression TEXT COMMENT '权限范围表达式',
    sql_condition TEXT COMMENT 'SQL条件语句',
    description VARCHAR(500) COMMENT '规则描述',
    status INT DEFAULT 1 COMMENT '状态：0停用 1正常',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_control_object (control_object),
    INDEX idx_data_scope_type (data_scope_type),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据权限规则配置表';

-- ----------------------------
-- 4. 角色数据权限关联表
-- ----------------------------
DROP TABLE IF EXISTS sys_role_data_permission;
CREATE TABLE sys_role_data_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'ID',
    role_id BIGINT NOT NULL COMMENT '角色ID',
    rule_id BIGINT NOT NULL COMMENT '权限规则ID',
    org_id BIGINT COMMENT '适用组织ID',
    custom_scope TEXT COMMENT '自定义权限范围(JSON格式)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_role_id (role_id),
    INDEX idx_rule_id (rule_id),
    INDEX idx_org_id (org_id),
    UNIQUE KEY uk_role_rule_org (role_id, rule_id, org_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色数据权限关联表';

-- ----------------------------
-- 5. 修改用户表增加组织架构字段
-- ----------------------------
-- 添加组织相关字段到用户表
ALTER TABLE sys_user
ADD COLUMN org_id BIGINT COMMENT '所属组织ID' AFTER dept_id,
ADD COLUMN org_path VARCHAR(500) COMMENT '用户组织路径' AFTER org_id,
ADD COLUMN org_level INT COMMENT '用户组织层级' AFTER org_path;

-- 添加索引
ALTER TABLE sys_user
ADD INDEX idx_org_id (org_id),
ADD INDEX idx_org_level (org_level);

-- ----------------------------
-- 6. 修改菜单表增加组织层级控制
-- ----------------------------
ALTER TABLE sys_menu
ADD COLUMN org_level_control JSON COMMENT '组织层级权限控制' AFTER perms,
ADD COLUMN data_scope_rule_id BIGINT COMMENT '数据权限规则ID' AFTER org_level_control;

-- ----------------------------
-- 7. 创建数据字典 - 组织层级
-- ----------------------------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(10, '组织层级', 'sys_org_level', 1, 'system', NOW());

INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(10, 1, '总部', '1', 'primary', 'primary', 0, 1, 'system', NOW()),
(10, 2, '门店/项目', '2', 'success', 'success', 0, 1, 'system', NOW()),
(10, 3, '部门', '3', 'warning', 'warning', 0, 1, 'system', NOW()),
(10, 4, '团队', '4', 'info', 'info', 0, 1, 'system', NOW());

-- ----------------------------
-- 8. 创建数据字典 - 数据权限范围
-- ----------------------------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(11, '数据权限范围', 'sys_data_scope', 1, 'system', NOW());

INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
-- 总部级权限
(11, 1, '总部全部数据', '1', 'primary', 'primary', 0, 1, 'system', NOW()),
(11, 2, '总部所有门店数据', '2', 'primary', 'primary', 0, 1, 'system', NOW()),
-- 门店级权限
(11, 10, '门店全部数据', '10', 'success', 'success', 0, 1, 'system', NOW()),
(11, 11, '门店所有部门数据', '11', 'success', 'success', 0, 1, 'system', NOW()),
(11, 12, '本门店数据', '12', 'success', 'success', 0, 1, 'system', NOW()),
-- 部门级权限
(11, 20, '部门全部数据', '20', 'warning', 'warning', 0, 1, 'system', NOW()),
(11, 21, '本部门数据', '21', 'warning', 'warning', 0, 1, 'system', NOW()),
(11, 22, '本部门及下级部门', '22', 'warning', 'warning', 0, 1, 'system', NOW()),
-- 个人级权限
(11, 30, '个人数据', '30', 'info', 'info', 0, 1, 'system', NOW());

-- ----------------------------
-- 9. 创建数据字典 - 权限控制对象
-- ----------------------------
INSERT IGNORE INTO sys_dict (id, dict_name, dict_type, status, create_by, create_time) VALUES
(12, '权限控制对象', 'sys_control_object', 1, 'system', NOW());

INSERT IGNORE INTO sys_dict_item (dict_id, dict_sort, dict_label, dict_value, css_class, list_class, is_default, status, create_by, create_time) VALUES
(12, 1, '用户', 'USER', 'primary', 'primary', 0, 1, 'system', NOW()),
(12, 2, '组织架构', 'ORG', 'success', 'success', 0, 1, 'system', NOW()),
(12, 3, '资产', 'ASSET', 'warning', 'warning', 0, 1, 'system', NOW()),
(12, 4, '商户', 'MERCHANT', 'danger', 'danger', 0, 1, 'system', NOW()),
(12, 5, 'POS机', 'POS', 'info', 'info', 0, 1, 'system', NOW()),
(12, 6, '价格', 'PRICE', 'primary', 'primary', 0, 1, 'system', NOW()),
(12, 7, '合同', 'CONTRACT', 'success', 'success', 0, 1, 'system', NOW());

COMMIT;

-- ----------------------------
-- 表结构创建完成验证
-- ----------------------------
SELECT '=== 组织架构相关表创建完成 ===' as info;

SHOW TABLES LIKE 'sys_organization';
SHOW TABLES LIKE 'sys_user_login_org';
SHOW TABLES LIKE 'sys_data_permission_rule';
SHOW TABLES LIKE 'sys_role_data_permission';

DESC sys_organization;
DESC sys_user_login_org;
DESC sys_data_permission_rule;
DESC sys_role_data_permission;

-- 检查用户表字段是否添加成功
DESC sys_user;

-- 检查菜单表字段是否添加成功
DESC sys_menu;

-- 检查数据字典是否创建成功
SELECT * FROM sys_dict WHERE dict_type IN ('sys_org_level', 'sys_data_scope', 'sys_control_object');

SELECT '=== 组织架构表结构创建成功 ===' as info;