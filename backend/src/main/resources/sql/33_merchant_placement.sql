-- =====================================================
-- 33_merchant_placement.sql
-- 品牌落位表
-- =====================================================

USE mall_manage_system;

-- 创建品牌落位表
CREATE TABLE IF NOT EXISTS merchant_placement (
    id BIGINT NOT NULL COMMENT '落位ID',
    placement_no VARCHAR(32) DEFAULT NULL COMMENT '落位编号',
    shop_id BIGINT NOT NULL COMMENT '铺位ID',
    brand_id BIGINT NOT NULL COMMENT '品牌ID',
    merchant_id BIGINT DEFAULT NULL COMMENT '商户ID（可选）',
    business_type_id BIGINT NOT NULL COMMENT '落位业态ID',
    placement_type VARCHAR(20) NOT NULL DEFAULT 'PRIMARY' COMMENT '落位类型：PRIMARY首选 SECONDARY次选 ALTERNATIVE备选',
    priority INT DEFAULT 0 COMMENT '优先级',
    proposed_rent DECIMAL(12,2) DEFAULT NULL COMMENT '拟议租金',
    rent_calculation VARCHAR(20) DEFAULT 'FIXED' COMMENT '计租方式',
    commission_rate DECIMAL(5,2) DEFAULT NULL COMMENT '扣点比例',
    guaranteed_amount DECIMAL(12,2) DEFAULT NULL COMMENT '保底金额',
    intention_id BIGINT DEFAULT NULL COMMENT '关联意向ID',
    status VARCHAR(20) NOT NULL DEFAULT 'PLACED' COMMENT '状态：PLACED已落位 CONVERTED已转意向 CANCELLED已取消',
    remark TEXT COMMENT '备注',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '删除标志：0未删除 1已删除',
    create_by VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT NULL COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_shop_id (shop_id),
    KEY idx_brand_id (brand_id),
    KEY idx_business_type_id (business_type_id),
    KEY idx_shop_type_status (shop_id, placement_type, status),
    KEY idx_intention_id (intention_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='品牌落位表';

-- 插入菜单数据（品牌落位菜单ID从2130开始）
-- 先查询招商管理的ID
SET @merchant_parent_id = (SELECT id FROM sys_menu WHERE menu_name = '招商管理' AND parent_id = 0 LIMIT 1);

-- 插入品牌落位主菜单
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark)
VALUES (2130, '品牌落位', @merchant_parent_id, 50, 'placement', 'merchant/placement/index', 1, 0, 'C', 1, 1, 'merchant:placement:list', 'layout-grid', 'admin', NOW(), '', NOW(), '品牌落位管理菜单');

-- 插入按钮权限
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, update_by, update_time, remark) VALUES
(2131, '查询品牌落位', 2130, 1, '', '', 1, 0, 'F', 1, 1, 'merchant:placement:query', '', 'admin', NOW(), '', NOW(), ''),
(2132, '新增品牌落位', 2130, 2, '', '', 1, 0, 'F', 1, 1, 'merchant:placement:add', '', 'admin', NOW(), '', NOW(), ''),
(2133, '修改品牌落位', 2130, 3, '', '', 1, 0, 'F', 1, 1, 'merchant:placement:edit', '', 'admin', NOW(), '', NOW(), ''),
(2134, '删除品牌落位', 2130, 4, '', '', 1, 0, 'F', 1, 1, 'merchant:placement:delete', '', 'admin', NOW(), '', NOW(), ''),
(2135, '审批品牌落位', 2130, 5, '', '', 1, 0, 'F', 1, 1, 'merchant:placement:approve', '', 'admin', NOW(), '', NOW(), ''),
(2136, '导出品牌落位', 2130, 6, '', '', 1, 0, 'F', 1, 1, 'merchant:placement:export', '', 'admin', NOW(), '', NOW(), '');

-- 为超级管理员角色关联菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(1, 2130), (1, 2131), (1, 2132), (1, 2133), (1, 2134), (1, 2135), (1, 2136);
