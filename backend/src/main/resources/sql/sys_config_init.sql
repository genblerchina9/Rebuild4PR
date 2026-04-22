-- ============================================
-- 系统配置表 + 水印初始数据 + 菜单注册
-- 执行前请确认数据库连接正确
-- ============================================

-- 1. 创建 sys_config 表
CREATE TABLE IF NOT EXISTS sys_config (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  config_key   VARCHAR(100) NOT NULL UNIQUE COMMENT '配置键（前缀分组，如 watermark.enabled）',
  config_value TEXT COMMENT '配置值',
  value_type   VARCHAR(20) DEFAULT 'string' COMMENT '值类型：string / number / boolean / json',
  config_group VARCHAR(50) NOT NULL COMMENT '配置分组（如 watermark / security / notification）',
  config_label VARCHAR(100) COMMENT '配置项显示名称',
  config_desc  VARCHAR(500) COMMENT '配置说明',
  input_type   VARCHAR(20) DEFAULT 'input' COMMENT '输入类型：input / textarea / number / switch / select',
  options      VARCHAR(500) COMMENT 'select 类型的可选项 JSON（如 [{"label":"开启","value":"true"}]）',
  sort_order   INT DEFAULT 0 COMMENT '同组内排序',
  is_readonly  TINYINT(1) DEFAULT 0 COMMENT '是否只读（系统内置不可修改）',
  status       TINYINT(1) DEFAULT 1 COMMENT '状态 1-启用 0-停用',
  create_by    VARCHAR(64) DEFAULT '',
  create_time  DATETIME DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64) DEFAULT '',
  update_time  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  remark       VARCHAR(500) DEFAULT ''
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- 2. 插入水印初始配置数据
INSERT INTO sys_config (config_key, config_value, value_type, config_group, config_label, config_desc, input_type, options, sort_order, is_readonly)
VALUES
  ('watermark.enabled',      'true',              'boolean', 'watermark', '水印开关',       '是否在页面显示水印',                                        'switch', NULL, 1, 0),
  ('watermark.content',      '{username} {date}', 'string',  'watermark', '水印内容模板',   '支持变量：{username} {orgName} {date} {time} {datetime} {userId}', 'input', NULL, 2, 0),
  ('watermark.fontSize',     '14',                'number',  'watermark', '字体大小(px)',   '水印文字大小，建议 12-20',                                   'number', NULL, 3, 0),
  ('watermark.opacity',      '0.06',              'number',  'watermark', '透明度',         '0-1 之间，越小越透明',                                       'number', NULL, 4, 0),
  ('watermark.angle',        '-20',               'number',  'watermark', '旋转角度',       '水印倾斜角度，负数为逆时针',                                  'number', NULL, 5, 0),
  ('watermark.gap',          '200',               'number',  'watermark', '平铺间距(px)',   '水印单元之间的间距',                                          'number', NULL, 6, 0);

-- 3. 插入系统配置菜单项（C类型菜单，挂在 系统配置 目录下）
-- parent_id = 2041790088103796738 为"系统配置"目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by)
VALUES (2042200000000000400, '参数设置', 2041790088103796738, 10, 'sysConfig', 'system/config/index', 'C', 1, 1, 'system:config:list', 'Settings', 'system');

-- 4. 插入按钮权限（F类型）
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by)
VALUES
  (2042200000000000410, '配置查询', 2042200000000000400, 1, '', '', 'F', 1, 1, 'system:config:query', '#', 'system'),
  (2042200000000000420, '配置修改', 2042200000000000400, 2, '', '', 'F', 1, 1, 'system:config:edit', '#', 'system');

-- 5. 为管理员角色(id=1)授权新菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
  (1, 2042200000000000400),
  (1, 2042200000000000410),
  (1, 2042200000000000420);
