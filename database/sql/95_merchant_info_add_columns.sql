-- 商户信息表补充前端表单所需字段
-- 执行环境: mall_manage_system 数据库

ALTER TABLE merchant_info
  ADD COLUMN merchant_level VARCHAR(20) DEFAULT 'ORDINARY' COMMENT '商户等级（INTERNATIONAL/NATIONAL/ORDINARY）' AFTER merchant_name,
  ADD COLUMN founding_year INT DEFAULT NULL COMMENT '成立年份' AFTER contact_email,
  ADD COLUMN headquarters VARCHAR(200) DEFAULT NULL COMMENT '总部地址' AFTER founding_year,
  ADD COLUMN website VARCHAR(200) DEFAULT NULL COMMENT '官方网站' AFTER headquarters,
  ADD COLUMN merchant_description TEXT DEFAULT NULL COMMENT '商户简介' AFTER website,
  ADD COLUMN is_preferred TINYINT DEFAULT 0 COMMENT '优选商户（0否1是）' AFTER cooperation_history,
  ADD COLUMN is_alternative TINYINT DEFAULT 0 COMMENT '备选商户（0否1是）' AFTER is_preferred;
