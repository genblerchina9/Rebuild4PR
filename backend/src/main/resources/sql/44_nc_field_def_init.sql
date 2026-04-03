-- NC凭证字段定义初始化数据
-- type: 0=ufinterface根节点, 1=凭证头, 2=辅助账, 3=分录其他字段
-- display: 1=显示, 0=隐藏

INSERT INTO vc_field_def (id, erp_type, name, seq, display, type, illustration, deleted, create_by, create_time) VALUES
-- type 0: ufinterface根节点字段
(1, 'NC', 'billtype', 1, 1, 0, '单据类型编码', 0, 'system', NOW()),
(2, 'NC', 'isexchange', 2, 1, 0, '是否交换', 0, 'system', NOW()),
(3, 'NC', 'filename', 3, 0, 0, '文件名', 0, 'system', NOW()),
(4, 'NC', 'receiver', 4, 0, 0, '接收方', 0, 'system', NOW()),
(5, 'NC', 'sender', 5, 0, 0, '发送方', 0, 'system', NOW()),
(6, 'NC', 'roottag', 6, 0, 0, '根节点标签', 0, 'system', NOW()),
(7, 'NC', 'proc', 7, 1, 0, '处理类型(add/update/delete)', 0, 'system', NOW()),
(8, 'NC', 'operationcode', 8, 1, 0, '操作代码', 0, 'system', NOW()),

-- type 1: 凭证头字段
(10, 'NC', 'voucherkind', 1, 1, 1, '凭证类别(记/收/付/转)', 0, 'system', NOW()),
(11, 'NC', 'year', 2, 1, 1, '会计年度', 0, 'system', NOW()),
(12, 'NC', 'period', 3, 1, 1, '会计期间', 0, 'system', NOW()),
(13, 'NC', 'prepareddate', 4, 1, 1, '制单日期', 0, 'system', NOW()),
(14, 'NC', 'startday', 5, 0, 1, '开始日期', 0, 'system', NOW()),
(15, 'NC', 'endday', 6, 0, 1, '结束日期', 0, 'system', NOW()),
(16, 'NC', 'explanation', 7, 1, 1, '凭证头摘要', 0, 'system', NOW()),
(17, 'NC', 'maker', 8, 1, 1, '制单人', 0, 'system', NOW()),
(18, 'NC', 'issuer', 9, 0, 1, '出纳签章', 0, 'system', NOW()),
(19, 'NC', 'cashier', 10, 1, 1, '出纳', 0, 'system', NOW()),
(20, 'NC', 'checker', 11, 0, 1, '审核人', 0, 'system', NOW()),
(21, 'NC', 'voucher_no', 12, 1, 1, '凭证号', 0, 'system', NOW()),
(22, 'NC', 'attachment', 13, 1, 1, '附单据数', 0, 'system', NOW()),
(23, 'NC', 'signflag', 14, 0, 1, '签字标志', 0, 'system', NOW()),

-- type 2: 辅助账字段
(30, 'NC', 'pk_Checktype', 1, 1, 2, '核算类型编码', 0, 'system', NOW()),
(31, 'NC', 'pk_Checkvalue', 2, 1, 2, '核算值编码', 0, 'system', NOW()),
(32, 'NC', 'checktypename', 3, 0, 2, '核算类型名称', 0, 'system', NOW()),
(33, 'NC', 'checkvaluename', 4, 0, 2, '核算值名称', 0, 'system', NOW()),

-- type 3: 分录其他字段
(40, 'NC', 'detailindex', 1, 1, 3, '分录序号', 0, 'system', NOW()),
(41, 'NC', 'explanation', 2, 1, 3, '分录摘要', 0, 'system', NOW()),
(42, 'NC', 'subjectcode', 3, 1, 3, '科目编码', 0, 'system', NOW()),
(43, 'NC', 'subjectname', 4, 1, 3, '科目名称', 0, 'system', NOW()),
(44, 'NC', 'debitamount', 5, 1, 3, '借方金额', 0, 'system', NOW()),
(45, 'NC', 'creditamount', 6, 1, 3, '贷方金额', 0, 'system', NOW()),
(46, 'NC', 'priceptype', 7, 0, 3, '单价类型', 0, 'system', NOW()),
(47, 'NC', 'localdebitamount', 8, 0, 3, '本币借方金额', 0, 'system', NOW()),
(48, 'NC', 'localcreditamount', 9, 0, 3, '本币贷方金额', 0, 'system', NOW()),
(49, 'NC', 'group_value', 10, 0, 3, '分组字段值(用于分组上传)', 0, 'system', NOW());
