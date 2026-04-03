-- ============================================================
-- 科目对应表增加部门对照字段 + 清理SUPPLIER类型
-- ============================================================

USE mall_manage_system;

-- 1. 增加部门相关字段
ALTER TABLE finance_subject ADD COLUMN dept_id BIGINT COMMENT '部门ID' AFTER sign_company_name;
ALTER TABLE finance_subject ADD COLUMN dept_code VARCHAR(64) COMMENT '部门编码' AFTER dept_id;
ALTER TABLE finance_subject ADD COLUMN dept_name VARCHAR(128) COMMENT '部门名称' AFTER dept_code;

-- 2. 将现存 SUPPLIER 类型的数据迁移为 SUPPLIER_CHANNEL（往来单位按门店）
UPDATE finance_subject SET mapping_type = 'SUPPLIER_CHANNEL' WHERE mapping_type = 'SUPPLIER';
