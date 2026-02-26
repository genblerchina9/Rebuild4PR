-- 招商洽谈与意向管理模块 - 数据结构调整
-- 创建时间: 2026-02-23

-- 1. 扩展 merchant_intention 表
ALTER TABLE merchant_intention
ADD COLUMN confirmation_no VARCHAR(32) COMMENT '意向确认单编号',
ADD COLUMN confirmation_status VARCHAR(20) DEFAULT 'DRAFT' COMMENT '确认状态',
ADD COLUMN confirmation_date DATE COMMENT '确认日期',
ADD COLUMN confirmed_by VARCHAR(64) COMMENT '确认人',
ADD COLUMN total_deposit_amount DECIMAL(12,2) DEFAULT 0 COMMENT '应缴意向金总额',
ADD COLUMN deposit_due_date DATE COMMENT '意向金缴纳截止日',
ADD COLUMN deposit_refund_rule VARCHAR(500) COMMENT '退款规则说明',
ADD COLUMN priority_level VARCHAR(20) DEFAULT 'MEDIUM' COMMENT '意向等级',
ADD COLUMN lock_days INT DEFAULT 15 COMMENT '意向锁定天数',
ADD COLUMN lock_expire_date DATE COMMENT '锁定到期日',
ADD COLUMN brand_contact VARCHAR(64) COMMENT '品牌方联系人',
ADD COLUMN brand_phone VARCHAR(20) COMMENT '品牌方联系电话',
ADD COLUMN brand_email VARCHAR(64) COMMENT '品牌方邮箱';

-- 2. 创建 intention_deposit_fee 表
CREATE TABLE IF NOT EXISTS intention_deposit_fee (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    intention_id BIGINT NOT NULL,
    fee_item_id BIGINT NOT NULL,
    fee_item_name VARCHAR(64),
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    received_amount DECIMAL(12,2) DEFAULT 0,
    status VARCHAR(20) DEFAULT 'PENDING',
    remark VARCHAR(255),
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_intention_id (intention_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='意向金费用明细表';

-- 3. 创建 intention_deposit_record 表
CREATE TABLE IF NOT EXISTS intention_deposit_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    record_no VARCHAR(32),
    intention_id BIGINT NOT NULL,
    deposit_fee_id BIGINT,
    merchant_id BIGINT,
    shop_id BIGINT,
    brand_id BIGINT,
    fee_item_id BIGINT,
    fee_item_name VARCHAR(64),
    amount DECIMAL(12,2) NOT NULL,
    payment_method VARCHAR(20),
    payment_time DATETIME,
    voucher_no VARCHAR(64),
    voucher_file VARCHAR(500),
    receiver_id BIGINT,
    receiver_name VARCHAR(64),
    deduct_status VARCHAR(20) DEFAULT 'NONE',
    deduct_amount DECIMAL(12,2) DEFAULT 0,
    deduct_contract_id BIGINT,
    deduct_time DATETIME,
    refund_status VARCHAR(20) DEFAULT 'NONE',
    refund_amount DECIMAL(12,2) DEFAULT 0,
    refund_reason VARCHAR(500),
    refund_apply_time DATETIME,
    refund_apply_by VARCHAR(64),
    refund_approve_time DATETIME,
    refund_approve_by VARCHAR(64),
    refund_time DATETIME,
    refund_voucher VARCHAR(500),
    remark VARCHAR(500),
    deleted TINYINT DEFAULT 0,
    create_by VARCHAR(64),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_by VARCHAR(64),
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_intention_id (intention_id),
    INDEX idx_record_no (record_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='意向金收款记录表';

-- 4. 扩展 merchant_placement 表
ALTER TABLE merchant_placement
ADD COLUMN is_formal TINYINT DEFAULT 0 COMMENT '是否正式落位',
ADD COLUMN formal_placement_no VARCHAR(32) COMMENT '正式落位单编号',
ADD COLUMN start_date DATE COMMENT '计划进场日期',
ADD COLUMN engineering_requirements VARCHAR(500) COMMENT '工程条件需求',
ADD COLUMN workflow_instance_id VARCHAR(64) COMMENT '工作流实例ID',
ADD COLUMN workflow_status VARCHAR(20) COMMENT '工作流状态',
ADD COLUMN effective_time DATETIME COMMENT '生效时间';

-- 5. 添加正式落位菜单配置
-- 注意: ID 需要大于当前最大ID (当前最大: 121005)
-- 查询父菜单ID: SELECT id FROM sys_menu WHERE menu_name = '招商管理' AND deleted = 0;

-- 先获取招商管理的父菜单ID
SET @merchant_parent_id = (SELECT id FROM sys_menu WHERE menu_name = '招商管理' AND deleted = 0 LIMIT 1);

-- 插入正式落位菜单 (ID: 122001)
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (122001, '正式落位', @merchant_parent_id, 6, 'formalPlacement', 'merchant/formalPlacement/index', NULL, 1, 0, 'C', 0, 0, 'merchant:formalPlacement:list', 'guide', 'admin', '正式落位管理菜单');

-- 添加正式落位相关权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(122002, '正式落位查询', 122001, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:formalPlacement:query', '#', 'admin', ''),
(122003, '正式落位创建', 122001, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:formalPlacement:create', '#', 'admin', ''),
(122004, '正式落位生效', 122001, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:formalPlacement:effect', '#', 'admin', ''),
(122005, '正式落位取消', 122001, 4, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:formalPlacement:cancel', '#', 'admin', '');

-- 6. 添加意向金管理权限 (关联到意向管理菜单)
-- 先获取意向管理的菜单ID
SET @intention_parent_id = (SELECT id FROM sys_menu WHERE menu_name = '意向管理' AND deleted = 0 LIMIT 1);

-- 插入意向金管理权限按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(122006, '意向金配置', @intention_parent_id, 10, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:intention-deposit:config', '#', 'admin', ''),
(122007, '意向金收款', @intention_parent_id, 11, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:intention-deposit:receive', '#', 'admin', ''),
(122008, '意向金抵扣', @intention_parent_id, 12, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:intention-deposit:deduct', '#', 'admin', ''),
(122009, '意向金退款', @intention_parent_id, 13, '', NULL, NULL, 1, 0, 'F', 0, 0, 'merchant:intention-deposit:refund', '#', 'admin', '');
