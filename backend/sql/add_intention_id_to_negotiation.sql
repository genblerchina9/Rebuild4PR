-- 为 merchant_negotiation 表添加 intention_id 列
-- 用于关联意向记录，支持在意向详情页显示洽谈记录

ALTER TABLE merchant_negotiation
ADD COLUMN intention_id bigint NULL COMMENT '关联意向ID' AFTER task_id;

-- 添加索引以提升查询性能
CREATE INDEX idx_merchant_negotiation_intention_id ON merchant_negotiation(intention_id);
