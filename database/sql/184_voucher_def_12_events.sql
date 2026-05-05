-- 184_voucher_def_12_events.sql
-- 为 12 类业务事件插入凭证定义记录
-- h_sql 留空，由财务人员后续配置具体凭证模板

INSERT INTO vc_voucher_def (id, name, type, erp_type, biz_event_type, status, deleted, illustration, create_time)
VALUES
(1, '自营采购入库', 0, 'NC', 'SELF_PURCHASE_IN', 1, 0, '借：库存商品/进项税 | 贷：应付账款', NOW()),
(2, '自营销售确认', 0, 'NC', 'SELF_SALES_CONFIRM', 1, 0, '借：银行/应收 | 贷：主营业务收入/销项税', NOW()),
(3, '自营成本结转', 0, 'NC', 'SELF_COST_CARRY_FORWARD', 1, 0, '借：主营业务成本 | 贷：库存商品', NOW()),
(4, '联营月结确认', 0, 'NC', 'JOINT_MONTHLY_SETTLE', 1, 0, '借：应收账款-商户(扣点) | 贷：主营业务收入-扣点', NOW()),
(5, '联营销售款代收', 0, 'NC', 'JOINT_SALES_COLLECT', 1, 0, '借：银行 | 贷：应付账款-商户(销售款)', NOW()),
(6, '租赁统一收银', 0, 'NC', 'LEASE_SALES_COLLECT', 1, 0, '借：银行 | 贷：应付账款-商户', NOW()),
(7, '租赁租金账单', 0, 'NC', 'LEASE_RENT_BILL', 1, 0, '借：应收账款-商户 | 贷：主营业务收入-租金', NOW()),
(8, '应付方付款', 0, 'NC', 'PAYMENT_OUT', 1, 0, '借：应付账款 | 贷：银行', NOW()),
(9, '应收方收款', 0, 'NC', 'PAYMENT_IN', 1, 0, '借：银行 | 贷：应收账款', NOW()),
(10, '库存盘亏/盘盈', 0, 'NC', 'STOCK_ADJUSTMENT', 1, 0, '借：待处理财产损溢 | 贷：库存商品', NOW()),
(11, '暂估成本调整', 0, 'NC', 'ESTIMATED_COST_ADJUST', 1, 0, '借/贷：主营业务成本 | 暂估应付', NOW()),
(12, '进项发票收票', 0, 'NC', 'INPUT_INVOICE_RECEIVED', 1, 0, '勾稽至应付账款（不直接产生凭证）', NOW())
ON DUPLICATE KEY UPDATE illustration = VALUES(illustration);
