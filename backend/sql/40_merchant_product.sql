-- =========================================================
-- 商品管理 - 建表 + 菜单权限
-- =========================================================

-- 1. 创建商品资料表
CREATE TABLE IF NOT EXISTS merchant_product (
    id              BIGINT       NOT NULL PRIMARY KEY COMMENT '主键（雪花ID）',
    product_code    VARCHAR(64)  NOT NULL COMMENT '商品编码（PRD-{contractNo}-001）',
    product_name    VARCHAR(200) NOT NULL COMMENT '商品名称',
    merchant_id     BIGINT       NOT NULL COMMENT '关联商户ID',
    contract_id     BIGINT       DEFAULT NULL COMMENT '关联合同ID（可NULL，预留自营场景）',
    commission_rate DECIMAL(10,4) DEFAULT 0 COMMENT '扣点比例（扣点合同继承扣率；固租合同=0）',
    brand_id        BIGINT       DEFAULT NULL COMMENT '关联品牌ID（预留多品牌扩展）',
    product_type    VARCHAR(32)  DEFAULT 'LEASE' COMMENT '商品类型（LEASE=租赁, JOINT=联营, SELF=自营）',
    is_default      TINYINT      DEFAULT 1 COMMENT '是否合同默认商品（1=是, 0=否）',
    status          TINYINT      DEFAULT 1 COMMENT '状态（1=启用, 0=停用）',
    remark          VARCHAR(500) DEFAULT NULL COMMENT '备注',
    create_by       VARCHAR(64)  DEFAULT '' COMMENT '创建者',
    create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by       VARCHAR(64)  DEFAULT '' COMMENT '更新者',
    update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT      DEFAULT 0 COMMENT '删除标志（0=未删除, 1=已删除）',
    UNIQUE KEY uk_product_code (product_code),
    KEY idx_contract_id (contract_id),
    KEY idx_merchant_id (merchant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品资料表';

-- 2. merchant_sales_report 增加 product_id 字段
ALTER TABLE merchant_sales_report ADD COLUMN product_id BIGINT DEFAULT NULL COMMENT '关联商品ID' AFTER contract_id;

-- 3. 菜单：营运管理 → 商品管理（parent_id=40）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status, create_by, create_time)
VALUES (1220, '商品管理', 40, 3, 'product', 'merchant/product/index', 'C', 'merchant:product:list', 'Package', 1, 1, 'admin', NOW());

-- 4. 按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status, create_by, create_time)
VALUES
(12201, '商品查询', 1220, 1, '', NULL, 'F', 'merchant:product:list', '#', 1, 1, 'admin', NOW()),
(12202, '商品新增', 1220, 2, '', NULL, 'F', 'merchant:product:add', '#', 1, 1, 'admin', NOW()),
(12203, '商品编辑', 1220, 3, '', NULL, 'F', 'merchant:product:edit', '#', 1, 1, 'admin', NOW()),
(12204, '商品删除', 1220, 4, '', NULL, 'F', 'merchant:product:remove', '#', 1, 1, 'admin', NOW());

-- 5. 给管理员角色(role_id=1)和招商经理角色(role_id=2)分配权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES
(1, 1220), (1, 12201), (1, 12202), (1, 12203), (1, 12204),
(2, 1220), (2, 12201), (2, 12202), (2, 12203), (2, 12204);
