USE mall_manage_system;

-- ============================================================
-- 1. 拆分单主表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_split_order` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_no` varchar(30) NOT NULL COMMENT '单据编号 CF-yyyyMMdd-XXX',
    `source_asset_type` varchar(20) NOT NULL COMMENT '资产类型 SHOP/SHARED_SPACE/WAREHOUSE',
    `source_asset_id` bigint NOT NULL COMMENT '被拆分的原资产ID',
    `source_snapshot` text COMMENT '原资产快照JSON',
    `split_count` int NOT NULL DEFAULT 2 COMMENT '拆分数量',
    `split_method` varchar(20) NOT NULL DEFAULT 'FORM' COMMENT '拆分方式 VISUAL/FORM',
    `effective_date` date NOT NULL COMMENT '生效日期',
    `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PENDING/APPROVED/EFFECTIVE/CANCELLED',
    `reason` varchar(500) DEFAULT NULL COMMENT '拆分原因',
    `building_id` bigint NOT NULL COMMENT '建筑ID',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `approved_by` varchar(64) DEFAULT NULL COMMENT '审核人',
    `approved_time` datetime DEFAULT NULL COMMENT '审核时间',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `primary_dept_id` bigint DEFAULT NULL COMMENT '组织ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_source_asset` (`source_asset_type`, `source_asset_id`),
    KEY `idx_status` (`status`),
    KEY `idx_floor` (`floor_id`),
    KEY `idx_effective_date` (`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产拆分单';

-- ============================================================
-- 2. 拆分明细表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_split_order_item` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_id` bigint NOT NULL COMMENT '拆分单ID',
    `new_code` varchar(30) NOT NULL COMMENT '新资产编码',
    `new_name` varchar(100) DEFAULT NULL COMMENT '新资产名称',
    `new_area` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '新面积',
    `new_rentable_area` decimal(10,2) DEFAULT 0.00 COMMENT '新可租面积',
    `new_position` text COMMENT '新画布位置JSON',
    `created_asset_id` bigint DEFAULT NULL COMMENT '生效后创建的实际资产ID',
    `sort_order` int DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产拆分明细';

-- ============================================================
-- 3. 合并单主表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_merge_order` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_no` varchar(30) NOT NULL COMMENT '单据编号 HB-yyyyMMdd-XXX',
    `source_asset_type` varchar(20) NOT NULL COMMENT '资产类型 SHOP/SHARED_SPACE/WAREHOUSE',
    `source_count` int NOT NULL DEFAULT 2 COMMENT '合并数量',
    `is_adjacent` tinyint NOT NULL DEFAULT 1 COMMENT '是否相邻 1是/0否',
    `target_code` varchar(30) NOT NULL COMMENT '合并后新编码',
    `target_name` varchar(100) DEFAULT NULL COMMENT '合并后新名称',
    `target_area` decimal(10,2) NOT NULL DEFAULT 0.00 COMMENT '合并后总面积',
    `target_position` text COMMENT '合并后位置JSON',
    `created_asset_id` bigint DEFAULT NULL COMMENT '生效后创建的实际资产ID',
    `effective_date` date NOT NULL COMMENT '生效日期',
    `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PENDING/APPROVED/EFFECTIVE/CANCELLED',
    `reason` varchar(500) DEFAULT NULL COMMENT '合并原因',
    `building_id` bigint NOT NULL COMMENT '建筑ID',
    `floor_id` bigint NOT NULL COMMENT '楼层ID',
    `approved_by` varchar(64) DEFAULT NULL COMMENT '审核人',
    `approved_time` datetime DEFAULT NULL COMMENT '审核时间',
    `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
    `update_time` datetime DEFAULT NULL COMMENT '更新时间',
    `primary_dept_id` bigint DEFAULT NULL COMMENT '组织ID',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_status` (`status`),
    KEY `idx_floor` (`floor_id`),
    KEY `idx_effective_date` (`effective_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产合并单';

-- ============================================================
-- 4. 合并明细表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_merge_order_item` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `order_id` bigint NOT NULL COMMENT '合并单ID',
    `source_asset_id` bigint NOT NULL COMMENT '被合并的资产ID',
    `source_snapshot` text COMMENT '源资产快照JSON',
    `sort_order` int DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_source_asset` (`source_asset_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产合并明细';

-- ============================================================
-- 5. 资产溯源表
-- ============================================================
CREATE TABLE IF NOT EXISTS `asset_lineage` (
    `id` bigint NOT NULL COMMENT '主键ID',
    `asset_type` varchar(20) NOT NULL COMMENT '资产类型',
    `parent_asset_id` bigint NOT NULL COMMENT '父资产ID',
    `child_asset_id` bigint NOT NULL COMMENT '子资产ID',
    `change_type` varchar(10) NOT NULL COMMENT 'SPLIT/MERGE',
    `order_id` bigint NOT NULL COMMENT '关联单据ID',
    `effective_date` date NOT NULL COMMENT '生效日期',
    `create_time` datetime DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_parent` (`asset_type`, `parent_asset_id`),
    KEY `idx_child` (`asset_type`, `child_asset_id`),
    KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资产溯源';

-- ============================================================
-- 6. 菜单权限（按钮级）
-- ============================================================
SET @asset_parent_id = (SELECT id FROM sys_menu WHERE path = 'asset' AND menu_type = 'M' LIMIT 1);

-- 拆分合并权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(1460, '资产拆分新增', @asset_parent_id, 20, '', NULL, 'F', 1, 1, 'asset:split:add', '#', 'admin', NOW()),
(1461, '资产拆分编辑', @asset_parent_id, 21, '', NULL, 'F', 1, 1, 'asset:split:edit', '#', 'admin', NOW()),
(1462, '资产拆分删除', @asset_parent_id, 22, '', NULL, 'F', 1, 1, 'asset:split:delete', '#', 'admin', NOW()),
(1463, '资产拆分审核', @asset_parent_id, 23, '', NULL, 'F', 1, 1, 'asset:split:approve', '#', 'admin', NOW()),
(1464, '资产合并新增', @asset_parent_id, 24, '', NULL, 'F', 1, 1, 'asset:merge:add', '#', 'admin', NOW()),
(1465, '资产合并编辑', @asset_parent_id, 25, '', NULL, 'F', 1, 1, 'asset:merge:edit', '#', 'admin', NOW()),
(1466, '资产合并删除', @asset_parent_id, 26, '', NULL, 'F', 1, 1, 'asset:merge:delete', '#', 'admin', NOW()),
(1467, '资产合并审核', @asset_parent_id, 27, '', NULL, 'F', 1, 1, 'asset:merge:approve', '#', 'admin', NOW()),
(1468, '资产溯源查看', @asset_parent_id, 28, '', NULL, 'F', 1, 1, 'asset:lineage:view', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
    menu_name = VALUES(menu_name),
    perms = VALUES(perms),
    visible = 1,
    status = 1,
    update_time = NOW();

-- ============================================================
-- 7. 通知模板
-- ============================================================
INSERT INTO sys_notification_template
    (template_key, template_name, type, title_pattern, content_pattern, link_pattern,
     recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
('ASSET_SPLIT_SUBMITTED', '资产拆分提交', 'APPROVAL', '资产拆分单待审核 - {bizNo}', '拆分单 {bizNo} 已提交，请审核', '/asset/overview', 'admin,operation_manager', 0, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_SPLIT_APPROVED', '资产拆分通过', 'BUSINESS', '资产拆分单已通过 - {bizNo}', '拆分单 {bizNo} 审核通过，等待生效', '/asset/overview', 'operation_manager', 1, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_SPLIT_REJECTED', '资产拆分驳回', 'APPROVAL', '资产拆分单已驳回 - {bizNo}', '拆分单 {bizNo} 已被驳回，请修改后重新提交', '/asset/overview', '', 1, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_SPLIT_EFFECTIVE', '资产拆分生效', 'SYSTEM', '资产拆分单已生效 - {bizNo}', '拆分单 {bizNo} 已自动生效执行', '/asset/overview', 'operation_manager', 1, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_SUBMITTED', '资产合并提交', 'APPROVAL', '资产合并单待审核 - {bizNo}', '合并单 {bizNo} 已提交，请审核', '/asset/overview', 'admin,operation_manager', 0, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_APPROVED', '资产合并通过', 'BUSINESS', '资产合并单已通过 - {bizNo}', '合并单 {bizNo} 审核通过，等待生效', '/asset/overview', 'operation_manager', 1, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_REJECTED', '资产合并驳回', 'APPROVAL', '资产合并单已驳回 - {bizNo}', '合并单 {bizNo} 已被驳回，请修改后重新提交', '/asset/overview', '', 1, 'NORMAL', 'ASSET', 'IN_APP', 1),
('ASSET_MERGE_EFFECTIVE', '资产合并生效', 'SYSTEM', '资产合并单已生效 - {bizNo}', '合并单 {bizNo} 已自动生效执行', '/asset/overview', 'operation_manager', 1, 'NORMAL', 'ASSET', 'IN_APP', 1)
ON DUPLICATE KEY UPDATE
    title_pattern = VALUES(title_pattern),
    content_pattern = VALUES(content_pattern),
    status = 1;

-- ============================================================
-- 8. 给 admin 角色授权新增菜单
-- ============================================================
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.id, m.id
FROM sys_role r, sys_menu m
WHERE r.role_key = 'admin'
AND m.id IN (1460, 1461, 1462, 1463, 1464, 1465, 1466, 1467, 1468);
