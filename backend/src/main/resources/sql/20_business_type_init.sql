USE mall_manage_system;

-- ----------------------------
-- 业态分类基础表
-- 支持可配置的多级树形结构
-- ----------------------------

DROP TABLE IF EXISTS base_business_type;
CREATE TABLE base_business_type (
    id BIGINT NOT NULL COMMENT '业态类型ID',
    type_name VARCHAR(100) NOT NULL COMMENT '业态类型名称',
    type_code VARCHAR(50) NOT NULL COMMENT '业态类型编码',
    parent_id BIGINT DEFAULT NULL COMMENT '父类型ID（0表示顶级）',
    level INT DEFAULT 1 COMMENT '层级（1=一级分类，2=二级分类...）',
    icon VARCHAR(100) DEFAULT NULL COMMENT '图标',
    color VARCHAR(20) DEFAULT NULL COMMENT '颜色（用于工作台图层显示）',
    description TEXT DEFAULT NULL COMMENT '描述',
    sort_order INT DEFAULT 0 COMMENT '显示顺序',
    status TINYINT DEFAULT 1 COMMENT '状态（0停用 1正常）',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志（0未删除 1已删除）',
    create_by VARCHAR(64) DEFAULT NULL COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) DEFAULT NULL COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark TEXT DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_type_code (type_code),
    KEY idx_parent_id (parent_id),
    KEY idx_status (status),
    KEY idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业态类型基础表';

-- ----------------------------
-- 初始化业态分类数据（示例数据，可按需修改）
-- ----------------------------

-- 一级分类
INSERT INTO base_business_type (id, type_name, type_code, parent_id, level, icon, color, sort_order, status, create_by, create_time) VALUES
(1, '零售', 'RETAIL', 0, 1, 'ShoppingBag', '#409EFF', 1, 1, 'system', NOW()),
(2, '餐饮', 'FOOD', 0, 1, 'UtensilsCrossed', '#E6A23C', 2, 1, 'system', NOW()),
(3, '娱乐', 'ENTERTAINMENT', 0, 1, 'Gamepad2', '#9B59B6', 3, 1, 'system', NOW()),
(4, '服务', 'SERVICE', 0, 1, 'Headphones', '#67C23A', 4, 1, 'system', NOW()),
(5, '配套', 'SUPPORT', 0, 1, 'Wrench', '#909399', 5, 1, 'system', NOW());

-- 二级分类（零售）
INSERT INTO base_business_type (id, type_name, type_code, parent_id, level, icon, color, sort_order, status, create_by, create_time) VALUES
(101, '服装服饰', 'RETAIL_CLOTHING', 1, 2, 'Shirt', '#409EFF', 1, 1, 'system', NOW()),
(102, '化妆品', 'RETAIL_COSMETICS', 1, 2, 'Sparkles', '#F56C6C', 2, 1, 'system', NOW()),
(103, '珠宝饰品', 'RETAIL_JEWELRY', 1, 2, 'Gem', '#FFD700', 3, 1, 'system', NOW()),
(104, '数码电子', 'RETAIL_DIGITAL', 1, 2, 'Smartphone', '#909399', 4, 1, 'system', NOW()),
(105, '家居生活', 'RETAIL_HOME', 1, 2, 'Sofa', '#67C23A', 5, 1, 'system', NOW()),
(106, '超市百货', 'RETAIL_SUPERMARKET', 1, 2, 'ShoppingCart', '#E6A23C', 6, 1, 'system', NOW());

-- 二级分类（餐饮）
INSERT INTO base_business_type (id, type_name, type_code, parent_id, level, icon, color, sort_order, status, create_by, create_time) VALUES
(201, '中餐', 'FOOD_CHINESE', 2, 2, 'Soup', '#E6A23C', 1, 1, 'system', NOW()),
(202, '西餐', 'FOOD_WESTERN', 2, 2, 'Beef', '#409EFF', 2, 1, 'system', NOW()),
(203, '日韩料理', 'FOOD_ASIAN', 2, 2, 'Fish', '#F56C6C', 3, 1, 'system', NOW()),
(204, '快餐简餐', 'FOOD_FASTFOOD', 2, 2, 'Coffee', '#9B59B6', 4, 1, 'system', NOW()),
(205, '甜点饮品', 'FOOD_DESSERT', 2, 2, 'IceCream2', '#67C23A', 5, 1, 'system', NOW());

-- 二级分类（娱乐）
INSERT INTO base_business_type (id, type_name, type_code, parent_id, level, icon, color, sort_order, status, create_by, create_time) VALUES
(301, '影院', 'ENTERTAINMENT_CINEMA', 3, 2, 'Film', '#9B59B6', 1, 1, 'system', NOW()),
(302, 'KTV', 'ENTERTAINMENT_KTV', 3, 2, 'Mic2', '#E6A23C', 2, 1, 'system', NOW()),
(303, '游戏电玩', 'ENTERTAINMENT_GAME', 3, 2, 'Gamepad2', '#409EFF', 3, 1, 'system', NOW()),
(304, '儿童游乐', 'ENTERTAINMENT_KIDS', 3, 2, 'Baby', '#F56C6C', 4, 1, 'system', NOW()),
(305, '健身运动', 'ENTERTAINMENT_SPORTS', 3, 2, 'Dumbbell', '#67C23A', 5, 1, 'system', NOW());

-- 二级分类（服务）
INSERT INTO base_business_type (id, type_name, type_code, parent_id, level, icon, color, sort_order, status, create_by, create_time) VALUES
(401, '美容美发', 'SERVICE_BEAUTY', 4, 2, 'Scissors', '#9B59B6', 1, 1, 'system', NOW()),
(402, '教育培训', 'SERVICE_EDUCATION', 4, 2, 'GraduationCap', '#409EFF', 2, 1, 'system', NOW()),
(403, '医疗健康', 'SERVICE_HEALTH', 4, 2, 'Stethoscope', '#F56C6C', 3, 1, 'system', NOW()),
(404, '生活服务', 'SERVICE_LIFESTYLE', 4, 2, 'HeartHandshake', '#67C23A', 4, 1, 'system', NOW());

-- 二级分类（配套）
INSERT INTO base_business_type (id, type_name, type_code, parent_id, level, icon, color, sort_order, status, create_by, create_time) VALUES
(501, '银行ATM', 'SUPPORT_BANK', 5, 2, 'Landmark', '#409EFF', 1, 1, 'system', NOW()),
(502, '停车场', 'SUPPORT_PARKING', 5, 2, 'Car', '#909399', 2, 1, 'system', NOW()),
(503, '公共服务', 'SUPPORT_PUBLIC', 5, 2, 'Info', '#67C23A', 3, 1, 'system', NOW());

-- ----------------------------
-- 添加业态分类管理菜单（放在系统管理下）
-- ----------------------------

-- 添加业态分类菜单（二级菜单，放在系统管理下）
-- 注意：parent_id=1 是系统管理菜单，visible=1 表示显示在侧边栏
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 1006, '业态分类', 1, 8, 'business-type', 'system/businessType/index', 'C', 1, 1, 'base:businessType:list,base:businessType:query,base:businessType:add,base:businessType:edit,base:businessType:delete', 'Tags', 'system', NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE id = 1006);

-- 添加业态分类的按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time) VALUES
(100601, '业态查询', 1006, 1, '', '', 'F', '0', 1, 'base:businessType:query', '#', 'system', NOW()),
(100602, '业态新增', 1006, 2, '', '', 'F', '0', 1, 'base:businessType:add', '#', 'system', NOW()),
(100603, '业态修改', 1006, 3, '', '', 'F', '0', 1, 'base:businessType:edit', '#', 'system', NOW()),
(100604, '业态删除', 1006, 4, '', '', 'F', '0', 1, 'base:businessType:delete', '#', 'system', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 为超级管理员分配业态分类菜单权限（自动拥有全部权限，可跳过）
-- 为招商经理角色分配业态分类菜单权限
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 3, id FROM sys_menu WHERE id IN (1006, 100601, 100602, 100603, 100604)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 为运营经理角色分配业态分类菜单权限
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2, id FROM sys_menu WHERE id IN (1006, 100601, 100602, 100603, 100604)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);
