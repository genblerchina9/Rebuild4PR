-- ============================================================
-- 工单流转系统 - 数据库初始化脚本
-- 版本: 1.0
-- 创建时间: 2026-03-03
-- ============================================================

-- 1. 工单主表
CREATE TABLE IF NOT EXISTS wo_work_order (
    id                   BIGINT          PRIMARY KEY COMMENT '主键ID(雪花)',
    order_no             VARCHAR(32)     NOT NULL COMMENT '工单编号(WO+yyyyMMdd+4位序号)',
    order_type           VARCHAR(32)     NOT NULL COMMENT '工单类型: REPAIR/INSPECTION/OTHER',
    subtype              VARCHAR(64)     NULL     COMMENT '子类型: FACILITY/PLUMBING/ELECTRICAL/FIRE/SANITATION/OTHER',
    title                VARCHAR(200)    NOT NULL COMMENT '工单标题',
    description          TEXT            NULL     COMMENT '问题描述',
    priority             VARCHAR(16)     NOT NULL DEFAULT 'NORMAL' COMMENT '优先级: URGENT/HIGH/NORMAL/LOW',
    status               VARCHAR(32)     NOT NULL DEFAULT 'PENDING' COMMENT '工单状态',
    source               VARCHAR(32)     NOT NULL DEFAULT 'INTERNAL' COMMENT '来源: INTERNAL/MERCHANT/PUBLIC',

    building_id          BIGINT          NULL     COMMENT '楼栋ID',
    floor_id             BIGINT          NULL     COMMENT '楼层ID',
    shop_id              BIGINT          NULL     COMMENT '铺位ID',
    location_desc        VARCHAR(200)    NULL     COMMENT '具体位置描述',

    merchant_id          BIGINT          NULL     COMMENT '商户ID',
    contract_id          BIGINT          NULL     COMMENT '合同ID',
    renovation_id        BIGINT          NULL     COMMENT '装修记录ID',

    creator_id           BIGINT          NULL     COMMENT '创建人ID(匿名工单为空)',
    creator_name         VARCHAR(64)     NULL     COMMENT '创建人姓名',
    creator_phone        VARCHAR(20)     NULL     COMMENT '创建人手机号(匿名必填)',
    assigned_to          BIGINT          NULL     COMMENT '当前处理人ID',
    assigned_name        VARCHAR(64)     NULL     COMMENT '当前处理人姓名',
    assigned_dept_id     BIGINT          NULL     COMMENT '指派部门ID',

    deadline             DATETIME        NULL     COMMENT '截止时间',
    assigned_at          DATETIME        NULL     COMMENT '派单时间',
    accepted_at          DATETIME        NULL     COMMENT '接单时间',
    completed_at         DATETIME        NULL     COMMENT '完成时间',
    closed_at            DATETIME        NULL     COMMENT '关闭时间',

    images               TEXT            NULL     COMMENT '图片URL列表(JSON数组)',

    approval_instance_id BIGINT          NULL     COMMENT '审批流程实例ID',
    approval_status      VARCHAR(32)     NULL     COMMENT '审批状态: PENDING/APPROVED/REJECTED',

    query_code           VARCHAR(16)     NULL     COMMENT '查询码(匿名工单用)',

    create_by            VARCHAR(64)     NULL     COMMENT '创建者',
    create_time          DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by            VARCHAR(64)     NULL     COMMENT '更新者',
    update_time          DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    remark               VARCHAR(500)    NULL     COMMENT '备注',
    deleted              TINYINT         DEFAULT 0 COMMENT '逻辑删除: 0正常 1删除',

    UNIQUE INDEX uk_order_no (order_no),
    INDEX idx_status (status),
    INDEX idx_assigned_to (assigned_to),
    INDEX idx_creator_id (creator_id),
    INDEX idx_shop_id (shop_id),
    INDEX idx_query_code (query_code),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单主表';

-- 2. 报修单扩展表
CREATE TABLE IF NOT EXISTS wo_repair_detail (
    id                   BIGINT          PRIMARY KEY COMMENT '主键ID',
    order_id             BIGINT          NOT NULL COMMENT '工单ID',
    repair_type          VARCHAR(32)     NULL     COMMENT '维修类型',
    fault_location       VARCHAR(200)    NULL     COMMENT '故障具体位置',
    fault_description    TEXT            NULL     COMMENT '故障详细描述',
    repair_method        TEXT            NULL     COMMENT '维修方式/方案',
    material_cost        DECIMAL(10,2)   NULL     COMMENT '材料费用',
    labor_cost           DECIMAL(10,2)   NULL     COMMENT '人工费用',
    total_cost           DECIMAL(10,2)   NULL     COMMENT '总费用',
    repair_result        TEXT            NULL     COMMENT '维修结果描述',

    create_time          DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time          DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted              TINYINT         DEFAULT 0 COMMENT '逻辑删除',

    INDEX idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报修单扩展表';

-- 3. 工单处理记录表
CREATE TABLE IF NOT EXISTS wo_order_log (
    id                   BIGINT          PRIMARY KEY COMMENT '主键ID',
    order_id             BIGINT          NOT NULL COMMENT '工单ID',
    action               VARCHAR(32)     NOT NULL COMMENT '操作类型',
    old_status           VARCHAR(32)     NULL     COMMENT '操作前状态',
    new_status           VARCHAR(32)     NULL     COMMENT '操作后状态',
    operator_id          BIGINT          NOT NULL COMMENT '操作人ID',
    operator_name        VARCHAR(64)     NOT NULL COMMENT '操作人姓名',
    remark               TEXT            NULL     COMMENT '备注/处理说明',
    images               TEXT            NULL     COMMENT '图片URL(JSON数组)',
    extra_data           TEXT            NULL     COMMENT '扩展数据(JSON)',

    create_time          DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_order_id (order_id),
    INDEX idx_operator_id (operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工单处理记录表';

-- ============================================================
-- 4. 菜单与权限
-- ============================================================

-- 一级菜单: 物业管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES (80, '物业管理', 0, 6, 'property', NULL, 'M', 1, 1, NULL, 'Building2', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 二级菜单: 工单管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES (8001, '工单管理', 80, 1, 'workorder', 'property/workorder/index', 'C', 1, 1, 'wo:list', 'ClipboardList', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted) VALUES
(800101, '工单查询', 8001, 1, '', NULL, 'F', 1, 1, 'wo:query', NULL, 'system', NOW(), 0),
(800102, '创建工单', 8001, 2, '', NULL, 'F', 1, 1, 'wo:add', NULL, 'system', NOW(), 0),
(800103, '编辑工单', 8001, 3, '', NULL, 'F', 1, 1, 'wo:edit', NULL, 'system', NOW(), 0),
(800104, '删除工单', 8001, 4, '', NULL, 'F', 1, 1, 'wo:delete', NULL, 'system', NOW(), 0),
(800105, '派单转单', 8001, 5, '', NULL, 'F', 1, 1, 'wo:assign', NULL, 'system', NOW(), 0),
(800106, '处理工单', 8001, 6, '', NULL, 'F', 1, 1, 'wo:process', NULL, 'system', NOW(), 0),
(800107, '验收工单', 8001, 7, '', NULL, 'F', 1, 1, 'wo:verify', NULL, 'system', NOW(), 0),
(800108, '关闭工单', 8001, 8, '', NULL, 'F', 1, 1, 'wo:close', NULL, 'system', NOW(), 0),
(800109, '催办', 8001, 9, '', NULL, 'F', 1, 1, 'wo:urge', NULL, 'system', NOW(), 0),
(800110, '提交审批', 8001, 10, '', NULL, 'F', 1, 1, 'wo:approve', NULL, 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- ============================================================
-- 5. 新增角色: 物业主管
-- ============================================================
INSERT INTO sys_role (id, role_name, role_key, role_sort, status, deleted, create_by, create_time)
VALUES (6, '物业主管', 'property_supervisor', 6, 1, 0, 'system', NOW())
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), role_key = VALUES(role_key);

-- ============================================================
-- 6. 为管理员(id=1)分配工单权限
-- ============================================================
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(1, 80), (1, 8001),
(1, 800101), (1, 800102), (1, 800103), (1, 800104), (1, 800105),
(1, 800106), (1, 800107), (1, 800108), (1, 800109), (1, 800110);

-- 为物业主管(id=6)分配工单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(6, 80), (6, 8001),
(6, 800101), (6, 800102), (6, 800103), (6, 800104), (6, 800105),
(6, 800106), (6, 800107), (6, 800108), (6, 800109), (6, 800110);

-- 为营运经理(id=3)分配工单查看和处理权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(3, 80), (3, 8001),
(3, 800101), (3, 800106);
