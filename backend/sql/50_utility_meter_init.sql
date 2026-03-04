-- =============================================================
-- 水电煤仪表抄表收费 - 初始化脚本
-- =============================================================

-- 1. 仪表台账表
CREATE TABLE IF NOT EXISTS utility_meter (
  id              BIGINT        NOT NULL COMMENT '仪表ID',
  meter_code      VARCHAR(32)   NOT NULL COMMENT '表号（唯一编号）',
  meter_name      VARCHAR(100)  DEFAULT NULL COMMENT '仪表名称',
  meter_type      VARCHAR(20)   NOT NULL COMMENT '类型: WATER/ELECTRIC/GAS',
  meter_usage     VARCHAR(20)   NOT NULL DEFAULT 'PRIVATE' COMMENT '用途: PRIVATE(商户自用)/PUBLIC(公区公摊)',

  shop_id         BIGINT        DEFAULT NULL COMMENT '关联铺位ID（自用表必填）',
  contract_id     BIGINT        DEFAULT NULL COMMENT '当前关联合同ID',
  merchant_id     BIGINT        DEFAULT NULL COMMENT '当前关联商户ID',
  building_id     BIGINT        DEFAULT NULL COMMENT '所属楼栋',
  floor_id        BIGINT        DEFAULT NULL COMMENT '所属楼层',

  multiplier      DECIMAL(10,4) NOT NULL DEFAULT 1.0000 COMMENT '倍率（CT变比）',
  initial_reading DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '初始装表读数',
  unit_price      DECIMAL(10,4) DEFAULT NULL COMMENT '单价（null则用全局单价）',
  unit            VARCHAR(20)   DEFAULT NULL COMMENT '计量单位（吨/度/方）',

  share_method    VARCHAR(20)   DEFAULT NULL COMMENT '分摊方式: BY_AREA/BY_USAGE/EQUAL',
  share_scope     VARCHAR(20)   DEFAULT NULL COMMENT '分摊范围: BUILDING/FLOOR',

  status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE/SCRAPPED',
  install_date    DATE          DEFAULT NULL COMMENT '装表日期',

  deleted         TINYINT       DEFAULT 0,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark          VARCHAR(500)  DEFAULT NULL,

  PRIMARY KEY (id),
  UNIQUE KEY uk_meter_code (meter_code, deleted),
  KEY idx_shop (shop_id),
  KEY idx_contract (contract_id),
  KEY idx_building_floor (building_id, floor_id),
  KEY idx_type_usage (meter_type, meter_usage)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='水电煤仪表台账';

-- 2. 抄表记录表
CREATE TABLE IF NOT EXISTS utility_meter_reading (
  id               BIGINT        NOT NULL COMMENT '抄表记录ID',
  meter_id         BIGINT        NOT NULL COMMENT '仪表ID',
  reading_month    VARCHAR(7)    NOT NULL COMMENT '抄表月份(YYYY-MM)',

  previous_reading DECIMAL(14,2) NOT NULL COMMENT '上期读数',
  current_reading  DECIMAL(14,2) NOT NULL COMMENT '本期读数',
  usage_amount     DECIMAL(14,2) NOT NULL COMMENT '用量 = (本期-上期) × 倍率',
  multiplier       DECIMAL(10,4) NOT NULL DEFAULT 1.0000 COMMENT '倍率（快照）',

  unit_price       DECIMAL(10,4) NOT NULL COMMENT '单价（快照）',
  fee_amount       DECIMAL(12,2) NOT NULL COMMENT '费用 = 用量 × 单价',

  shop_id          BIGINT        DEFAULT NULL COMMENT '铺位ID',
  contract_id      BIGINT        DEFAULT NULL COMMENT '合同ID',
  merchant_id      BIGINT        DEFAULT NULL COMMENT '商户ID',
  meter_type       VARCHAR(20)   NOT NULL COMMENT '类型快照: WATER/ELECTRIC/GAS',
  meter_usage      VARCHAR(20)   NOT NULL DEFAULT 'PRIVATE' COMMENT '用途快照',

  reading_source   VARCHAR(20)   NOT NULL DEFAULT 'MANUAL' COMMENT 'MANUAL/IMPORT/AUTO',
  reading_time     DATETIME      DEFAULT NULL COMMENT '实际抄表时间',
  reader           VARCHAR(64)   DEFAULT NULL COMMENT '抄表人',

  is_abnormal      TINYINT       DEFAULT 0 COMMENT '是否异常(0否1是)',
  abnormal_reason  VARCHAR(200)  DEFAULT NULL COMMENT '异常原因',

  status           VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/CONFIRMED/FEE_GENERATED',

  monthly_fee_id   BIGINT        DEFAULT NULL COMMENT '关联的月度费用ID',

  deleted          TINYINT       DEFAULT 0,
  create_by        VARCHAR(64)   DEFAULT NULL,
  create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(64)   DEFAULT NULL,
  update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark           VARCHAR(500)  DEFAULT NULL,

  PRIMARY KEY (id),
  UNIQUE KEY uk_meter_month (meter_id, reading_month, deleted),
  KEY idx_contract_month (contract_id, reading_month),
  KEY idx_shop_month (shop_id, reading_month),
  KEY idx_status (status),
  KEY idx_reading_month (reading_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='水电煤抄表记录';

-- 3. 能源单价配置表
CREATE TABLE IF NOT EXISTS utility_price_config (
  id              BIGINT        NOT NULL COMMENT 'ID',
  meter_type      VARCHAR(20)   NOT NULL COMMENT 'WATER/ELECTRIC/GAS',
  price_name      VARCHAR(50)   DEFAULT NULL COMMENT '单价名称',
  unit_price      DECIMAL(10,4) NOT NULL COMMENT '单价',
  unit            VARCHAR(20)   NOT NULL COMMENT '单位（吨/度/方）',
  effective_date  DATE          NOT NULL COMMENT '生效日期',
  expire_date     DATE          DEFAULT NULL COMMENT '失效日期（null=长期有效）',
  is_default      TINYINT       DEFAULT 0 COMMENT '是否默认单价',

  deleted         TINYINT       DEFAULT 0,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark          VARCHAR(500)  DEFAULT NULL,

  PRIMARY KEY (id),
  KEY idx_type_date (meter_type, effective_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='能源单价配置';

-- =============================================================
-- 4. 初始数据
-- =============================================================

-- 4.1 新增燃气费费用项
INSERT INTO base_fee_item (id, item_code, item_name, item_category, calc_type, unit, is_system, auto_create, sort_order, status, deleted, create_by, create_time)
VALUES (23013, 'GAS_FEE', '燃气费', 'UTILITY', 'FIXED', '元', 1, 0, 13, 1, 0, 'system', NOW())
ON DUPLICATE KEY UPDATE item_name = VALUES(item_name);

-- 4.2 默认单价配置
INSERT INTO utility_price_config (id, meter_type, price_name, unit_price, unit, effective_date, is_default, deleted, create_by, create_time) VALUES
(1, 'WATER',    '商业用水', 5.0000, '吨', '2026-01-01', 1, 0, 'system', NOW()),
(2, 'ELECTRIC', '商业用电', 1.2000, '度', '2026-01-01', 1, 0, 'system', NOW()),
(3, 'GAS',      '商业用气', 3.5000, '方', '2026-01-01', 1, 0, 'system', NOW())
ON DUPLICATE KEY UPDATE price_name = VALUES(price_name);

-- =============================================================
-- 5. 菜单权限
-- =============================================================

-- 5.1 仪表台账（直接放在能源管理 id=100 下）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES (1501, '仪表台账', 100, 1, 'meter', 'operation/utility/meter/index', 'C', 1, 1, 'utility:meter:list', 'Gauge', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id);

-- 仪表台账按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, menu_type, visible, status, perms, create_by, create_time, deleted) VALUES
(150101, '仪表查询', 1501, 1, '', 'F', 1, 1, 'utility:meter:query', 'system', NOW(), 0),
(150102, '仪表新增', 1501, 2, '', 'F', 1, 1, 'utility:meter:add', 'system', NOW(), 0),
(150103, '仪表编辑', 1501, 3, '', 'F', 1, 1, 'utility:meter:edit', 'system', NOW(), 0),
(150104, '仪表删除', 1501, 4, '', 'F', 1, 1, 'utility:meter:remove', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 5.2 抄表管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES (1502, '抄表管理', 100, 2, 'reading', 'operation/utility/reading/index', 'C', 1, 1, 'utility:reading:list', 'BookOpen', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id);

-- 抄表管理按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, menu_type, visible, status, perms, create_by, create_time, deleted) VALUES
(150201, '抄表查询',   1502, 1, '', 'F', 1, 1, 'utility:reading:query',   'system', NOW(), 0),
(150202, '录入抄表',   1502, 2, '', 'F', 1, 1, 'utility:reading:add',     'system', NOW(), 0),
(150203, '确认抄表',   1502, 3, '', 'F', 1, 1, 'utility:reading:confirm', 'system', NOW(), 0),
(150204, '生成费用',   1502, 4, '', 'F', 1, 1, 'utility:reading:generate','system', NOW(), 0),
(150205, '导入抄表',   1502, 5, '', 'F', 1, 1, 'utility:reading:import',  'system', NOW(), 0),
(150206, '导出抄表',   1502, 6, '', 'F', 1, 1, 'utility:reading:export',  'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 5.3 单价配置
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, deleted)
VALUES (1503, '单价配置', 100, 3, 'price', 'operation/utility/price/index', 'C', 1, 1, 'utility:price:list', 'Settings', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id);

-- 单价配置按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, menu_type, visible, status, perms, create_by, create_time, deleted) VALUES
(150301, '单价编辑', 1503, 1, '', 'F', 1, 1, 'utility:price:edit',   'system', NOW(), 0),
(150302, '单价删除', 1503, 2, '', 'F', 1, 1, 'utility:price:remove', 'system', NOW(), 0)
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- =============================================================
-- 6. 角色权限分配（超管+运营经理+财务经理）
-- =============================================================

-- 超级管理员(role_id=1) - 全部权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(1, 1501), (1, 150101), (1, 150102), (1, 150103), (1, 150104),
(1, 1502), (1, 150201), (1, 150202), (1, 150203), (1, 150204), (1, 150205), (1, 150206),
(1, 1503), (1, 150301), (1, 150302);

-- 运营经理(role_id=2) - 全部权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2, 1501), (2, 150101), (2, 150102), (2, 150103), (2, 150104),
(2, 1502), (2, 150201), (2, 150202), (2, 150203), (2, 150204), (2, 150205), (2, 150206),
(2, 1503), (2, 150301), (2, 150302);

-- 财务经理(role_id=4) - 查看+导出
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(4, 1501), (4, 150101),
(4, 1502), (4, 150201), (4, 150206),
(4, 1503);
