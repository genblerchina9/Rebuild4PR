-- 登录页水印配置项（追加到已有的 watermark 分组）
INSERT INTO sys_config (config_key, config_value, value_type, config_group, config_label, config_desc, input_type, options, sort_order, is_readonly)
VALUES
  ('watermark.loginEnabled', 'true', 'boolean', 'watermark', '登录页水印', '是否在登录页显示水印（纯文字，不支持用户变量）', 'switch', NULL, 7, 0),
  ('watermark.loginContent', '内部系统 请勿外传', 'string', 'watermark', '登录页水印内容', '登录页水印显示的文字（纯文字，不支持 {username} 等变量）', 'input', NULL, 8, 0);
