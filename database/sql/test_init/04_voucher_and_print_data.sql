-- ============================================
-- 凭证定义、 打印模板 & 工作流业务配置
-- 源数据库: mall_manage_system
-- 目标数据库: mall_manage_system_test
-- ============================================

USE mall_manage_system_test;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================
-- Table: vc_voucher_def (凭证定义)
-- ============================================
INSERT INTO vc_voucher_def (id, `name`, `type`, erp_type, h_sql, auto_cast, cast_day, cast_hour, channel_id, illustration, `status`, group_field, deleted, create_by, create_time, update_by, update_time, remark) VALUES (2039933960189325314, '日销售收入', 0, 'NC', '', 0, NULL, NULL, NULL, NULL, 1, 'VG', 0, 'admin', '2026-04-03 13:12:11', 'admin', '2026-04-03 13:12:11', NULL);

INSERT INTO vc_voucher_def (id, `name`, `type`, erp_type, h_sql, auto_cast, cast_day, cast_hour, channel_id, illustration, `status`, group_field, deleted, create_by, create_time, update_by, update_time, remark) VALUES (2039896707241029633, '2121', 0, 'NC', '2121', 0, NULL, NULL, NULL, NULL, NULL, 0, 1, NULL, 0, 'admin', '2026-04-03 10:44:09', 'admin', '2026-04-03 10:44:09', NULL);

-- ============================================
-- Table: vc_entry_def (凭证分录定义)
-- ============================================
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, subject_name, summary, vc_sql, sql_type, deleted, create_by, create_time, update_by, update_time, remark) VALUES (2039933960453566465, 2039933960189325314, 1, '银行存款', 0, '1002', NULL, '日销售收入-银行存款', 'select * from dual', 'S', 0, 'admin', '2026-04-03 13:12:11', 'admin', '2026-04-03 13:12:11', NULL);
INSERT INTO vc_entry_def (id, voucher_id, entry_inx, entry_name, debit_credit, subject, subject_name, summary, vc_sql, sql_type, deleted, create_by, create_time, update_by, update_time, remark) VALUES (2039933960713613313, 2039933960189325314, 2, '日销售', 0, '212101', NULL, '日销售收入', 'select * from dual', 'S', 0, 'admin', '2026-04-03 13:12:11', 'admin', '2026-04-03 13:12:11', NULL);
-- ============================================
-- Table: vc_field_def (凭证字段定义) - 36 rows
-- ============================================
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (1, 'NC',  'billtype', 1, 1, 0, '凭证类型', 0, 'system', '2026-04-02 19:58:29', NULL, NULL, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (2, 'NC'  'isexchange', 2, 1, 0, '交易类型', 0, 'system', '2026-04-02 19:58:29', NULL, NULL, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (3, 'NC'  'filename', 3, 0, 0, '文件名', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (4, 'NC'  'receiver', 4, 0, 0, '收款人', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (5, 'NC'  'sender', 5, 0, 0, '付款人', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (6, 'NC'  'roottag', 6, 0, 0, '根标签', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (7, 'NC'  'proc', 7, 1, 0, '处理过程(增加/更新删除)', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (8, 'NC'  'operationcode', 8, 1, 0, '操作代码', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (10, 'NC'  'voucherkind', 1, 1, 0, '凭证字(收/付/转)', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (11, 'NC'  'year', 2, 1, 0, '年份', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (12, 'NC'  'period', 3, 1, 0, '会计期间', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (13, 'NC'  'prepareddate', 4, 1, 0, '制单日期', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (14, 'NC'  'startday', 5, 0, 0, '开始日期', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (15, 'NC'  'endday', 6, 0, 0, '结束日期', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (16, 'NC'  'explanation', 7, 1, 0, '凭证头摘要', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (17, 'NC'  'maker', 8, 1, 0, '制单人', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (18, 'NC'  'issuer', 9, 0, 0, '复核签章', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (19, 'NC'  'cashier', 10, 1, 0, '出纳', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (20, 'NC'  'checker', 11, 0, 0, '审核人', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (21, 'NC'  'voucher_no', 12, 1, 0, '凭证号', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (22, 'NC'  'quantity', 12, 1, 0, '数量', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (23, 'NC'  'unitprice', 12, 1, 0, '单价', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (24, 'NC'  'amount', 12, 1, 0, '金额', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (25, 'NC'  'taxrate', 12, 1, 0, '税率', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (26, 'NC'  'taxamount', 12, 1, 0, '税额', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (27, 'NC'  'totalamount', 12, 1, 0, '价税合计', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (28, 'NC'  'settlementtype', 12, 1, 0, '结算方式', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (29, 'NC'  'remark', 12, 1, 0, '备注', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (30, 'NC'  'direction', 12, 1, 0, '方向(借/贷)', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (31, 'NC'  'accountcode', 12, 1, 0, '科目编码', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (32, 'NC'  'accountname', 12, 1, 0, '科目名称', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (33, 'NC'  'summary', 12, 1, 0, '摘要', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (34, 'NC'  'vc_sql', 12, 1, 0, '取值SQL', 0, 'system', '2026-04-02 19:58:29', NULL, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (35, 'NC'  'sql_type', 12, 1, 0, 'SQL类型', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
INSERT INTO vc_field_def (id, erp_type, `name`, seq, display, `type`, illustration, deleted, create_by, create_time, update_by, update_time, remark) VALUES (36, 'NC'  'entryindex', 12, 1, 0, '分录序号', 0, 'system', '2026-04-02 19:58:29', None, None, NULL);
-- ============================================
-- Table: wf_business_process (工作流业务流程配置)
-- ============================================
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time, sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (1, 'CONTRACT', '租赁合同', 38001, 'contract-approval', '租赁合同审批', 'SUBmits', NULL, 1, NULL, NULL, NULL, 1, '2026-03-03 17:47:33', '', '2026-03-03 17:47:33');
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time, sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (2, 'CONTRACT_RENEWAL', '租赁合同续签', 2028699126599213058, 'contract-xq', '租赁合同续签审批', 'submits', NULL, 1, NULL, NULL, NULL, 2, '2026-03-03 17:47:33', '', '2026-03-03 17:47:33');
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time, sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (3, 'INTENTION', '商户意向', NULL, 'intention-submit', '意向提交审批', 'submits', NULL, 1, NULL, NULL, NULL, 3, '2026-03-03 17:47:33', '', '2026-03-03 17:47:33');
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time, sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (4, 'CONTRACT_TERMINATION', '商户退租', 55001, 'contract-termination-approval', '退租审批', 'submits', NULL, 1, NULL, NULL, NULL, 4, '2026-03-03 17:47:33', '', '2026-03-03 17:47:33');
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time, sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (5, 'JOINT_CONTRACT_NEW', '联营合同新签', 2099999999999000002, 'joint-contract-approval', '联营合同新签审批', 'submits', NULL, 1, NULL, NULL, NULL, 5, '2026-03-31 20:23:31', '', '2026-03-31 20:23:31');
INSERT INTO wf_business_process (id, business_type, business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time? sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (6, 'BILL', '账单确认', 2099999999999000001, 'BILL_CONFIRM_TWO_LEVEL', '账单两级确认', 'submits', NULL, 1, NULL, NULL, NULL, 6, '2026-03-31 21:03:12', '', '2026-03-31 21:03:12');
INSERT INTO wf_business_process (id, business_type` business_type_name, process_definition_id, process_key, process_name, trigger_event, trigger_condition, auto_start, callback_class, priority, effective_start_time, effective_end_time, sort_order, status, deleted, create_by, create_time? update_by, update_time) VALUES (7, 'RENOVATION', '装修审批', NULL, 'renovation-approval', '装修审批', 'submits', NULL, 1, NULL, NULL, NULL, 7, '2026-04-01 08:00:00', '', '2026-04-01 08:00:00');

SET FOREIGN_KEY_CHECKS = 1;
