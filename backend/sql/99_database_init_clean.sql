-- ============================================================
-- 融商智管系统 - 数据库初始化/清理脚本
-- 用途: 清除业务数据，保留系统基础数据
-- 适用场景: 系统部署后初始化、测试环境重置
--
-- 使用方法:
--   mysql -h <host> -u <user> -p mall_manage_system < 99_database_init_clean.sql
--
-- 警告: 此脚本会删除所有业务数据，请谨慎使用！
-- ============================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================
-- 第一部分：清空业务数据表（按依赖顺序）
-- ============================================================

-- 1. 工作流运行数据
TRUNCATE TABLE wf_approval_record;
TRUNCATE TABLE wf_task;
TRUNCATE TABLE wf_process_instance;

-- 2. 合同相关数据
TRUNCATE TABLE contract_termination;
TRUNCATE TABLE contract_amendment;
TRUNCATE TABLE contract_history;
TRUNCATE TABLE contract_fee_item;
TRUNCATE TABLE contract_free_period;
TRUNCATE TABLE contract_monthly_fee;
TRUNCATE TABLE contract_payment_plan;
TRUNCATE TABLE contract_period;
TRUNCATE TABLE contract_period_commission;

-- 3. 意向相关数据
TRUNCATE TABLE intention_deposit_fee;
TRUNCATE TABLE intention_deposit_record;
TRUNCATE TABLE merchant_intention;

-- 4. 商户相关数据
TRUNCATE TABLE merchant_sales_report;
TRUNCATE TABLE merchant_product_contract;
TRUNCATE TABLE merchant_product;
TRUNCATE TABLE merchant_contract;
TRUNCATE TABLE merchant_negotiation;
TRUNCATE TABLE merchant_placement;
TRUNCATE TABLE merchant_plan;
TRUNCATE TABLE merchant_certificate;
TRUNCATE TABLE merchant_brand;
TRUNCATE TABLE merchant_info;
TRUNCATE TABLE merchant_policy;

-- 5. 装修相关数据
TRUNCATE TABLE renovation_fee;
TRUNCATE TABLE renovation_progress;

-- 6. 工单数据
TRUNCATE TABLE wo_order_log;
TRUNCATE TABLE wo_repair_detail;
TRUNCATE TABLE wo_work_order;

-- 7. 水电数据
TRUNCATE TABLE utility_meter_reading;
TRUNCATE TABLE utility_meter;
-- TRUNCATE TABLE utility_price_config;  -- 保留价格配置

-- 8. 资产数据（可选：根据需要决定是否清空）
-- TRUNCATE TABLE asset_advertising;
-- TRUNCATE TABLE asset_parking;
-- TRUNCATE TABLE asset_shared_space;
-- TRUNCATE TABLE asset_warehouse;
-- TRUNCATE TABLE asset_visualization_config;
TRUNCATE TABLE asset_shop;  -- 清空铺位关联的业务数据
-- TRUNCATE TABLE asset_floor;  -- 保留楼层
-- TRUNCATE TABLE asset_building;  -- 保留楼栋

-- 9. 系统日志和临时数据
TRUNCATE TABLE sys_notification;
TRUNCATE TABLE sys_login_log;
TRUNCATE TABLE sys_operation_log;
TRUNCATE TABLE sys_oper_log;
TRUNCATE TABLE sys_refresh_token;
TRUNCATE TABLE sys_user_login_org;
TRUNCATE TABLE sys_permission_audit_log;

-- 10. 其他业务数据
TRUNCATE TABLE resource_department_manager;
TRUNCATE TABLE order_log;

-- ============================================================
-- 第二部分：重置管理员账号（可选）
-- ============================================================

-- 如果需要重置管理员密码为默认值 (123456)
-- UPDATE sys_user SET password = '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH' WHERE username = 'admin';

-- ============================================================
-- 第三部分：验证清理结果
-- ============================================================

SELECT '===== 清理后的数据统计 =====' AS info;

SELECT 'sys_user' AS table_name, COUNT(*) AS count FROM sys_user
UNION ALL SELECT 'sys_role', COUNT(*) FROM sys_role
UNION ALL SELECT 'sys_menu', COUNT(*) FROM sys_menu
UNION ALL SELECT 'sys_dept', COUNT(*) FROM sys_dept
UNION ALL SELECT 'merchant_info', COUNT(*) FROM merchant_info
UNION ALL SELECT 'merchant_contract', COUNT(*) FROM merchant_contract
UNION ALL SELECT 'merchant_intention', COUNT(*) FROM merchant_intention
UNION ALL SELECT 'asset_building', COUNT(*) FROM asset_building
UNION ALL SELECT 'asset_floor', COUNT(*) FROM asset_floor
UNION ALL SELECT 'asset_shop', COUNT(*) FROM asset_shop;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================
-- 完成提示
-- ============================================================
SELECT '数据库初始化完成！' AS status,
       '系统基础数据已保留，业务数据已清空' AS note,
       '可以使用 admin / 123456 登录系统' AS login_info;
