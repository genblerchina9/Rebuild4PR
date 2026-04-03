-- =========================================================
-- 合同增强：新增销售部门 + 经营分类字段
-- 适用表：merchant_contract（租赁合同）、joint_contract（联营合同）
-- =========================================================

-- 1. 租赁合同表新增字段
ALTER TABLE merchant_contract ADD COLUMN sales_dept_id BIGINT DEFAULT NULL COMMENT '销售部门ID';
ALTER TABLE merchant_contract ADD COLUMN sales_dept_name VARCHAR(100) DEFAULT NULL COMMENT '销售部门名称';
ALTER TABLE merchant_contract ADD COLUMN category_id BIGINT DEFAULT NULL COMMENT '经营分类ID（关联 base_business_type Level 2）';
ALTER TABLE merchant_contract ADD COLUMN category_name VARCHAR(100) DEFAULT NULL COMMENT '经营分类名称';
ALTER TABLE merchant_contract ADD COLUMN business_type_name VARCHAR(100) DEFAULT NULL COMMENT '业态名称';

-- 2. 联营合同表新增字段
ALTER TABLE joint_contract ADD COLUMN sales_dept_id BIGINT DEFAULT NULL COMMENT '销售部门ID';
ALTER TABLE joint_contract ADD COLUMN sales_dept_name VARCHAR(100) DEFAULT NULL COMMENT '销售部门名称';
ALTER TABLE joint_contract ADD COLUMN category_id BIGINT DEFAULT NULL COMMENT '经营分类ID（关联 base_business_type Level 2）';
ALTER TABLE joint_contract ADD COLUMN category_name VARCHAR(100) DEFAULT NULL COMMENT '经营分类名称';
ALTER TABLE joint_contract ADD COLUMN business_type_name VARCHAR(100) DEFAULT NULL COMMENT '业态名称';

-- 3. 索引
ALTER TABLE merchant_contract ADD INDEX idx_sales_dept_id (sales_dept_id);
ALTER TABLE merchant_contract ADD INDEX idx_category_id (category_id);
ALTER TABLE joint_contract ADD INDEX idx_sales_dept_id (sales_dept_id);
ALTER TABLE joint_contract ADD INDEX idx_category_id (category_id);
