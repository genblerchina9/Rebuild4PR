-- 添加递增配置相关字段
-- increase_method: 递增方式 PERCENT-固定比例, FIXED-固定金额
-- increase_value: 递增值（比例%或金额元）
-- 注：递增是针对整个分段的系数，后续分段复利累乘

ALTER TABLE contract_period
ADD COLUMN increase_method VARCHAR(20) DEFAULT 'PERCENT' COMMENT '递增方式：PERCENT-固定比例，FIXED-固定金额' AFTER increase_type;

-- 更新现有数据：将 increase_type='PERCENT' 的记录设置 increase_method='PERCENT'
UPDATE contract_period SET increase_method = 'PERCENT' WHERE increase_type = 'PERCENT' AND increase_method IS NULL;
