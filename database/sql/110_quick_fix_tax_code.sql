-- =====================================================
-- 快速修复：只添加末级编码30405020204
-- 不清空现有数据，安全更新
-- =====================================================

-- 添加新的末级编码
INSERT IGNORE INTO tax_classify_code (id, code, name, parent_code, level, is_leaf, tax_rate, sort_order, status)
VALUES (50212, '30405020204', '商业营业用房经营租赁服务', '3040502', 3, 1, 0.09, 522, 1);

-- 如果需要添加父级编码（如果不存在）
INSERT IGNORE INTO tax_classify_code (id, code, name, parent_code, level, is_leaf, tax_rate, sort_order, status)
VALUES (5021, '3040502', '不动产经营租赁', '30405', 2, 0, 0.09, 52, 1);

-- 更新费用项23001使用新编码
UPDATE base_fee_item
SET
    tax_code_id = 50212,
    tax_classify_code = '30405020204',
    invoice_goods_name = '商业营业用房经营租赁服务*租金',
    tax_rate = 0.09
WHERE id = 23001;

-- 验证结果
SELECT '费用项更新结果：' as info;
SELECT id, item_name, tax_classify_code, invoice_goods_name, tax_rate
FROM base_fee_item WHERE id = 23001;

SELECT '税收分类编码验证：' as info;
SELECT id, code, name, is_leaf
FROM tax_classify_code WHERE code = '30405020204';
