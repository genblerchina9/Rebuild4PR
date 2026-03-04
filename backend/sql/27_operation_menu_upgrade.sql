-- =====================================================
-- 27_operation_menu_upgrade.sql
-- 营运管理菜单升级：装修管理→开业筹备管理 + 新增销售数据管理
-- =====================================================

USE mall_manage_system;

-- ----------------------------
-- 1. 更新现有装修管理菜单 → 开业筹备管理
-- ----------------------------
UPDATE sys_menu
SET menu_name = '开业筹备管理',
    perms = 'operation:renovation:list,operation:renovation:query,operation:renovation:add,operation:renovation:edit,operation:renovation:delete,operation:renovation:entry,operation:renovation:accept,operation:renovation:opening',
    update_time = NOW()
WHERE id = 1410;

-- ----------------------------
-- 2. 新增销售数据管理菜单（parent_id 取营运管理的实际ID）
-- ----------------------------

-- 先查找营运管理的parent_id（兼容id=40和id=1400两种情况）
SET @operation_parent_id = (SELECT id FROM sys_menu WHERE path = 'operation' AND menu_type = 'M' LIMIT 1);

INSERT INTO sys_menu
(id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(1420, '销售数据管理', @operation_parent_id, 2, 'sales', 'operation/sales/index', 'C', 1, 1,
 'operation:sales:list,operation:sales:query,operation:sales:add,operation:sales:edit,operation:sales:audit,operation:sales:export',
 'BarChart3', 'admin', NOW(), '销售数据上报与审核管理')
ON DUPLICATE KEY UPDATE
  menu_name = '销售数据管理',
  parent_id = @operation_parent_id,
  order_num = 2,
  path = 'sales',
  component = 'operation/sales/index',
  perms = 'operation:sales:list,operation:sales:query,operation:sales:add,operation:sales:edit,operation:sales:audit,operation:sales:export',
  visible = 1,
  status = 1,
  update_time = NOW();

-- ----------------------------
-- 3. 开业筹备管理 - 按钮权限
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(1411, '筹备查询', 1410, 1, '', NULL, 'F', 1, 1, 'operation:renovation:query', '#', 'admin', NOW()),
(1412, '筹备新增', 1410, 2, '', NULL, 'F', 1, 1, 'operation:renovation:add', '#', 'admin', NOW()),
(1413, '筹备编辑', 1410, 3, '', NULL, 'F', 1, 1, 'operation:renovation:edit', '#', 'admin', NOW()),
(1414, '核准进场', 1410, 4, '', NULL, 'F', 1, 1, 'operation:renovation:entry', '#', 'admin', NOW()),
(1415, '完工验收', 1410, 5, '', NULL, 'F', 1, 1, 'operation:renovation:accept', '#', 'admin', NOW()),
(1416, '确认开业', 1410, 6, '', NULL, 'F', 1, 1, 'operation:renovation:opening', '#', 'admin', NOW()),
(1417, '筹备删除', 1410, 7, '', NULL, 'F', 1, 1, 'operation:renovation:delete', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  perms = VALUES(perms),
  visible = 1,
  status = 1,
  update_time = NOW();

-- ----------------------------
-- 4. 销售数据管理 - 按钮权限
-- ----------------------------
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES
(1421, '销售查询', 1420, 1, '', NULL, 'F', 1, 1, 'operation:sales:query', '#', 'admin', NOW()),
(1422, '销售上报', 1420, 2, '', NULL, 'F', 1, 1, 'operation:sales:add', '#', 'admin', NOW()),
(1423, '销售编辑', 1420, 3, '', NULL, 'F', 1, 1, 'operation:sales:edit', '#', 'admin', NOW()),
(1424, '销售审核', 1420, 4, '', NULL, 'F', 1, 1, 'operation:sales:audit', '#', 'admin', NOW()),
(1425, '销售导出', 1420, 5, '', NULL, 'F', 1, 1, 'operation:sales:export', '#', 'admin', NOW())
ON DUPLICATE KEY UPDATE
  menu_name = VALUES(menu_name),
  parent_id = VALUES(parent_id),
  perms = VALUES(perms),
  visible = 1,
  status = 1,
  update_time = NOW();

-- ----------------------------
-- 5. 角色授权
-- ----------------------------

-- 超级管理员(role_id=1) - 所有权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES
(1, 1411), (1, 1412), (1, 1413), (1, 1414), (1, 1415), (1, 1416), (1, 1417),
(1, 1420), (1, 1421), (1, 1422), (1, 1423), (1, 1424), (1, 1425);

-- 运营经理(role_id=2) - 开业筹备全部权限 + 销售数据全部权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES
(2, 1411), (2, 1412), (2, 1413), (2, 1414), (2, 1415), (2, 1416), (2, 1417),
(2, 1420), (2, 1421), (2, 1422), (2, 1423), (2, 1424), (2, 1425);

-- 招商经理(role_id=3) - 开业筹备查看 + 销售数据查看
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
VALUES
(3, 1411),
(3, 1420), (3, 1421);

-- ----------------------------
-- 6. 菜单国际化映射（前端 menu.js）
-- 说明：需同步在 frontend/src/locales/*/menu.js 中添加以下映射
-- '开业筹备管理': 'Opening Preparation'
-- '销售数据管理': 'Sales Data'
-- ----------------------------
