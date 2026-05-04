-- 171_base_business_type_add_costing.sql
ALTER TABLE `base_business_type` ADD COLUMN `default_costing_method` varchar(10) DEFAULT NULL COMMENT '默认核算方式: FIFO/WA' AFTER `description`;
