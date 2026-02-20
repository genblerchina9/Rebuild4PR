-- =====================================================
-- 29_cleanup_duplicate_menus.sql
-- 清理招商管理下的重复菜单
-- =====================================================
-- 重复原因：35_merchant_menus.sql 和 23_merchant_menu_extend.sql
--           以及 50_merchant_workbench_menu.sql 分别创建了同功能的菜单项
--
-- 保留策略：保留 23_ 中的新版菜单（ID 1210-1216），删除 35_ 中的旧重复项
--           删除 50_ 创建的多余招商工作台
-- =====================================================

USE mall_manage_system;

-- =====================================================
-- Step 0: 查看当前重复情况（先执行这段确认）
-- =====================================================
SELECT id, menu_name, parent_id, order_num, path, component, visible, status
FROM sys_menu
WHERE parent_id = 1200 AND menu_type = 'C' AND status = 1
ORDER BY order_num, id;

-- =====================================================
-- Step 1: 删除 35_ 创建的旧重复菜单（保留 23_ 的新版）
-- =====================================================

-- 1204 招商计划 → 与 1215 招商计划 重复（同 path=plan, 同 component）
-- 1205 招商任务 → 与 1216 招商任务 重复（同 path=task, 同 component）
-- 1206 商户洽谈 → 与 1213 招商洽谈 重复（同 path=negotiation, 同 component）
-- 1207 意向管理 → 与 1214 招商意向 重复（同 path=intention, 同 component）

-- 先清理角色-菜单关联
DELETE FROM sys_role_menu WHERE menu_id IN (1204, 1205, 1206, 1207);

-- 再删除菜单本身
DELETE FROM sys_menu WHERE id IN (1204, 1205, 1206, 1207);

-- =====================================================
-- Step 2: 删除 50_merchant_workbench_menu.sql 创建的多余招商工作台
--         该脚本用动态ID创建了第二个"招商工作台"，与 1210 重复
-- =====================================================

-- 找出 parent_id=1200 下除 1210 外的其他"招商工作台"菜单
-- 先删除它们的子菜单（按钮权限）的角色关联
DELETE FROM sys_role_menu
WHERE menu_id IN (
    SELECT id FROM sys_menu
    WHERE parent_id IN (
        SELECT id FROM sys_menu
        WHERE menu_name = '招商工作台'
          AND parent_id = 1200
          AND id != 1210
    )
);

-- 删除子菜单（按钮权限）本身
DELETE FROM sys_menu
WHERE parent_id IN (
    SELECT * FROM (
        SELECT id FROM sys_menu
        WHERE menu_name = '招商工作台'
          AND parent_id = 1200
          AND id != 1210
    ) AS tmp
);

-- 删除多余工作台菜单的角色关联
DELETE FROM sys_role_menu
WHERE menu_id IN (
    SELECT id FROM sys_menu
    WHERE menu_name = '招商工作台'
      AND parent_id = 1200
      AND id != 1210
);

-- 删除多余的工作台菜单本身
DELETE FROM sys_menu
WHERE menu_name = '招商工作台'
  AND parent_id = 1200
  AND id != 1210;

-- =====================================================
-- Step 3: 确保 1210 招商工作台的权限按钮存在
--         （50_ 创建的子按钮可能挂在了错误的父ID下，需要补挂到 1210）
-- =====================================================

-- 如果 1210 下没有图层权限按钮，从 50_ 创建的按钮迁移过来
-- 图层-基础信息
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 121001, '图层-基础信息', 1210, 1, '#', '', 'F', '0', 1, 'merchant:workbench:layer:basic', '#', 'system', NOW()
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE parent_id = 1210 AND perms = 'merchant:workbench:layer:basic'
);

-- 图层-招商规划
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 121002, '图层-招商规划', 1210, 2, '#', '', 'F', '0', 1, 'merchant:workbench:layer:planning', '#', 'system', NOW()
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE parent_id = 1210 AND perms = 'merchant:workbench:layer:planning'
);

-- 图层-招商进度
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 121003, '图层-招商进度', 1210, 3, '#', '', 'F', '0', 1, 'merchant:workbench:layer:progress', '#', 'system', NOW()
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE parent_id = 1210 AND perms = 'merchant:workbench:layer:progress'
);

-- 图层-经营状况
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 121004, '图层-经营状况', 1210, 4, '#', '', 'F', '0', 1, 'merchant:workbench:layer:operation', '#', 'system', NOW()
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE parent_id = 1210 AND perms = 'merchant:workbench:layer:operation'
);

-- 快速创建意向
INSERT IGNORE INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
SELECT 121005, '快速创建意向', 1210, 5, '#', '', 'F', '0', 1, 'merchant:workbench:quick:intention', '#', 'system', NOW()
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_menu WHERE parent_id = 1210 AND perms = 'merchant:workbench:quick:intention'
);

-- 为超级管理员分配新按钮权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, id FROM sys_menu WHERE parent_id = 1210 AND menu_type = 'F';

-- =====================================================
-- Step 4: 确认最终结果
-- =====================================================
SELECT id, menu_name, parent_id, order_num, path, component, menu_type, visible, status
FROM sys_menu
WHERE parent_id = 1200 AND menu_type = 'C'
ORDER BY order_num, id;

-- 检查工作台下的按钮权限
SELECT id, menu_name, parent_id, perms
FROM sys_menu
WHERE parent_id = 1210
ORDER BY order_num;
