-- =============================================
-- 通知模板配置表
-- 将硬编码模板迁移到数据库动态管理
-- =============================================

-- 1. 建表
CREATE TABLE IF NOT EXISTS `sys_notification_template` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `template_key` varchar(100) NOT NULL COMMENT '模板标识(全局唯一)',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称(显示用)',
  `type` varchar(20) NOT NULL COMMENT 'BUSINESS/APPROVAL/SYSTEM',
  `title_pattern` varchar(200) NOT NULL COMMENT '标题模板',
  `content_pattern` varchar(500) NOT NULL COMMENT '内容模板',
  `link_pattern` varchar(200) DEFAULT NULL COMMENT '链接模板',
  `recipient_roles` varchar(500) DEFAULT NULL COMMENT '收件角色,逗号分隔',
  `notify_creator` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否通知创建人',
  `priority` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'HIGH/NORMAL/LOW',
  `biz_type` varchar(50) NOT NULL COMMENT '业务类型',
  `channels` varchar(100) DEFAULT 'IN_APP' COMMENT '渠道,逗号分隔',
  `description` varchar(500) DEFAULT NULL COMMENT '描述',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '0停用 1启用',
  `is_system` tinyint(1) NOT NULL DEFAULT '0' COMMENT '系统内置(不可删)',
  `sort_order` int(11) DEFAULT '0',
  `create_by` varchar(64) DEFAULT NULL,
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_by` varchar(64) DEFAULT NULL,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(1) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_template_key` (`template_key`),
  KEY `idx_biz_type` (`biz_type`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知模板配置表';

-- 2. 清理旧数据并重新迁移（避免重复执行报错）
DELETE FROM `sys_notification_template` WHERE 1=1;

-- 3. 迁移现有模板数据（从NotificationTemplateRegistry.java提取）
INSERT INTO `sys_notification_template`
(`template_key`, `template_name`, `type`, `title_pattern`, `content_pattern`, `link_pattern`,
 `recipient_roles`, `notify_creator`, `priority`, `biz_type`, `channels`, `description`, `status`, `is_system`, `sort_order`)
VALUES
-- ===== 合同相关 =====
('CONTRACT_SUBMITTED', '合同待审批', 'APPROVAL', '合同待审批 - {bizNo}', '合同 {bizNo} 已提交审批，请及时处理', '/contract/rent?id={bizId}', 'admin', 0, 'NORMAL', 'CONTRACT', 'IN_APP', '合同提交审批时通知管理员', 1, 1, 10),
('CONTRACT_APPROVED', '合同审批通过', 'BUSINESS', '合同审批通过 - {bizNo}', '合同 {bizNo} 已通过审批', '/contract/rent?id={bizId}', 'finance_manager', 1, 'NORMAL', 'CONTRACT', 'IN_APP', '合同审批通过后通知财务经理和创建人', 1, 1, 11),
('CONTRACT_REJECTED', '合同审批驳回', 'APPROVAL', '合同审批驳回 - {bizNo}', '合同 {bizNo} 审批被驳回，原因：{comment}', '/contract/rent?id={bizId}', NULL, 1, 'NORMAL', 'CONTRACT', 'IN_APP', '合同审批驳回时通知创建人', 1, 1, 12),
('OVERDUE_CONTRACT', '合同已逾期', 'SYSTEM', '合同已逾期 - {bizNo}', '合同 {bizNo} 已过期，请及时处理续约或清退事宜', '/contract/rent?id={bizId}', 'recruitment_manager', 0, 'HIGH', 'CONTRACT', 'IN_APP', '定时任务检测合同逾期', 1, 1, 13),
('EXPIRING_CONTRACT', '合同即将到期', 'SYSTEM', '合同即将到期 - {bizNo}', '合同 {bizNo} 即将到期，请提前安排续约事宜', '/contract/rent?id={bizId}', 'recruitment_manager', 0, 'NORMAL', 'CONTRACT', 'IN_APP', '定时任务检测合同即将到期', 1, 1, 14),
('EXIT_SUBMITTED', '退场申请待审批', 'APPROVAL', '退场申请待审批 - {bizNo}', '退场申请 {bizNo} 已提交审批，请及时处理', '/contract/rent?tab=termination', 'admin,recruitment_manager', 0, 'NORMAL', 'CONTRACT', 'IN_APP', '退场申请提交时通知', 1, 1, 15),
('EXIT_APPROVED', '退场审批通过', 'BUSINESS', '退场审批通过 - {bizNo}', '退场申请 {bizNo} 已全部审批通过，合同已终止', '/contract/rent?tab=termination', 'finance_manager,recruitment_manager', 1, 'NORMAL', 'CONTRACT', 'IN_APP', '退场审批通过时通知', 1, 1, 16),
('EXIT_REJECTED', '退场审批驳回', 'APPROVAL', '退场审批驳回 - {bizNo}', '退场申请 {bizNo} 审批被驳回，原因：{comment}', '/contract/rent?tab=termination', NULL, 1, 'NORMAL', 'CONTRACT', 'IN_APP', '退场审批驳回时通知创建人', 1, 1, 17),
('MERCHANT_ACCOUNT_CREATED', '商户账号已开通', 'SYSTEM', '商户账号已开通', '您的商户账号已开通，请使用微信小程序扫码登录。合同编号：{bizNo}', '/profile', NULL, 0, 'HIGH', 'CONTRACT', 'IN_APP', '商户账号创建成功通知', 1, 1, 18),
('TERMINATION_NOTIFY', '退场通知（商户侧）', 'BUSINESS', '退场通知 - {bizNo}', '您的铺位已发起退场流程（编号：{bizNo}），请关注退场进度', '/pagesOperation/termination/detail?id={bizId}', NULL, 0, 'HIGH', 'CONTRACT', 'IN_APP,MINI_APP', '退场发起时通知商户', 1, 1, 19),
('TERMINATION_PROGRESS', '退场进度更新（商户侧）', 'BUSINESS', '退场进度更新 - {bizNo}', '退场申请 {bizNo} 审批进度已更新，请查看最新状态', '/pagesOperation/termination/detail?id={bizId}', NULL, 0, 'NORMAL', 'CONTRACT', 'IN_APP,MINI_APP', '退场进度更新时通知商户', 1, 1, 20),
('TERMINATION_COMPLETED', '退场已完成（商户侧）', 'BUSINESS', '退场已完成 - {bizNo}', '退场申请 {bizNo} 已全部审批通过，请配合完成物品交还', '/pagesOperation/termination/detail?id={bizId}', NULL, 0, 'HIGH', 'CONTRACT', 'IN_APP,MINI_APP', '退场完成时通知商户', 1, 1, 21),

-- ===== 账单相关 =====
('VOUCHER_SUBMITTED', '付款凭证待处理', 'BUSINESS', '新付款凭证待处理 - {bizNo}', '商户提交了付款凭证（{bizNo}），请及时审核', '/payment/voucher/pending', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', '付款凭证提交时通知', 1, 1, 30),
('BILL_OVERDUE_BATCH', '逾期账单更新', 'SYSTEM', '逾期账单更新', '系统检测到新增逾期账单，请及时催收处理', '/payment/billing?status=OVERDUE', 'finance_manager', 0, 'HIGH', 'BILLING', 'IN_APP', '定时任务检测逾期账单', 1, 1, 31),
('BILL_CONFIRMED', '账单已确认', 'BUSINESS', '账单已确认 - {bizNo}', '账单 {bizNo} 已确认，请及时安排收款', '/payment/billing?id={bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', '账单确认时通知财务', 1, 1, 32),
('BILL_READY_FOR_CONFIRM', '账单待确认', 'BUSINESS', '账单待确认 - {bizNo}', '您有新的账单需要确认，请及时查看', '/payment/bill?id={bizId}', NULL, 1, 'NORMAL', 'BILLING', 'IN_APP', '账单生成后通知创建人确认', 1, 1, 33),
('BILL_REJECTED', '账单审批驳回', 'APPROVAL', '账单审批驳回 - {bizNo}', '账单 {bizNo} 审批被驳回，请修改后重新提交', '/bill/detail/{bizId}', NULL, 1, 'NORMAL', 'BILLING', 'IN_APP', '账单审批驳回时通知创建人', 1, 1, 34),
('BILL_MERCHANT_CONFIRMED', '商户已确认账单', 'BUSINESS', '商户已确认账单 - {bizNo}', '账单 {bizNo} 商户已确认，请及时安排收款', '/payment/billing?id={bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', '商户确认账单后通知财务', 1, 1, 35),
('BILL_OPERATION_APPROVED', '账单待财务审批', 'APPROVAL', '账单待财务审批 - {bizNo}', '账单 {bizNo} 营运审批已通过，请财务经理审核', '/bill/detail/{bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', '营运审批通过后通知财务', 1, 1, 36),
('BILL_APPROVED', '账单审批通过', 'BUSINESS', '账单审批通过 - {bizNo}', '账单 {bizNo} 已通过审批', '/payment/billing?id={bizId}', NULL, 1, 'NORMAL', 'BILLING', 'IN_APP', '账单审批通过时通知创建人', 1, 1, 37),
('INVOICE_REQUEST_SUBMITTED', '开票申请待审批', 'APPROVAL', '开票申请待审批 - {bizNo}', '开票申请 {bizNo} 已提交，请及时处理', '/payment/invoice/request?id={bizId}', 'finance_manager', 0, 'NORMAL', 'BILLING', 'IN_APP', '开票申请提交时通知', 1, 1, 38),
('INVOICE_ISSUED', '发票已开具', 'BUSINESS', '发票已开具 - {bizNo}', '发票 {bizNo} 已开具，请注意查收', '/payment/invoice/record?id={bizId}', NULL, 1, 'HIGH', 'BILLING', 'IN_APP', '发票开具后通知创建人', 1, 1, 39),
('OVERDUE_BILL', '账单已逾期', 'SYSTEM', '账单已逾期 - {bizNo}', '账单 {bizNo} 已逾期，请及时催收', '/payment/billing?id={bizId}', 'finance_manager', 0, 'HIGH', 'BILLING', 'IN_APP', '定时任务检测账单逾期', 1, 1, 40),
('METER_READING_ABNORMAL', '抄表异常', 'SYSTEM', '抄表异常 - {bizNo}', '仪表 {bizNo} 抄表数据异常，请及时核查', '/operation/utility/reading', 'operation_manager', 0, 'HIGH', 'BILLING', 'IN_APP', '抄表数据异常时通知', 1, 1, 41),
('SALES_REMIND', '销售日报填报提醒', 'SYSTEM', '销售日报填报提醒', '请及时填报今日销售数据', '/pagesOperation/sales/index', NULL, 0, 'NORMAL', 'BILLING', 'IN_APP,MINI_APP', '定时任务提醒商户填报销售', 1, 1, 42),
('SALES_APPROVED', '销售数据已通过', 'BUSINESS', '销售数据已通过 - {bizNo}', '您提交的销售数据（{bizNo}）已审核通过', '/pagesOperation/sales/detail?id={bizId}', NULL, 1, 'NORMAL', 'BILLING', 'IN_APP,MINI_APP', '销售数据审核通过时通知商户', 1, 1, 43),
('SALES_REJECTED', '销售数据被驳回', 'BUSINESS', '销售数据被驳回 - {bizNo}', '您提交的销售数据（{bizNo}）被驳回，请修改后重新提交。原因：{comment}', '/pagesOperation/sales/detail?id={bizId}', NULL, 1, 'NORMAL', 'BILLING', 'IN_APP,MINI_APP', '销售数据驳回时通知商户', 1, 1, 44),

-- ===== 装修/开业筹备相关 =====
('RENOVATION_BLUEPRINT_SUBMITTED', '装修图纸待审核', 'APPROVAL', '装修图纸待审核 - {bizNo}', '{bizNo} 已提交装修图纸，请及时审核', '/operation/renovation?id={bizId}', 'operation_manager', 0, 'NORMAL', 'RENOVATION', 'IN_APP', '装修图纸提交时通知', 1, 1, 50),
('RENOVATION_BLUEPRINT_APPROVED', '装修图纸审核通过', 'BUSINESS', '装修图纸审核通过 - {bizNo}', '{bizNo} 装修图纸审核通过，可申请核准进场', '/operation/renovation?id={bizId}', NULL, 1, 'NORMAL', 'RENOVATION', 'IN_APP', '装修图纸审核通过时通知创建人', 1, 1, 51),
('RENOVATION_BLUEPRINT_REJECTED', '装修图纸审核驳回', 'BUSINESS', '装修图纸审核驳回 - {bizNo}', '{bizNo} 装修图纸审核未通过，请修改后重新提交', '/operation/renovation?id={bizId}', NULL, 1, 'NORMAL', 'RENOVATION', 'IN_APP', '装修图纸审核驳回时通知创建人', 1, 1, 52),
('RENOVATION_ENTRY_APPROVED', '进场核准通过', 'BUSINESS', '进场核准通过 - {bizNo}', '{bizNo} 已核准进场，装修工程正式启动', '/operation/renovation?id={bizId}', 'operation_manager', 0, 'NORMAL', 'RENOVATION', 'IN_APP', '进场核准通过时通知', 1, 1, 53),
('RENOVATION_INSPECTION_PASSED', '装修验收通过', 'BUSINESS', '装修验收通过 - {bizNo}', '{bizNo} 装修验收通过，进入待开业状态', '/operation/renovation?id={bizId}', 'operation_manager', 0, 'NORMAL', 'RENOVATION', 'IN_APP', '装修验收通过时通知', 1, 1, 54),
('RENOVATION_INSPECTION_FAILED', '装修验收驳回', 'BUSINESS', '装修验收驳回 - {bizNo}', '{bizNo} 装修验收未通过，请整改后重新提交验收', '/operation/renovation?id={bizId}', 'operation_manager', 0, 'NORMAL', 'RENOVATION', 'IN_APP', '装修验收驳回时通知', 1, 1, 55),
('RENOVATION_OPENED', '确认开业', 'BUSINESS', '确认开业 - {bizNo}', '{bizNo} 已确认开业', '/operation/renovation?id={bizId}', 'operation_manager,recruitment_manager', 0, 'NORMAL', 'RENOVATION', 'IN_APP', '确认开业时通知', 1, 1, 56),
('OVERDUE_RENOVATION', '装修逾期', 'SYSTEM', '装修逾期 - {bizNo}', '{bizNo} 装修已逾期，请督促施工方加快进度', '/operation/renovation?id={bizId}', 'operation_manager', 0, 'HIGH', 'RENOVATION', 'IN_APP', '定时任务检测装修逾期', 1, 1, 57),
('MERCHANT_FEATURE_UNLOCKED', '功能已解锁', 'SYSTEM', '功能已解锁 - 铺位已开业', '您的铺位已确认开业，销售填报、账单查询等功能已解锁', '/', NULL, 0, 'NORMAL', 'RENOVATION', 'IN_APP,MINI_APP', '开业后功能解锁通知商户', 1, 1, 58),

-- ===== 意向确认相关 =====
('INTENTION_SUBMITTED', '意向确认待审核', 'APPROVAL', '意向确认待审核 - {bizNo}', '意向 {bizNo} 已提交审核，请及时处理', '/merchant/intention?id={bizId}', 'admin,recruitment_manager', 0, 'NORMAL', 'INTENTION', 'IN_APP', '意向确认提交时通知', 1, 1, 60),
('INTENTION_CONFIRMED', '意向确认通过', 'APPROVAL', '意向确认通过 - {bizNo}', '意向 {bizNo} 已通过审核确认', '/merchant/intention?id={bizId}', NULL, 1, 'NORMAL', 'INTENTION', 'IN_APP', '意向确认通过时通知创建人', 1, 1, 61),
('INTENTION_REJECTED', '意向确认驳回', 'APPROVAL', '意向确认驳回 - {bizNo}', '意向 {bizNo} 审核被驳回', '/merchant/intention?id={bizId}', NULL, 1, 'NORMAL', 'INTENTION', 'IN_APP', '意向确认驳回时通知创建人', 1, 1, 62),
('EXPIRING_INTENTION', '意向即将到期', 'SYSTEM', '意向即将到期 - {bizNo}', '意向 {bizNo} 即将到期，请及时跟进', '/merchant/intention?id={bizId}', 'recruitment_manager', 0, 'NORMAL', 'INTENTION', 'IN_APP', '定时任务检测意向即将到期', 1, 1, 63),

-- ===== 工作流任务通知 =====
('WORKFLOW_TASK_ASSIGNED', '新待办任务', 'APPROVAL', '新待办任务 - {bizNo}', '您有一个新的审批任务：{bizNo}，请及时处理', '/workflow/todo', NULL, 0, 'NORMAL', 'TASK', 'IN_APP', '工作流任务分配时通知', 1, 1, 70),

-- ===== 工单管理 =====
('WORK_ORDER_CREATED', '新工单', 'BUSINESS', '新工单 - {bizNo}', '工单 {bizNo} 已创建，请及时安排处理', '/tenant/workorder?id={bizId}', 'property_supervisor', 0, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单创建时通知', 1, 1, 80),
('WORK_ORDER_ASSIGNED', '工单已派单', 'BUSINESS', '工单已派单 - {bizNo}', '工单 {bizNo} 已指派给您，请及时处理', '/tenant/workorder?id={bizId}', NULL, 0, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单派单时通知处理人', 1, 1, 81),
('WORK_ORDER_ACCEPTED', '工单已接单', 'BUSINESS', '工单已接单 - {bizNo}', '工单 {bizNo} 已被处理人接单', '/tenant/workorder?id={bizId}', NULL, 1, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单接单时通知创建人', 1, 1, 82),
('WORK_ORDER_COMPLETED', '工单处理完成', 'BUSINESS', '工单处理完成 - {bizNo}', '工单 {bizNo} 已处理完成，等待验收', '/tenant/workorder?id={bizId}', 'property_supervisor', 1, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单完成时通知', 1, 1, 83),
('WORK_ORDER_VERIFIED', '工单验收通过', 'BUSINESS', '工单验收通过 - {bizNo}', '工单 {bizNo} 已验收通过', '/tenant/workorder?id={bizId}', NULL, 1, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单验收通过时通知创建人', 1, 1, 84),
('WORK_ORDER_URGED', '工单催办', 'SYSTEM', '工单催办 - {bizNo}', '工单 {bizNo} 收到催办，请尽快处理', '/tenant/workorder?id={bizId}', NULL, 0, 'HIGH', 'WORK_ORDER', 'IN_APP', '工单催办时通知处理人', 1, 1, 85),
('WORK_ORDER_OVERDUE', '工单超时', 'SYSTEM', '工单超时 - {bizNo}', '工单 {bizNo} 已超过截止时间，请尽快处理', '/tenant/workorder?id={bizId}', 'property_supervisor', 0, 'HIGH', 'WORK_ORDER', 'IN_APP', '定时任务检测工单超时', 1, 1, 86),
('WORK_ORDER_CLOSED', '工单已关闭', 'SYSTEM', '工单已关闭 - {bizNo}', '工单 {bizNo} 已被关闭', '/tenant/workorder?id={bizId}', NULL, 0, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单关闭时通知', 1, 1, 87),
('WORK_ORDER_APPROVED', '工单审批通过', 'APPROVAL', '工单审批通过 - {bizNo}', '工单 {bizNo} 已通过审批，即将自动派单', '/tenant/workorder?id={bizId}', NULL, 1, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单审批通过时通知创建人', 1, 1, 88),
('WORK_ORDER_REJECTED', '工单审批驳回', 'APPROVAL', '工单审批驳回 - {bizNo}', '工单 {bizNo} 审批被驳回', '/tenant/workorder?id={bizId}', NULL, 1, 'NORMAL', 'WORK_ORDER', 'IN_APP', '工单审批驳回时通知创建人', 1, 1, 89);

-- 4. 清理旧菜单数据并重新添加（避免重复执行报错）
DELETE FROM `sys_menu` WHERE id BETWEEN 2100 AND 2105;

-- 5. 添加菜单（系统管理 > 通知模板）
-- 先查询系统管理菜单的ID
SET @system_menu_id = (SELECT id FROM `sys_menu` WHERE `menu_name` = '系统管理' AND `menu_type` = 'M' LIMIT 1);

-- 插入通知模板菜单（使用固定ID 2100-2105，避免与现有菜单冲突）
-- 注意：visible=1 表示显示，status=1 表示正常
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES (2100, '通知模板', @system_menu_id, 6, 'notificationTemplate', 'system/notificationTemplate/index', 'C', 1, 1, 'system:notificationTemplate:list', 'Bell', 'admin', NOW(), '', NULL, '通知模板配置菜单');

-- 添加按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(2101, '通知模板查询', 2100, 1, '', NULL, 'F', 1, 1, 'system:notificationTemplate:query', '#', 'admin', NOW(), '', NULL, ''),
(2102, '通知模板新增', 2100, 2, '', NULL, 'F', 1, 1, 'system:notificationTemplate:add', '#', 'admin', NOW(), '', NULL, ''),
(2103, '通知模板修改', 2100, 3, '', NULL, 'F', 1, 1, 'system:notificationTemplate:edit', '#', 'admin', NOW(), '', NULL, ''),
(2104, '通知模板删除', 2100, 4, '', NULL, 'F', 1, 1, 'system:notificationTemplate:remove', '#', 'admin', NOW(), '', NULL, ''),
(2105, '通知模板导出', 2100, 5, '', NULL, 'F', 1, 1, 'system:notificationTemplate:export', '#', 'admin', NOW(), '', NULL, '');

-- 4. 给admin角色分配通知模板管理权限（假设admin角色ID为1）
-- INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
-- SELECT 1, id FROM `sys_menu` WHERE `perms` LIKE 'system:notificationTemplate:%' OR `menu_name` = '通知模板';
