-- 合同对比增强：contract_history 增加结构化变更差异字段
ALTER TABLE contract_history ADD COLUMN change_diff TEXT DEFAULT NULL COMMENT '结构化变更差异JSON';
