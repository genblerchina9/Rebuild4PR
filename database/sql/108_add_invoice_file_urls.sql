-- ============================================================
-- 发票记录表添加 OFD/XML 文件URL字段
-- 版本: 1.0.0
-- 日期: 2026-03-19
-- 说明: 支持留存 PDF/OFD/XML 三种发票格式
-- ============================================================

-- 添加 OFD 文件地址字段
ALTER TABLE bill_invoice_record
ADD COLUMN ofd_url VARCHAR(500) COMMENT 'OFD文件地址' AFTER pdf_url;

-- 添加 XML 文件地址字段
ALTER TABLE bill_invoice_record
ADD COLUMN xml_url VARCHAR(500) COMMENT 'XML文件地址' AFTER ofd_url;

-- 添加购买方邮箱字段（用于补推邮件）
ALTER TABLE bill_invoice_record
ADD COLUMN buyer_email VARCHAR(100) COMMENT '购买方邮箱' AFTER buyer_name;

-- 验证结果
SELECT '✓ 发票文件URL字段添加完成' AS status;
SELECT COLUMN_NAME, DATA_TYPE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'bill_invoice_record'
  AND COLUMN_NAME IN ('pdf_url', 'ofd_url', 'xml_url', 'buyer_email');
