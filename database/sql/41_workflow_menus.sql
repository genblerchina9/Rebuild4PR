USE mall_manage_system;

-- ----------------------------
-- 工作流菜单及权限初始化
-- ----------------------------

-- 获取下一个菜单ID（假设从2000开始为工作流模块预留）
SET @workflow_menu_id = 2000;

-- 插入工作流一级菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id, '工作流程', 0, 80, 'workflow', NULL, NULL, 1, 0, 'M', 0, 1, NULL, 'Tickets', 'admin', NOW(), '', NOW(), '工作流程管理');

-- 待办任务菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 1, '待办任务', @workflow_menu_id, 1, 'todo', 'workflow/todo/index', NULL, 1, 0, 'C', 0, 1, 'workflow:task:list', 'List', 'admin', NOW(), '', NOW(), '待办任务列表');

-- 待办任务按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 10, '查看', @workflow_menu_id + 1, 1, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:task:query', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 11, '签收', @workflow_menu_id + 1, 2, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:task:claim', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 12, '审批', @workflow_menu_id + 1, 3, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:task:complete', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 13, '转办', @workflow_menu_id + 1, 4, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:task:transfer', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 14, '委托', @workflow_menu_id + 1, 5, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:task:delegate', '#', 'admin', NOW(), '', NOW(), '');

-- 已办任务菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 2, '已办任务', @workflow_menu_id, 2, 'done', 'workflow/done/index', NULL, 1, 0, 'C', 0, 1, 'workflow:task:list', 'Finished', 'admin', NOW(), '', NOW(), '已办任务列表');

-- 我发起的菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 3, '我发起的', @workflow_menu_id, 3, 'initiated', 'workflow/initiated/index', NULL, 1, 0, 'C', 0, 1, 'workflow:instance:list', 'User', 'admin', NOW(), '', NOW(), '我发起的流程');

-- 我发起的按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 30, '查看', @workflow_menu_id + 3, 1, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:instance:query', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 31, '启动流程', @workflow_menu_id + 3, 2, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:instance:start', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 32, '撤回', @workflow_menu_id + 3, 3, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:instance:withdraw', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 33, '终止', @workflow_menu_id + 3, 4, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:instance:terminate', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 34, '挂起', @workflow_menu_id + 3, 5, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:instance:suspend', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 35, '激活', @workflow_menu_id + 3, 6, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:instance:activate', '#', 'admin', NOW(), '', NOW(), '');

-- 流程定义管理菜单
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 4, '流程定义', @workflow_menu_id, 4, 'definition', 'workflow/definition/index', NULL, 1, 0, 'C', 0, 1, 'workflow:definition:list', 'Setting', 'admin', NOW(), '', NOW(), '流程定义管理');

-- 流程定义按钮权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`)
VALUES
(@workflow_menu_id + 40, '查看', @workflow_menu_id + 4, 1, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:definition:query', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 41, '新增', @workflow_menu_id + 4, 2, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:definition:create', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 42, '修改', @workflow_menu_id + 4, 3, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:definition:update', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 43, '删除', @workflow_menu_id + 4, 4, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:definition:delete', '#', 'admin', NOW(), '', NOW(), ''),
(@workflow_menu_id + 44, '部署', @workflow_menu_id + 4, 5, '', NULL, NULL, 1, 0, 'F', 0, 1, 'workflow:definition:deploy', '#', 'admin', NOW(), '', NOW(), '');

-- 为超级管理员角色分配工作流所有权限（假设管理员角色ID为1）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, id FROM `sys_menu` WHERE id >= @workflow_menu_id AND id < @workflow_menu_id + 100;
