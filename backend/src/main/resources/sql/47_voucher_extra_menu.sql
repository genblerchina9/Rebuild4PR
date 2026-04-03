-- ============================================================
-- 补充凭证模块缺失的菜单：凭证字段定义、科目对照
-- ============================================================

USE mall_manage_system;

-- 1. 启用"科目对应"菜单（ID 130004 当前 visible=0,status=0，改为显示且启用）
UPDATE sys_menu SET visible = 1, status = 1 WHERE id = 130004;

-- 2. 新增"凭证字段定义"二级菜单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (130005, '凭证字段定义', 130000, 5, 'field', 'finance/voucher/field/index', NULL, 1, 0, 'C', 1, 1, 'finance:voucherDef:list,finance:voucherDef:query,finance:voucherDef:add,finance:voucherDef:edit,finance:voucherDef:remove', 'FileText', 'system', '凭证字段定义管理');

-- 3. 凭证字段定义按钮权限
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(130050, '字段定义查询', 130005, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:query', '#', 'system', ''),
(130051, '字段定义新增', 130005, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:add', '#', 'system', ''),
(130052, '字段定义修改', 130005, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:edit', '#', 'system', ''),
(130053, '字段定义删除', 130005, 4, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:remove', '#', 'system', '');

-- 4. 给管理员角色(role_id=1)分配新菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 130005),
(1, 130050), (1, 130051), (1, 130052), (1, 130053);

-- 5. 给财务经理角色(role_id=4)分配新菜单权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(4, 130005),
(4, 130050), (4, 130051), (4, 130052), (4, 130053);
