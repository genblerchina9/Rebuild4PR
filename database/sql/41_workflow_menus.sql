USE mall_manage_system;

-- ----------------------------
-- 工作流菜单及权限初始化
-- ----------------------------

-- 获取下一个菜单ID（假设从2000开始为工作流模块预留）
SET @workflow_menu_id = 2000;

-- 插入工作流一级菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id, 0, '工作流程', 'workflow', NULL, NULL, 'M', 1, 1, 'Tickets', 80, 0, NOW(), NOW());

-- 待办任务菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 1, @workflow_menu_id, '待办任务', 'todo', 'workflow/todo/index', 'workflow:task:list', 'C', 1, 1, 'List', 1, 0, NOW(), NOW());

-- 待办任务按钮权限
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 10, @workflow_menu_id + 1, '查看', NULL, NULL, 'workflow:task:query', 'F', 1, 1, NULL, 1, 0, NOW(), NOW()),
(@workflow_menu_id + 11, @workflow_menu_id + 1, '签收', NULL, NULL, 'workflow:task:claim', 'F', 1, 1, NULL, 2, 0, NOW(), NOW()),
(@workflow_menu_id + 12, @workflow_menu_id + 1, '审批', NULL, NULL, 'workflow:task:complete', 'F', 1, 1, NULL, 3, 0, NOW(), NOW()),
(@workflow_menu_id + 13, @workflow_menu_id + 1, '转办', NULL, NULL, 'workflow:task:transfer', 'F', 1, 1, NULL, 4, 0, NOW(), NOW()),
(@workflow_menu_id + 14, @workflow_menu_id + 1, '委托', NULL, NULL, 'workflow:task:delegate', 'F', 1, 1, NULL, 5, 0, NOW(), NOW());

-- 已办任务菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 2, @workflow_menu_id, '已办任务', 'done', 'workflow/done/index', 'workflow:task:list', 'C', 1, 1, 'Finished', 2, 0, NOW(), NOW());

-- 我发起的菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 3, @workflow_menu_id, '我发起的', 'initiated', 'workflow/initiated/index', 'workflow:instance:list', 'C', 1, 1, 'User', 3, 0, NOW(), NOW());

-- 我发起的按钮权限
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 30, @workflow_menu_id + 3, '查看', NULL, NULL, 'workflow:instance:query', 'F', 1, 1, NULL, 1, 0, NOW(), NOW()),
(@workflow_menu_id + 31, @workflow_menu_id + 3, '启动流程', NULL, NULL, 'workflow:instance:start', 'F', 1, 1, NULL, 2, 0, NOW(), NOW()),
(@workflow_menu_id + 32, @workflow_menu_id + 3, '撤回', NULL, NULL, 'workflow:instance:withdraw', 'F', 1, 1, NULL, 3, 0, NOW(), NOW()),
(@workflow_menu_id + 33, @workflow_menu_id + 3, '终止', NULL, NULL, 'workflow:instance:terminate', 'F', 1, 1, NULL, 4, 0, NOW(), NOW()),
(@workflow_menu_id + 34, @workflow_menu_id + 3, '挂起', NULL, NULL, 'workflow:instance:suspend', 'F', 1, 1, NULL, 5, 0, NOW(), NOW()),
(@workflow_menu_id + 35, @workflow_menu_id + 3, '激活', NULL, NULL, 'workflow:instance:activate', 'F', 1, 1, NULL, 6, 0, NOW(), NOW());

-- 流程定义管理菜单
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 4, @workflow_menu_id, '流程定义', 'definition', 'workflow/definition/index', 'workflow:definition:list', 'C', 1, 1, 'Setting', 4, 0, NOW(), NOW());

-- 流程定义按钮权限
INSERT INTO `sys_menu` (`id`, `parent_id`, `menu_name`, `path`, `component`, `perms`, `menu_type`, `visible`, `status`, `icon`, `sort_order`, `deleted`, `create_time`, `update_time`)
VALUES
(@workflow_menu_id + 40, @workflow_menu_id + 4, '查看', NULL, NULL, 'workflow:definition:query', 'F', 1, 1, NULL, 1, 0, NOW(), NOW()),
(@workflow_menu_id + 41, @workflow_menu_id + 4, '新增', NULL, NULL, 'workflow:definition:create', 'F', 1, 1, NULL, 2, 0, NOW(), NOW()),
(@workflow_menu_id + 42, @workflow_menu_id + 4, '修改', NULL, NULL, 'workflow:definition:update', 'F', 1, 1, NULL, 3, 0, NOW(), NOW()),
(@workflow_menu_id + 43, @workflow_menu_id + 4, '删除', NULL, NULL, 'workflow:definition:delete', 'F', 1, 1, NULL, 4, 0, NOW(), NOW()),
(@workflow_menu_id + 44, @workflow_menu_id + 4, '部署', NULL, NULL, 'workflow:definition:deploy', 'F', 1, 1, NULL, 5, 0, NOW(), NOW());

-- 为超级管理员角色分配工作流所有权限（假设管理员角色ID为1）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, id FROM `sys_menu` WHERE id >= @workflow_menu_id AND id < @workflow_menu_id + 100 AND deleted = 0;
