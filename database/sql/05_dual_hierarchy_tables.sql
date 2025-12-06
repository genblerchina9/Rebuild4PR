USE mall_manage_system;

-- ----------------------------
-- 双层级管理相关表
-- ----------------------------

-- 资源管辖关系表（核心交叉表）
DROP TABLE IF EXISTS `resource_department_manager`;
CREATE TABLE `resource_department_manager` (
    `id` bigint NOT NULL COMMENT '关系ID',
    `resource_type` varchar(20) NOT NULL COMMENT '资源类型（BUILDING、FLOOR、SHOP、ADVERTISING、SHARED_SPACE、PARKING、WAREHOUSE）',
    `resource_id` bigint NOT NULL COMMENT '资源ID',
    `department_id` bigint NOT NULL COMMENT '管辖部门ID',
    `manage_type` varchar(20) DEFAULT 'FULL' COMMENT '管理类型（FULL全部管理 PARTIAL部分管理 SUPERVISE监督）',
    `permission_scope` varchar(100) DEFAULT NULL COMMENT '权限范围描述',
    `start_time` datetime DEFAULT NULL COMMENT '管辖开始时间',
    `end_time` datetime DEFAULT NULL COMMENT '管辖结束时间',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `deleted` tinyint DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_resource_department` (`resource_type`, `resource_id`, `department_id`),
    KEY `idx_department_id` (`department_id`),
    KEY `idx_resource` (`resource_type`, `resource_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源管辖关系表';

-- 用户资源操作权限表
DROP TABLE IF EXISTS `user_resource_permission`;
CREATE TABLE `user_resource_permission` (
    `id` bigint NOT NULL COMMENT '权限ID',
    `user_id` bigint NOT NULL COMMENT '用户ID',
    `resource_type` varchar(20) NOT NULL COMMENT '资源类型',
    `resource_id` bigint NOT NULL COMMENT '资源ID',
    `permission_type` varchar(20) NOT NULL COMMENT '权限类型（VIEW查看 EDIT编辑 DELETE删除 ASSIGN分配 APPROVE审批 RENT租赁）',
    `granted_by` bigint NOT NULL COMMENT '授权人ID',
    `granted_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
    `status` tinyint DEFAULT 1 COMMENT '状态：0停用 1正常',
    `remark` varchar(500) DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_resource_permission` (`user_id`, `resource_type`, `resource_id`, `permission_type`),
    KEY `idx_resource_permission` (`resource_type`, `resource_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户资源操作权限表';

-- 扩展部门表支持项目/门店角色
ALTER TABLE `sys_dept`
ADD COLUMN `dept_category` varchar(20) DEFAULT 'NORMAL' COMMENT '部门类型（HEADQUARTERS总部 PROJECT项目 STORE门店 NORMAL普通部门）' AFTER `email`,
ADD COLUMN `org_id` bigint DEFAULT NULL COMMENT '关联的组织ID（如果是项目/门店类型）' AFTER `dept_category`;

-- 为资产表添加管辖部门关联字段（可选，用于主要管辖部门）
ALTER TABLE `asset_building`
ADD COLUMN `primary_dept_id` bigint DEFAULT NULL COMMENT '主要管辖部门ID' AFTER `remark`,
ADD KEY `idx_primary_dept_id` (`primary_dept_id`);

ALTER TABLE `asset_floor`
ADD COLUMN `primary_dept_id` bigint DEFAULT NULL COMMENT '主要管辖部门ID' AFTER `remark`,
ADD KEY `idx_primary_dept_id` (`primary_dept_id`);

ALTER TABLE `asset_shop`
ADD COLUMN `primary_dept_id` bigint DEFAULT NULL COMMENT '主要管辖部门ID' AFTER `remark`,
ADD KEY `idx_primary_dept_id` (`primary_dept_id`);

ALTER TABLE `asset_advertising`
ADD COLUMN `primary_dept_id` bigint DEFAULT NULL COMMENT '主要管辖部门ID' AFTER `remark`,
ADD KEY `idx_primary_dept_id` (`primary_dept_id`);

ALTER TABLE `asset_shared_space`
ADD COLUMN `primary_dept_id` bigint DEFAULT NULL COMMENT '主要管辖部门ID' AFTER `remark`,
ADD KEY `idx_primary_dept_id` (`primary_dept_id`);

-- 初始化数据：更新现有部门为总部类型
UPDATE `sys_dept` SET `dept_category` = 'HEADQUARTERS' WHERE `parent_id` = 0;

-- 初始化数据：为总部添加默认的资源管辖关系（示例数据）
INSERT INTO `resource_department_manager`
(`id`, `resource_type`, `resource_id`, `department_id`, `manage_type`, `permission_scope`, `create_by`)
SELECT
    FLOOR(RAND() * 1000000) + 1 as id,
    'BUILDING' as resource_type,
    id as resource_id,
    1 as department_id,  -- 假设ID为1的部门是总部
    'FULL' as manage_type,
    '总部管辖所有建筑物' as permission_scope,
    'system' as create_by
FROM `asset_building`;

-- 插入用户资源权限示例数据（管理员拥有所有权限）
INSERT INTO `user_resource_permission`
(`id`, `user_id`, `resource_type`, `resource_id`, `permission_type`, `granted_by`, `remark`)
SELECT
    FLOOR(RAND() * 1000000) + 1 as id,
    1 as user_id,  -- 假设ID为1的用户是管理员
    'BUILDING' as resource_type,
    id as resource_id,
    'VIEW' as permission_type,
    1 as granted_by,
    '管理员默认查看权限' as remark
FROM `asset_building`;

-- 添加索引优化查询性能
CREATE INDEX `idx_dept_category` ON `sys_dept` (`dept_category`);
CREATE INDEX `idx_resource_dept_status` ON `resource_department_manager` (`department_id`, `status`, `resource_type`);
CREATE INDEX `idx_user_resource_status` ON `user_resource_permission` (`user_id`, `status`, `permission_type`);