-- =========================================================
-- 商品管理增强 - 主数据与业务分离
-- 1. merchant_product 新增自然属性字段
-- 2. 创建 merchant_product_contract 绑定表
-- 3. 数据迁移：业务属性从商品表迁移到绑定表
-- =========================================================

-- 1. merchant_product 新增自然属性字段
ALTER TABLE merchant_product ADD COLUMN category_id BIGINT DEFAULT NULL COMMENT '品类ID（关联 base_business_type）' AFTER brand_id;
ALTER TABLE merchant_product ADD COLUMN barcode VARCHAR(64) DEFAULT NULL COMMENT '条形码/国际码' AFTER category_id;
ALTER TABLE merchant_product ADD COLUMN sku VARCHAR(64) DEFAULT NULL COMMENT 'SKU编码' AFTER barcode;
ALTER TABLE merchant_product ADD COLUMN specification VARCHAR(200) DEFAULT NULL COMMENT '规格型号' AFTER sku;
ALTER TABLE merchant_product ADD COLUMN unit VARCHAR(20) DEFAULT '件' COMMENT '计量单位' AFTER specification;
ALTER TABLE merchant_product ADD COLUMN image_url VARCHAR(500) DEFAULT NULL COMMENT '商品图片' AFTER unit;

-- 2. 创建商品-合同绑定表
CREATE TABLE IF NOT EXISTS merchant_product_contract (
    id               BIGINT        NOT NULL PRIMARY KEY COMMENT '主键（雪花ID）',
    product_id       BIGINT        NOT NULL COMMENT '关联商品ID',
    contract_id      BIGINT        NOT NULL COMMENT '关联合同ID',
    merchant_id      BIGINT        NOT NULL COMMENT '关联商户ID',
    commission_rate  DECIMAL(10,4) DEFAULT 0 COMMENT '扣率（合同维度）',
    retail_price     DECIMAL(12,2) DEFAULT NULL COMMENT '零售价/吊牌价',
    cost_price       DECIMAL(12,2) DEFAULT NULL COMMENT '成本价/进货价',
    settlement_method VARCHAR(32)  DEFAULT 'RENT' COMMENT '结算方式（RENT=租赁, COMMISSION=扣点, PURCHASE=进销差）',
    is_default       TINYINT       DEFAULT 0 COMMENT '是否该合同的默认商品（1=是, 0=否）',
    status           TINYINT       DEFAULT 1 COMMENT '绑定状态（1=生效, 0=停用）',
    sort_order       INT           DEFAULT 0 COMMENT '排序',
    remark           VARCHAR(500)  DEFAULT NULL COMMENT '备注',
    create_by        VARCHAR(64)   DEFAULT '' COMMENT '创建者',
    create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by        VARCHAR(64)   DEFAULT '' COMMENT '更新者',
    update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted          TINYINT       DEFAULT 0 COMMENT '删除标志（0=未删除, 1=已删除）',
    UNIQUE KEY uk_product_contract (product_id, contract_id),
    KEY idx_contract_id (contract_id),
    KEY idx_merchant_id (merchant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品-合同绑定表（业务属性）';

-- 3. 数据迁移：将现有商品的业务属性迁移到绑定表
INSERT INTO merchant_product_contract (id, product_id, contract_id, merchant_id, commission_rate, is_default, status, create_by, create_time, update_by, update_time, deleted)
SELECT
    id,           -- 复用原商品ID作为绑定记录ID（一对一迁移）
    id AS product_id,
    contract_id,
    merchant_id,
    IFNULL(commission_rate, 0),
    IFNULL(is_default, 0),
    IFNULL(status, 1),
    create_by,
    create_time,
    update_by,
    update_time,
    deleted
FROM merchant_product
WHERE contract_id IS NOT NULL AND merchant_id IS NOT NULL;

-- 4. 商品编码唯一索引调整：原来按合同维度编码，现改为全局唯一
-- 注意：保留原有 uk_product_code 唯一索引，编码生成逻辑在后端调整

-- 5. 新增按钮权限：商品导入
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status, create_by, create_time)
VALUES
(12205, '商品导入', 1220, 5, '', NULL, 'F', 'merchant:product:import', '#', 1, 1, 'admin', NOW());

-- 6. 给管理员角色(role_id=1)和招商经理角色(role_id=2)分配导入权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES (1, 12205), (2, 12205);

-- 7. 商品绑定管理菜单权限（作为按钮权限挂在商品管理下）
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status, create_by, create_time)
VALUES
(12206, '商品绑定查询', 1220, 6, '', NULL, 'F', 'merchant:product:binding:list', '#', 1, 1, 'admin', NOW()),
(12207, '商品绑定操作', 1220, 7, '', NULL, 'F', 'merchant:product:binding:edit', '#', 1, 1, 'admin', NOW());

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES (1, 12206), (1, 12207), (2, 12206), (2, 12207);

-- 8. 废弃字段改为可空（业务属性已迁移到绑定表，主数据新增不再需要这些字段）
ALTER TABLE merchant_product MODIFY COLUMN merchant_id BIGINT DEFAULT NULL COMMENT '【废弃】关联商户ID - 已迁移到绑定表';
ALTER TABLE merchant_product MODIFY COLUMN contract_id BIGINT DEFAULT NULL COMMENT '【废弃】关联合同ID - 已迁移到绑定表';
ALTER TABLE merchant_product MODIFY COLUMN commission_rate DECIMAL(10,4) DEFAULT NULL COMMENT '【废弃】扣点比例 - 已迁移到绑定表';
ALTER TABLE merchant_product MODIFY COLUMN is_default TINYINT DEFAULT NULL COMMENT '【废弃】是否默认商品 - 已迁移到绑定表';
