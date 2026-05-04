-- =============================================================
-- Phase 1-A · Task 1
-- 注册 SUPPLIER_PAYMENT 工作流业务类型
-- 用于联营月结付款审批流程
-- =============================================================

INSERT INTO wf_business_type (type_code, type_name, type_name_en, parent_code, icon, sort_order, status, deleted, create_time)
VALUES ('SUPPLIER_PAYMENT', '供应商付款', 'Supplier Payment', NULL, NULL, 20, 1, 0, NOW());