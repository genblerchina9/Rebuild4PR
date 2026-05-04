-- =============================================================
-- Phase 0-D · Task 2
-- 预注册 §2.8 的 12 类业务事件凭证定义模板
-- status=0（停用），分录 SQL 为占位符，待 Phase 1~3 实际接入时替换
-- 注意：biz_event_type 必须与 VoucherEventType 枚举值完全一致
-- =============================================================

-- 1. 自营采购入库
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400001, '自营采购入库凭证', 0, 'NC', 0, 0, NULL, 'SELF_PURCHASE_IN', '借：库存商品/进项税 | 贷：应付账款', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400011, 2039933960189400001, 1, '借-库存商品', 0, '1405', '采购入库', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400012, 2039933960189400001, 2, '借-进项税', 0, '22210101', '采购进项税', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400013, 2039933960189400001, 3, '贷-应付账款', 1, '2202', '采购应付', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 2. 自营销售确认
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400002, '自营销售确认凭证', 0, 'NC', 0, 0, NULL, 'SELF_SALES_CONFIRM', '借：银行/应收 | 贷：主营业务收入/销项税', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400021, 2039933960189400002, 1, '借-银行/应收', 0, '1002', '销售收款', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400022, 2039933960189400002, 2, '贷-主营业务收入', 1, '6001', '销售收入', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400023, 2039933960189400002, 3, '贷-销项税', 1, '22210105', '销售销项税', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 3. 自营销售出库（成本结转）
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400003, '自营销售成本结转凭证', 0, 'NC', 0, 0, NULL, 'SELF_COST_CARRY_FORWARD', '借：主营业务成本 | 贷：库存商品', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400031, 2039933960189400003, 1, '借-主营业务成本', 0, '6401', '成本结转', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400032, 2039933960189400003, 2, '贷-库存商品', 1, '1405', '出库结转', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 4. 联营月结确认
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400004, '联营月结确认凭证', 0, 'NC', 0, 0, NULL, 'JOINT_MONTHLY_SETTLE', '借：应收账款-商户(扣点) | 贷：主营业务收入-扣点', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400041, 2039933960189400004, 1, '借-应收账款-商户', 0, '1122', '联营扣点应收', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400042, 2039933960189400004, 2, '贷-主营业务收入-扣点', 1, '6001', '联营扣点收入', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 5. 联营销售款代收
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400005, '联营销售款代收凭证', 0, 'NC', 0, 0, NULL, 'JOINT_SALES_COLLECT', '借：银行 | 贷：应付账款-商户(销售款)', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400051, 2039933960189400005, 1, '借-银行', 0, '1002', '代收销售款', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400052, 2039933960189400005, 2, '贷-应付账款-商户', 1, '2202', '应付商户销售款', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 6. 租赁统一收银-代收销售款
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400006, '租赁代收销售款凭证', 0, 'NC', 0, 0, NULL, 'LEASE_SALES_COLLECT', '借：银行 | 贷：应付账款-商户', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400061, 2039933960189400006, 1, '借-银行', 0, '1002', '代收租赁销售款', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400062, 2039933960189400006, 2, '贷-应付账款-商户', 1, '2202', '应付商户款', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 7. 租赁租金账单
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400007, '租赁租金账单凭证', 0, 'NC', 0, 0, NULL, 'LEASE_RENT_BILL', '借：应收账款-商户 | 贷：主营业务收入-租金', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400071, 2039933960189400007, 1, '借-应收账款-商户', 0, '1122', '租金应收', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400072, 2039933960189400007, 2, '贷-主营业务收入-租金', 1, '6001', '租金收入', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 8. 应付方付款
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400008, '应付付款凭证', 0, 'NC', 0, 0, NULL, 'PAYMENT_OUT', '借：应付账款 | 贷：银行', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400081, 2039933960189400008, 1, '借-应付账款', 0, '2202', '付款冲应付', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400082, 2039933960189400008, 2, '贷-银行', 1, '1002', '付款出账', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 9. 应收方收款
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400009, '应收收款凭证', 0, 'NC', 0, 0, NULL, 'PAYMENT_IN', '借：银行 | 贷：应收账款', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400091, 2039933960189400009, 1, '借-银行', 0, '1002', '收款入账', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400092, 2039933960189400009, 2, '贷-应收账款', 1, '1122', '收款冲应收', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 10. 库存盘亏/盘盈
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400010, '库存盘点损溢凭证', 0, 'NC', 0, 0, NULL, 'STOCK_ADJUSTMENT', '借/贷：待处理财产损溢 | 贷/借：库存商品', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400101, 2039933960189400010, 1, '借/贷-待处理财产损溢', 0, '1901', '盘点损溢', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400102, 2039933960189400010, 2, '贷/借-库存商品', 1, '1405', '盘点调整', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 11. 暂估成本调整
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400011, '暂估成本调整凭证', 0, 'NC', 0, 0, NULL, 'ESTIMATED_COST_ADJUST', '借/贷：主营业务成本 | 暂估应付（按差额方向）', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400111, 2039933960189400011, 1, '借/贷-主营业务成本', 0, '6401', '暂估成本调整', 'SELECT 0 AS amount', 'S', 0, NOW());
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400112, 2039933960189400011, 2, '贷/借-暂估应付', 1, '2202', '暂估差额', 'SELECT 0 AS amount', 'S', 0, NOW());

-- 12. 进项发票收票（勾稽，不直接产生凭证，仅注册定义占位）
INSERT INTO vc_voucher_def (id, name, type, erp_type, auto_cast, status, group_field, biz_event_type, illustration, deleted, create_time)
VALUES (2039933960189400012, '进项发票收票凭证', 0, 'NC', 0, 0, NULL, 'INPUT_INVOICE_RECEIVED', '勾稽至应付账款（不直接产生凭证）', 0, NOW());

INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, summary, vc_sql, sql_type, deleted, create_time)
VALUES (2039933960189400121, 2039933960189400012, 1, '占位分录', 0, '2202', '进项发票勾稽', 'SELECT 0 AS amount', 'S', 0, NOW());
