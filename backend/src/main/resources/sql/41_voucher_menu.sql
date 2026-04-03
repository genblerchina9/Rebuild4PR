-- ============================================================
-- 财务凭证结算模块 - 菜单权限SQL
-- 需要在 40_voucher_erp_tables.sql 之后执行
-- ============================================================

USE mall_manage_system;

-- ============================================================
-- 1. 添加"凭证管理"一级菜单（M=目录）
-- ============================================================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark)
VALUES (130000, '凭证管理', 0, 9, 'finance/voucher', NULL, NULL, 1, 0, 'M', 1, 1, NULL, 'Money', 'system', '财务凭证结算管理');

-- ============================================================
-- 2. 添加二级菜单页面（C=菜单页面）
-- ============================================================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(130001, '凭证定义', 130000, 1, 'def', 'finance/voucher/def/index', NULL, 1, 0, 'C', 0, 0, 'finance:voucherDef:list,finance:voucherDef:query,finance:voucherDef:add,finance:voucherDef:edit,finance:voucherDef:remove', 'Document', 'system', '凭证定义管理'),
(130002, '凭证生成', 130000, 2, 'generate', 'finance/voucher/generate/index', NULL, 1, 0, 'C', 0, 0, 'finance:voucherGenerate:preview,finance:voucherGenerate:generate,finance:voucherGenerate:upload', 'Edit', 'system', '凭证生成与预演'),
(130003, '结转记录', 130000, 3, 'record', 'finance/voucher/record/index', NULL, 1, 0, 'C', 0, 0, 'finance:voucherRecord:list,finance:voucherRecord:query,finance:voucherRecord:reupload', 'List', 'system', '凭证结转记录管理'),
(130004, '科目对应', 130000, 4, 'subject', 'finance/voucher/subject/index', NULL, 1, 0, 'C', 1, 1, 'finance:subject:list,finance:subject:query,finance:subject:add,finance:subject:edit,finance:subject:remove', 'SlidersHorizontal', 'system', '科目对应关系管理');

-- ============================================================
-- 3. 添加按钮权限（F=按钮）
-- ============================================================

-- 凭证定义按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(130010, '凭证定义查询', 130001, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:query', '#', 'system', ''),
(130011, '凭证定义新增', 130001, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:add', '#', 'system', ''),
(130012, '凭证定义修改', 130001, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:edit', '#', 'system', ''),
(130013, '凭证定义删除', 130001, 4, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherDef:remove', '#', 'system', '');

-- 凭证生成按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(130020, '凭证预演', 130002, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherGenerate:preview', '#', 'system', ''),
(130021, '凭证生成', 130002, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherGenerate:generate', '#', 'system', ''),
(130022, '上传ERP', 130002, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherGenerate:upload', '#', 'system', '');

-- 结转记录按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(130030, '记录查询', 130003, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherRecord:query', '#', 'system', ''),
(130031, '重新上传', 130003, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherRecord:reupload', '#', 'system', ''),
(130032, '分组上传', 130003, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:voucherRecord:batchUpload', '#', 'system', '');

-- 科目对应按钮
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, query, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, remark) VALUES
(130040, '科目对应查询', 130004, 1, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:subject:query', '#', 'system', ''),
(130041, '科目对应新增', 130004, 2, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:subject:add', '#', 'system', ''),
(130042, '科目对应修改', 130004, 3, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:subject:edit', '#', 'system', ''),
(130043, '科目对应删除', 130004, 4, '', NULL, NULL, 1, 0, 'F', 0, 0, 'finance:subject:remove', '#', 'system', '');

-- ============================================================
-- 4. 给管理员角色(role_id=1)分配凭证模块权限
-- ============================================================
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
-- 一级目录
(1, 130000),
-- 二级页面
(1, 130001), (1, 130002), (1, 130003), (1, 130004),
-- 凭证定义按钮
(1, 130010), (1, 130011), (1, 130012), (1, 130013),
-- 凭证生成按钮
(1, 130020), (1, 130021), (1, 130022),
-- 结转记录按钮
(1, 130030), (1, 130031), (1, 130032),
-- 科目对应按钮
(1, 130040), (1, 130041), (1, 130042), (1, 130043);

-- 给财务经理角色(role_id=4)分配凭证模块权限
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(4, 130000),
(4, 130001), (4, 130002), (4, 130003), (4, 130004),
(4, 130010), (4, 130011), (4, 130012), (4, 130013),
(4, 130020), (4, 130021), (4, 130022),
(4, 130030), (4, 130031), (4, 130032),
(4, 130040), (4, 130041), (4, 130042), (4, 130043);
