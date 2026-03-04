-- 招商人员ID字段：支持招商人员选择后持久化用户ID
ALTER TABLE merchant_contract ADD COLUMN sign_person_id BIGINT DEFAULT NULL COMMENT '招商人员用户ID' AFTER sign_person;
