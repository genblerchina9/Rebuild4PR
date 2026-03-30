-- 支付工具表 (现金/微信/支付宝/银行卡等)
CREATE TABLE IF NOT EXISTS sys_pay_instrument (
    id BIGINT PRIMARY KEY COMMENT '主键ID',
    instrument_code VARCHAR(20) NOT NULL COMMENT '支付编码: CASH/WECHAT/ALIPAY/BANK_CARD等',
    instrument_name VARCHAR(50) NOT NULL COMMENT '支付名称: 现金/微信支付/支付宝/银行卡',
    instrument_type INT NOT NULL DEFAULT 0 COMMENT '类型: 0-现金,1-微信,2-支付宝,3-优惠券,4-银行卡,5-支票,6-礼品卡',
    process_mode INT NOT NULL DEFAULT 0 COMMENT '处理模式: 0-无限制,1-余额不找零,2-不可超额',
    icon VARCHAR(100) COMMENT '图标',
    is_sales TINYINT DEFAULT 1 COMMENT '是否计入销售额: 1-是, 0-否',
    is_invoice TINYINT DEFAULT 0 COMMENT '是否可开票: 1-是, 0-否',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态: 1-启用, 0-停用',
    remark VARCHAR(500) COMMENT '备注',
    deleted TINYINT DEFAULT 0 COMMENT '删除标志: 0-未删除, 1-已删除',
    create_by VARCHAR(64) COMMENT '创建者',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新者',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_code (instrument_code)
) COMMENT '支付工具定义(现金/微信/支付宝/银行卡等)';

-- 初始数据
INSERT INTO sys_pay_instrument (id, instrument_code, instrument_name, instrument_type, process_mode, is_sales, is_invoice, sort_order) VALUES
(1, 'CASH', '现金', 0, 0, 1, 0, 1),
(2, 'WECHAT', '微信支付', 1, 2, 1, 0, 2),
(3, 'ALIPAY', '支付宝', 2, 2, 1, 0, 3),
(4, 'BANK_CARD', '银行卡', 4, 2, 1, 0, 4);

-- 菜单: 支付工具管理 (放在系统管理下)
INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, path, component, perms, icon, order_num, status, visible)
VALUES (5100, 1, '支付工具', 'C', 'payInstrument', 'system/payInstrument/index', 'base:payInstrument:list', 'wallet', 8, 1, 1);

-- 权限按钮
INSERT INTO sys_menu (id, parent_id, menu_name, menu_type, perms, order_num, status) VALUES
(5101, 5100, '支付工具查询', 'F', 'base:payInstrument:list', 1, 1),
(5102, 5100, '支付工具新增', 'F', 'base:payInstrument:add', 2, 1),
(5103, 5100, '支付工具修改', 'F', 'base:payInstrument:edit', 3, 1),
(5104, 5100, '支付工具删除', 'F', 'base:payInstrument:delete', 4, 1);
