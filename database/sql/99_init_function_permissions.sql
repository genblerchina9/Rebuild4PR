USE mall_manage_system;

-- ----------------------------
-- 初始化功能权限（按钮权限）
-- ----------------------------

-- 用户管理功能权限
INSERT INTO `sys_menu` (`id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`) VALUES
-- 用户管理按钮权限
(101, '用户查询', 2, 1, '#', '', 'F', '0', 1, 'system:user:query', '', 'admin', NOW()),
(102, '用户新增', 2, 2, '#', '', 'F', '0', 1, 'system:user:add', '', 'admin', NOW()),
(103, '用户修改', 2, 3, '#', '', 'F', '0', 1, 'system:user:edit', '', 'admin', NOW()),
(104, '用户删除', 2, 4, '#', '', 'F', '0', 1, 'system:user:remove', '', 'admin', NOW()),
(105, '用户导出', 2, 5, '#', '', 'F', '0', 1, 'system:user:export', '', 'admin', NOW()),
(106, '用户导入', 2, 6, '#', '', 'F', '0', 1, 'system:user:import', '', 'admin', NOW()),
(107, '重置密码', 2, 7, '#', '', 'F', '0', 1, 'system:user:resetPwd', '', 'admin', NOW()),

-- 角色管理按钮权限
(111, '角色查询', 3, 1, '#', '', 'F', '0', 1, 'system:role:query', '', 'admin', NOW()),
(112, '角色新增', 3, 2, '#', '', 'F', '0', 1, 'system:role:add', '', 'admin', NOW()),
(113, '角色修改', 3, 3, '#', '', 'F', '0', 1, 'system:role:edit', '', 'admin', NOW()),
(114, '角色删除', 3, 4, '#', '', 'F', '0', 1, 'system:role:remove', '', 'admin', NOW()),
(115, '角色导出', 3, 5, '#', '', 'F', '0', 1, 'system:role:export', '', 'admin', NOW()),
(116, '角色导入', 3, 6, '#', '', 'F', '0', 1, 'system:role:import', '', 'admin', NOW()),
(117, '数据权限', 3, 7, '#', '', 'F', '0', 1, 'system:role:dataScope', '', 'admin', NOW()),

-- 菜单管理按钮权限
(121, '菜单查询', 4, 1, '#', '', 'F', '0', 1, 'system:menu:query', '', 'admin', NOW()),
(122, '菜单新增', 4, 2, '#', '', 'F', '0', 1, 'system:menu:add', '', 'admin', NOW()),
(123, '菜单修改', 4, 3, '#', '', 'F', '0', 1, 'system:menu:edit', '', 'admin', NOW()),
(124, '菜单删除', 4, 4, '#', '', 'F', '0', 1, 'system:menu:remove', '', 'admin', NOW()),

-- 部门管理按钮权限
(131, '部门查询', 5, 1, '#', '', 'F', '0', 1, 'system:dept:query', '', 'admin', NOW()),
(132, '部门新增', 5, 2, '#', '', 'F', '0', 1, 'system:dept:add', '', 'admin', NOW()),
(133, '部门修改', 5, 3, '#', '', 'F', '0', 1, 'system:dept:edit', '', 'admin', NOW()),
(134, '部门删除', 5, 4, '#', '', 'F', '0', 1, 'system:dept:remove', '', 'admin', NOW()),

-- 资产管理按钮权限
(201, '资产查询', 10, 1, '#', '', 'F', '0', 1, 'asset:shop:query', '', 'admin', NOW()),
(202, '资产新增', 10, 2, '#', '', 'F', '0', 1, 'asset:shop:add', '', 'admin', NOW()),
(203, '资产修改', 10, 3, '#', '', 'F', '0', 1, 'asset:shop:edit', '', 'admin', NOW()),
(204, '资产删除', 10, 4, '#', '', 'F', '0', 1, 'asset:shop:remove', '', 'admin', NOW()),
(205, '资产导出', 10, 5, '#', '', 'F', '0', 1, 'asset:shop:export', '', 'admin', NOW()),

-- 招商管理按钮权限
(211, '招商查询', 20, 1, '#', '', 'F', '0', 1, 'merchant:info:query', '', 'admin', NOW()),
(212, '招商新增', 20, 2, '#', '', 'F', '0', 1, 'merchant:info:add', '', 'admin', NOW()),
(213, '招商修改', 20, 3, '#', '', 'F', '0', 1, 'merchant:info:edit', '', 'admin', NOW()),
(214, '招商删除', 20, 4, '#', '', 'F', '0', 1, 'merchant:info:remove', '', 'admin', NOW()),
(215, '品牌新增', 20, 5, '#', '', 'F', '0', 1, 'merchant:brand:add', '', 'admin', NOW()),
(216, '洽谈记录', 20, 6, '#', '', 'F', '0', 1, 'merchant:negotiation:add', '', 'admin', NOW()),

-- 合同管理按钮权限
(221, '合同查询', 30, 1, '#', '', 'F', '0', 1, 'contract:rent:query', '', 'admin', NOW()),
(222, '合同新增', 30, 2, '#', '', 'F', '0', 1, 'contract:rent:add', '', 'admin', NOW()),
(223, '合同修改', 30, 3, '#', '', 'F', '0', 1, 'contract:rent:edit', '', 'admin', NOW()),
(224, '合同删除', 30, 4, '#', '', 'F', '0', 1, 'contract:rent:remove', '', 'admin', NOW()),
(225, '合同审核', 30, 5, '#', '', 'F', '0', 1, 'contract:rent:approve', '', 'admin', NOW()),
(226, '合同终止', 30, 6, '#', '', 'F', '0', 1, 'contract:rent:terminate', '', 'admin', NOW()),

-- 营运管理按钮权限
(231, '营运查询', 40, 1, '#', '', 'F', '0', 1, 'operation:merchant-entry:query', '', 'admin', NOW()),
(232, '入场申请', 40, 2, '#', '', 'F', '0', 1, 'operation:merchant-entry:add', '', 'admin', NOW()),
(233, '装修管理', 40, 3, '#', '', 'F', '0', 1, 'operation:merchant-decoration:add', '', 'admin', NOW()),
(234, '开业管理', 40, 4, '#', '', 'F', '0', 1, 'operation:merchant-opening:add', '', 'admin', NOW()),
(235, '退场管理', 40, 5, '#', '', 'F', '0', 1, 'operation:merchant-exit:add', '', 'admin', NOW()),

-- 缴费管理按钮权限
(241, '缴费查询', 50, 1, '#', '', 'F', '0', 1, 'payment:bill:query', '', 'admin', NOW()),
(242, '账单生成', 50, 2, '#', '', 'F', '0', 1, 'payment:bill:add', '', 'admin', NOW()),
(243, '账单修改', 50, 3, '#', '', 'F', '0', 1, 'payment:bill:edit', '', 'admin', NOW()),
(244, '账单删除', 50, 4, '#', '', 'F', '0', 1, 'payment:bill:remove', '', 'admin', NOW()),
(245, '收款确认', 50, 5, '#', '', 'F', '0', 1, 'payment:receipt:confirm', '', 'admin', NOW()),
(246, '发票管理', 50, 6, '#', '', 'F', '0', 1, 'payment:invoice:add', '', 'admin', NOW()),

-- 报表查询按钮权限
(251, '报表查看', 70, 1, '#', '', 'F', '0', 1, 'report:dashboard:view', '', 'admin', NOW()),
(252, '报表导出', 70, 2, '#', '', 'F', '0', 1, 'report:operation:export', '', 'admin', NOW()),
(253, '数据可视化', 70, 3, '#', '', 'F', '0', 1, 'report:visualization', '', 'admin', NOW());

-- ----------------------------
-- 更新超级管理员角色的权限，包含所有功能权限
-- ----------------------------

-- 清空超级管理员现有的菜单权限
DELETE FROM `sys_role_menu` WHERE role_id = 1;

-- 为超级管理员分配所有菜单权限（包括功能权限）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`)
SELECT 1, id FROM `sys_menu` WHERE status = 1;

-- ----------------------------
-- 为不同角色分配基础权限
-- ----------------------------

-- 招商经理权限
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(2, 1), (2, 2), (2, 4), (2, 5),  -- 系统管理基础权限
(2, 10), (2, 20),                     -- 资产管理和招商管理
(2, 201), (2, 202), (2, 203), (2, 204),  -- 资产管理功能权限
(2, 211), (2, 212), (2, 213), (2, 214), (2, 215), (2, 216);  -- 招商管理功能权限

-- 营运经理权限
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(3, 1), (3, 2), (3, 4), (3, 5),  -- 系统管理基础权限
(3, 10), (3, 40),                     -- 资产管理和营运管理
(3, 201), (3, 202), (3, 203), (2, 204),  -- 资产管理功能权限
(3, 231), (3, 232), (3, 233), (3, 234), (3, 235);  -- 营运管理功能权限

-- 财务经理权限
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(4, 1), (4, 2), (4, 4), (4, 5),  -- 系统管理基础权限
(4, 30), (4, 50),                     -- 合同管理和缴费管理
(4, 221), (4, 222), (4, 223), (4, 224), (4, 225), (4, 226),  -- 合同管理功能权限
(4, 241), (4, 242), (4, 243), (4, 244), (4, 245), (4, 246);  -- 缴费管理功能权限

-- 普通员工权限（只读权限）
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(5, 1), (5, 2), (5, 4), (5, 5),  -- 系统管理基础权限
(5, 10), (5, 20), (5, 30), (5, 40), (5, 50), (5, 70),  -- 各模块只读权限
(5, 201), (5, 211), (5, 221), (5, 231), (5, 241), (5, 251);  -- 各模块查询权限

-- ----------------------------
-- 初始化数据权限测试数据
-- ----------------------------

-- 创建资源权限管理相关表（如果不存在）
CREATE TABLE IF NOT EXISTS `sys_role_dept` (
    `role_id` bigint NOT NULL COMMENT '角色ID',
    `dept_id` bigint NOT NULL COMMENT '部门ID',
    PRIMARY KEY (`role_id`,`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色和部门关联表（数据权限）';

-- 为招商经理分配数据权限（本部门数据权限）
UPDATE `sys_role` SET data_scope = '3' WHERE id = 2;  -- 本部门数据权限

-- 为营运经理分配数据权限（本部门及以下数据权限）
UPDATE `sys_role` SET data_scope = '4' WHERE id = 3;  -- 本部门及以下数据权限

-- 为财务经理分配数据权限（全部数据权限）
UPDATE `sys_role` SET data_scope = '1' WHERE id = 4;  -- 全部数据权限

-- 为普通员工分配数据权限（自定义数据权限 - 仅本部门）
UPDATE `sys_role` SET data_scope = '2' WHERE id = 5;  -- 自定义数据权限

-- 为普通员工设置自定义部门权限（只能访问本部门）
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (5, 2);  -- 只能访问招商部

COMMIT;