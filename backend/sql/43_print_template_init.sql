-- =====================================================
-- 43: 可视化打印模板管理 - 建表 + 菜单权限
-- =====================================================

-- 1. 创建打印模板表
CREATE TABLE IF NOT EXISTS print_template (
  id               BIGINT        NOT NULL COMMENT '主键',
  template_key     VARCHAR(50)   NOT NULL COMMENT '业务类型(CONTRACT/BILL/MONTHLY_FEE/RENOVATION_NOTICE/COLLECTION_NOTICE)',
  template_name    VARCHAR(100)  NOT NULL COMMENT '模板名称',
  template_json    MEDIUMTEXT    NOT NULL COMMENT 'hiprint模板JSON',
  paper_type       VARCHAR(20)   NOT NULL DEFAULT 'A4' COMMENT '纸张(A4/A5/CUSTOM)',
  orientation      VARCHAR(20)   NOT NULL DEFAULT 'PORTRAIT' COMMENT '方向(PORTRAIT/LANDSCAPE)',
  is_default       TINYINT       NOT NULL DEFAULT 0 COMMENT '默认模板(0否1是)',
  version          INT           NOT NULL DEFAULT 1 COMMENT '版本号',
  status           TINYINT       NOT NULL DEFAULT 1 COMMENT '状态(0停用1启用)',
  remark           VARCHAR(500)  DEFAULT NULL,
  create_by        VARCHAR(50)   DEFAULT NULL,
  create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(50)   DEFAULT NULL,
  update_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted          TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  INDEX idx_template_key (template_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='打印模板表';

-- 2. 新增打印模板管理菜单（挂在系统管理目录下）
SET @system_parent_id = (SELECT id FROM sys_menu WHERE menu_name = '系统管理' AND menu_type = 'M' LIMIT 1);

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
-- 菜单页面
(1500, '打印模板管理', @system_parent_id, 15, 'printTemplate', 'system/printTemplate/index', 'C', 1, 1, 'system:printTemplate:list', 'Printer', 'admin', NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  component = VALUES(component),
  perms = VALUES(perms),
  visible = 1,
  status = 1,
  update_time = NOW();

-- 按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(15001, '模板查询', 1500, 1, '', NULL, 'F', 1, 1, 'system:printTemplate:query', '#', 'admin', NOW()),
(15002, '模板新增', 1500, 2, '', NULL, 'F', 1, 1, 'system:printTemplate:add', '#', 'admin', NOW()),
(15003, '模板修改', 1500, 3, '', NULL, 'F', 1, 1, 'system:printTemplate:edit', '#', 'admin', NOW()),
(15004, '模板删除', 1500, 4, '', NULL, 'F', 1, 1, 'system:printTemplate:delete', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  perms = VALUES(perms),
  visible = 1,
  status = 1,
  update_time = NOW();

-- 3. 管理员角色授权（role_id=1 为超级管理员）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(1, 1500),
(1, 15001),
(1, 15002),
(1, 15003),
(1, 15004);
