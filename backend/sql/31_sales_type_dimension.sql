-- 销售类型维度 DDL
-- 1. merchant_sales_item 加销售类型
ALTER TABLE merchant_sales_item
  ADD COLUMN sales_type VARCHAR(20) NOT NULL DEFAULT 'OTHER' COMMENT '销售类型: DINE_IN/TAKEOUT/GROUP_BUY/DELIVERY/ONLINE/OFFLINE/OTHER';

-- 2. 拆除旧唯一约束（允许多次提报）
ALTER TABLE merchant_sales_report DROP INDEX uk_merchant_period;

-- 3. 新增字典类型
INSERT INTO sys_dict (id, dict_name, dict_type, status, create_time)
SELECT MAX(id) + 1, '销售类型', 'sales_type', 1, NOW() FROM sys_dict;

-- 4. 新增字典数据（dict_id 需替换为实际值）
SET @dict_id = (SELECT id FROM sys_dict WHERE dict_type = 'sales_type');
INSERT INTO sys_dict_item (id, dict_id, dict_sort, dict_label, dict_value, status, create_time) VALUES
((SELECT MAX(id) + 1 FROM sys_dict_item), @dict_id, 1, '堂食', 'DINE_IN', 1, NOW()),
((SELECT MAX(id) + 2 FROM sys_dict_item), @dict_id, 2, '外卖', 'TAKEOUT', 1, NOW()),
((SELECT MAX(id) + 3 FROM sys_dict_item), @dict_id, 3, '团购', 'GROUP_BUY', 1, NOW()),
((SELECT MAX(id) + 4 FROM sys_dict_item), @dict_id, 4, '配送', 'DELIVERY', 1, NOW()),
((SELECT MAX(id) + 5 FROM sys_dict_item), @dict_id, 5, '线上电商', 'ONLINE', 1, NOW()),
((SELECT MAX(id) + 6 FROM sys_dict_item), @dict_id, 6, '线下门店', 'OFFLINE', 1, NOW()),
((SELECT MAX(id) + 7 FROM sys_dict_item), @dict_id, 7, '其他', 'OTHER', 1, NOW());
