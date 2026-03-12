-- database/sql/99_merchant_invoice_info_enhancement.sql
-- =============================================
-- 商户表开票信息扩展
-- 创建日期: 2026-03-12
-- Phase: 数电票开票系统
-- =============================================

-- 为商户表新增开票信息字段
ALTER TABLE merchant
  ADD COLUMN invoice_title_type TINYINT DEFAULT 1 COMMENT '开票抬头类型: 1=企业 2=个人',
  ADD COLUMN invoice_title_name VARCHAR(100) COMMENT '开票抬头名称',
  ADD COLUMN invoice_tax_no VARCHAR(30) COMMENT '税号',
  ADD COLUMN invoice_phone VARCHAR(20) COMMENT '开票联系电话',
  ADD COLUMN invoice_email VARCHAR(100) COMMENT '开票接收邮箱',
  ADD COLUMN invoice_open_id VARCHAR(100) COMMENT '微信OpenId（用于微信卡包交付）';