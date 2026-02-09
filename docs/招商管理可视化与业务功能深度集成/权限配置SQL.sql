-- ============================================================
-- 招商工作台 — 业务操作权限配置
-- 父菜单: 120106 (招商工作台)
-- 新增2个权限按钮: 商户进场(merchant:workbench:enter)、商户退场(merchant:workbench:exit)
-- 其余操作复用已有模块权限(policy:add, negotiation:add, intention:add/edit等)
-- ============================================================

-- 1. 新增权限按钮: 商户进场
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark, deleted)
VALUES (120112, '商户进场', 120106, 6, '', NULL, 'F', 1, 1, 'merchant:workbench:enter', '#', 'system', '招商工作台-商户进场操作权限', 0);

-- 2. 新增权限按钮: 商户退场
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, remark, deleted)
VALUES (120113, '商户退场', 120106, 7, '', NULL, 'F', 1, 1, 'merchant:workbench:exit', '#', 'system', '招商工作台-商户退场操作权限', 0);

-- ============================================================
-- 工作流流程定义配置（wf_business_process 表）
-- 配置哪些业务类型需要走审批流程
-- 注意: 仅当需要启用审批时才插入，不插入则该业务类型直接执行
-- ============================================================

-- 示例: 为意向签约转化配置审批流程（取消注释启用）
-- INSERT INTO wf_business_process (business_type, process_definition_key, description, status, create_by)
-- VALUES ('INTENTION_CONVERT', 'intention_convert_approval', '意向签约转化审批', 1, 'system');

-- 示例: 为商户进场配置审批流程（取消注释启用）
-- INSERT INTO wf_business_process (business_type, process_definition_key, description, status, create_by)
-- VALUES ('MERCHANT_ENTRY', 'merchant_entry_approval', '商户进场审批', 1, 'system');

-- 示例: 为商户退场配置审批流程（取消注释启用）
-- INSERT INTO wf_business_process (business_type, process_definition_key, description, status, create_by)
-- VALUES ('MERCHANT_EXIT', 'merchant_exit_approval', '商户退场审批', 1, 'system');

-- ============================================================
-- 权限分配说明
-- ============================================================
-- 执行完上述SQL后，需要在 系统管理 > 角色管理 中:
-- 1. 为招商经理角色勾选 "商户进场" 和 "商户退场" 权限
-- 2. 确认已有角色已勾选以下权限:
--    - merchant:policy:add (设置招商政策)
--    - merchant:negotiation:add (新增洽谈记录)
--    - merchant:intention:add (创建招商意向)
--    - merchant:intention:edit (意向签约转化/取消意向)
--    - merchant:workbench:enter (商户进场) [新增]
--    - merchant:workbench:exit (商户退场) [新增]
