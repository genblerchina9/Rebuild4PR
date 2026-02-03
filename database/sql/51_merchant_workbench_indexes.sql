-- ================================================
-- 招商工作台索引优化SQL
-- 用于提升图层查询和生命周期计算性能
-- 修复版本 - 适配实际表结构
-- 执行时间: 2026-02-02
-- ================================================

USE mall_manage_system;

-- ================================================
-- 1. 意向表索引优化（图层3招商进度查询）
-- ================================================

-- 检查索引是否已存在
SELECT COUNT(*) INTO @index_exists
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'mall_manage_system'
  AND TABLE_NAME = 'merchant_intention'
  AND INDEX_NAME = 'idx_asset_status_del';

-- 如果不存在则创建
SET @sql = IF(@index_exists = 0,
    'ALTER TABLE merchant_intention ADD INDEX idx_asset_status_del (asset_id, intention_status, deleted) COMMENT "工作台图层查询优化"',
    'SELECT "索引idx_asset_status_del已存在，跳过创建" AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'merchant_intention 索引检查完成' AS step1;

-- ================================================
-- 2. 洽谈记录表索引优化（通过merchant_id优化）
-- 注意：merchant_negotiation表没有asset_id字段，使用merchant_id
-- ================================================

SELECT COUNT(*) INTO @index_exists
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'mall_manage_system'
  AND TABLE_NAME = 'merchant_negotiation'
  AND INDEX_NAME = 'idx_merchant_del';

SET @sql = IF(@index_exists = 0,
    'ALTER TABLE merchant_negotiation ADD INDEX idx_merchant_del (merchant_id, deleted) COMMENT "洽谈计数优化"',
    'SELECT "索引idx_merchant_del已存在，跳过创建" AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'merchant_negotiation 索引检查完成' AS step2;

-- ================================================
-- 3. 商户信息表索引优化（关联查询优化）
-- ================================================

SELECT COUNT(*) INTO @index_exists
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'mall_manage_system'
  AND TABLE_NAME = 'merchant_info'
  AND INDEX_NAME = 'idx_brand';

SET @sql = IF(@index_exists = 0,
    'ALTER TABLE merchant_info ADD INDEX idx_brand (brand_id) COMMENT "品牌关联查询优化"',
    'SELECT "索引idx_brand已存在，跳过创建" AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'merchant_info 索引检查完成' AS step3;

-- ================================================
-- 4. 招商政策表索引优化（业态查询优化）
-- ================================================

SELECT COUNT(*) INTO @index_exists
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = 'mall_manage_system'
  AND TABLE_NAME = 'merchant_policy'
  AND INDEX_NAME = 'idx_business_type_status';

SET @sql = IF(@index_exists = 0,
    'ALTER TABLE merchant_policy ADD INDEX idx_business_type_status (business_type_id, status, deleted) COMMENT "业态政策查询优化"',
    'SELECT "索引idx_business_type_status已存在，跳过创建" AS info');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SELECT 'merchant_policy 索引检查完成' AS step4;

-- ================================================
-- 索引创建完成
-- ================================================

SELECT '招商工作台索引优化完成！' AS message;
