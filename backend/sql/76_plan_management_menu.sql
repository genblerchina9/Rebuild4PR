-- ============================================================
-- 融商智管系统 - 计划管理模块菜单与权限
-- 用途: 创建计划管理菜单及按钮权限
-- ============================================================

USE mall_manage_system;

-- 查询当前最大menu_id
SET @max_id = (SELECT IFNULL(MAX(id), 0) FROM sys_menu);

-- 计划管理目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status)
VALUES (@max_id + 1, '计划管理', 0, 8, '/plan', NULL, 'M', NULL, 'Target', 1, 1);

SET @plan_parent = @max_id + 1;

-- 菜单页面
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status) VALUES
(@max_id + 2,  '年度计划', @plan_parent, 1, 'annual',             'plan/annual/index',              'C', 'plan:annual:list',     'Calendar',        1, 1),
(@max_id + 3,  '季度执行', @plan_parent, 2, 'quarterly',          'plan/quarterly/index',           'C', 'plan:quarterly:list',  'CalendarRange',   1, 1),
(@max_id + 4,  '执行任务', @plan_parent, 3, 'task',               'plan/task/index',                'C', 'plan:task:list',       'ListChecks',      1, 1),
(@max_id + 5,  '招商报表', @plan_parent, 4, 'report-recruitment', 'plan/report/recruitment',       'C', 'plan:kpi:list',        'BarChart3',       1, 1),
(@max_id + 6,  '营运报表', @plan_parent, 5, 'report-operations',  'plan/report/operations',        'C', 'plan:kpi:list',        'TrendingUp',      1, 1),
(@max_id + 7,  '财务报表', @plan_parent, 6, 'report-finance',     'plan/report/finance',           'C', 'plan:kpi:list',        'PieChart',        1, 1),
(@max_id + 8,  '计划调整', @plan_parent, 7, 'adjustment',         'plan/adjustment/index',          'C', 'plan:adjustment:list', 'Sliders',         1, 1),
(@max_id + 9,  '计划复盘', @plan_parent, 8, 'review',             'plan/review/index',              'C', 'plan:review:list',     'ClipboardCheck',  1, 1),
(@max_id + 10, '经营看板', @plan_parent, 9, 'dashboard',          'plan/dashboard/index',           'C', 'plan:dashboard:view',  'LayoutDashboard', 1, 1);

-- 按钮权限 - 年度计划
SET @annual_menu = @max_id + 2;
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status) VALUES
(@max_id + 101, '年度计划查询', @annual_menu, 1, NULL, NULL, 'F', 'plan:annual:query',   NULL, 1, 1),
(@max_id + 102, '年度计划新增', @annual_menu, 2, NULL, NULL, 'F', 'plan:annual:create',  NULL, 1, 1),
(@max_id + 103, '年度计划修改', @annual_menu, 3, NULL, NULL, 'F', 'plan:annual:update',  NULL, 1, 1),
(@max_id + 104, '年度计划删除', @annual_menu, 4, NULL, NULL, 'F', 'plan:annual:delete',  NULL, 1, 1),
(@max_id + 105, '年度计划审批', @annual_menu, 5, NULL, NULL, 'F', 'plan:annual:approve', NULL, 1, 1);

-- 按钮权限 - 执行任务
SET @task_menu = @max_id + 4;
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status) VALUES
(@max_id + 111, '任务查询', @task_menu, 1, NULL, NULL, 'F', 'plan:task:query',  NULL, 1, 1),
(@max_id + 112, '任务新增', @task_menu, 2, NULL, NULL, 'F', 'plan:task:create', NULL, 1, 1),
(@max_id + 113, '任务修改', @task_menu, 3, NULL, NULL, 'F', 'plan:task:update', NULL, 1, 1),
(@max_id + 114, '任务删除', @task_menu, 4, NULL, NULL, 'F', 'plan:task:delete', NULL, 1, 1);

-- 按钮权限 - 计划调整
SET @adj_menu = @max_id + 8;
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status) VALUES
(@max_id + 121, '调整查询', @adj_menu, 1, NULL, NULL, 'F', 'plan:adjustment:query',   NULL, 1, 1),
(@max_id + 122, '调整申请', @adj_menu, 2, NULL, NULL, 'F', 'plan:adjustment:create',  NULL, 1, 1),
(@max_id + 123, '调整审批', @adj_menu, 3, NULL, NULL, 'F', 'plan:adjustment:approve', NULL, 1, 1),
(@max_id + 124, '调整删除', @adj_menu, 4, NULL, NULL, 'F', 'plan:adjustment:delete',  NULL, 1, 1);

-- 按钮权限 - 计划复盘
SET @review_menu = @max_id + 9;
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status) VALUES
(@max_id + 131, '复盘查询', @review_menu, 1, NULL, NULL, 'F', 'plan:review:query',  NULL, 1, 1),
(@max_id + 132, '复盷新增', @review_menu, 2, NULL, NULL, 'F', 'plan:review:create', NULL, 1, 1),
(@max_id + 133, '复盘修改', @review_menu, 3, NULL, NULL, 'F', 'plan:review:update', NULL, 1, 1),
(@max_id + 134, '复盘删除', @review_menu, 4, NULL, NULL, 'F', 'plan:review:delete', NULL, 1, 1);

-- KPI操作权限
SET @kpi_menu = @max_id + 5;
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, perms, icon, visible, status) VALUES
(@max_id + 141, 'KPI刷新', @kpi_menu, 1, NULL, NULL, 'F', 'plan:kpi:capture', NULL, 1, 1);

-- 为超级管理员角色分配所有计划管理菜单权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE id > @max_id;

-- ============================================================
-- 通知模板
-- ============================================================
INSERT INTO sys_notification_template
  (template_key, template_name, type, title_pattern, content_pattern, link_pattern, recipient_roles, notify_creator, priority, biz_type, channels, status)
VALUES
('PLAN_ANNUAL_SUBMITTED',      '年度计划提交审批', 'APPROVAL', '年度计划待审批 - {bizNo}',       '年度计划 {bizNo} 已提交审批，请及时处理',             '/plan/annual?id={bizId}', 'admin',                   0, 'NORMAL', 'TASK', 'IN_APP', 1),
('PLAN_ANNUAL_APPROVED',       '年度计划审批通过', 'BUSINESS', '年度计划已通过 - {bizNo}',       '年度计划 {bizNo} 已审批通过',                        '/plan/annual?id={bizId}', 'recruitment_manager,operations_manager,finance_manager', 1, 'NORMAL', 'TASK', 'IN_APP', 1),
('PLAN_ANNUAL_REJECTED',       '年度计划审批驳回', 'BUSINESS', '年度计划已驳回 - {bizNo}',       '年度计划 {bizNo} 已驳回，请查看原因',                 '/plan/annual?id={bizId}', '',                         1, 'NORMAL', 'TASK', 'IN_APP', 1),
('PLAN_ADJUSTMENT_SUBMITTED',  '计划调整提交审批', 'APPROVAL', '计划调整待审批 - {bizNo}',       '计划调整 {bizNo} 已提交审批',                        '/plan/adjustment?id={bizId}', 'admin',               0, 'NORMAL', 'TASK', 'IN_APP', 1),
('PLAN_ADJUSTMENT_RESULT',     '计划调整审批结果', 'BUSINESS', '计划调整审批结果 - {bizNo}',     '计划调整 {bizNo} 审批已完成',                        '/plan/adjustment?id={bizId}', '',                    1, 'NORMAL', 'TASK', 'IN_APP', 1),
('PLAN_TASK_OVERDUE',          '计划任务逾期提醒', 'BUSINESS', '计划任务逾期提醒 - {bizNo}',     '计划任务 {bizNo} 已逾期，请尽快处理',                 '/plan/task?id={bizId}',   'recruitment_manager',      0, 'HIGH',   'TASK', 'IN_APP', 1),
('PLAN_KPI_ALERT',             'KPI偏差预警',      'BUSINESS', 'KPI偏差预警 - {bizNo}',          'KPI指标 {bizNo} 达成率低于80%，请关注',               '/plan/dashboard',         'recruitment_manager',      0, 'HIGH',   'TASK', 'IN_APP', 1);

SELECT '计划管理菜单权限初始化完成' AS status, CONCAT(@max_id + 1, '-', @max_id + 141) AS menu_id_range;
