-- 更新资产管理菜单，添加index页面
-- 使用新的菜单ID，避免与现有菜单冲突

USE mall_manage_system;

-- 0. 扩展 perms 字段长度（原来是 varchar(100)，扩展到 varchar(500)）
ALTER TABLE sys_menu MODIFY COLUMN `perms` varchar(500) DEFAULT NULL COMMENT '权限标识';

-- 1. 添加资产管理首页子菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (1104, '资产管理首页', 1100, 0, 'index', 'asset/index', 'C', '0', 1,
        'asset:building:list,asset:building:query,asset:building:add,asset:building:edit,asset:building:remove,asset:floor:list,asset:floor:query,asset:floor:add,asset:floor:edit,asset:floor:remove,asset:shop:list,asset:shop:query,asset:shop:add,asset:shop:edit,asset:shop:remove',
        'House', 'system', NOW(), '资产管理统一入口，包含建筑物、楼层、铺位管理')
ON DUPLICATE KEY UPDATE
  component = 'asset/index',
  menu_type = 'C',
  visible = '0',
  status = 1,
  perms = 'asset:building:list,asset:building:query,asset:building:add,asset:building:edit,asset:building:remove,asset:floor:list,asset:floor:query,asset:floor:add,asset:floor:edit,asset:floor:remove,asset:shop:list,asset:shop:query,asset:shop:add,asset:shop:edit,asset:shop:remove',
  update_time = NOW();

-- 2. 更新一级菜单的redirect指向index
UPDATE sys_menu
SET component = NULL,
    visible = '0',
    status = 1,
    update_time = NOW()
WHERE id = 1100 AND menu_name = '资产管理';

-- 3. 确保超级管理员可以访问此菜单
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 1, 1104
WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id = 1 AND menu_id = 1104);

-- 4. 为运营经理和招商经理分配权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2, 1104
WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id = 2 AND menu_id = 1104);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 3, 1104
WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id = 3 AND menu_id = 1104);

-- 验证结果
SELECT id, menu_name, parent_id, path, component, menu_type, visible, status
FROM sys_menu
WHERE id IN (1100, 1104)
ORDER BY id;
