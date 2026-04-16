-- ============================================================
-- Missing button permissions (F-type) for sys_menu
-- Added: 2026-04-08
-- Reason: Backend @PreAuthorize annotations referenced permissions
--          that had no corresponding button records in sys_menu,
--          causing "权限不足" errors for users with those roles.
-- ============================================================

USE mall_manage_system_test;

-- ============================================================
-- Table: sys_menu - Missing button permissions (29 rows)
-- ============================================================

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910010, '用户查询', 2, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:user:query', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910011, '权限分配', 2, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:user:permission:edit', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910012, '角色授予', 2, 102, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:user:role:grant', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910013, '角色撤销', 2, 103, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:user:role:revoke', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910014, '用户列表', 2, 104, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:user:list', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910015, '日志查询', 8, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:log:query', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910016, '日志导出', 8, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:log:export', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910017, '日志删除', 8, 102, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:log:remove', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910018, '日志统计', 8, 103, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:log:analytics', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910019, '角色新增', 3, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:role:add', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910020, '角色编辑', 3, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:role:edit', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910021, '角色删除', 3, 102, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:role:remove', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910022, '角色查询', 3, 103, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:role:query', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910023, '菜单新增', 4, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:menu:add', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910024, '菜单编辑', 4, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:menu:edit', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910025, '菜单删除', 4, 102, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:menu:remove', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910026, '部门新增', 5, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:dept:add', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910027, '部门编辑', 5, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:dept:edit', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910028, '部门删除', 5, 102, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:dept:remove', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910029, '组织新增', 1, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:org:add', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910030, '组织编辑', 1, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:org:edit', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910031, '组织删除', 1, 102, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:org:remove', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910032, '组织查询', 1, 103, '', NULL, NULL, 1, 0, 'F', 1, 1, 'system:org:query', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910033, '合同审批', 31, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:contract:approve', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910034, '意向审批', 1214, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:intention:approve', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910035, '洽谈删除', 1213, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'merchant:negotiation:remove', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910036, '筹备列表', 1410, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'operation:renovation:list', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910037, '销售列表', 1420, 100, '', NULL, NULL, 1, 0, 'F', 1, 1, 'operation:sales:list', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);

INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `deleted`)
VALUES
(910038, '销售导入', 1420, 101, '', NULL, NULL, 1, 0, 'F', 1, 1, 'operation:sales:import', '#', 'system', '2026-04-08 00:00:00', '', '2026-04-08 00:00:00', '', 0);
