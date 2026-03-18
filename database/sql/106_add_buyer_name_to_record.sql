-- 为发票记录表添加购买方名称字段
ALTER TABLE bill_invoice_record ADD COLUMN buyer_name VARCHAR(100) COMMENT '购买方名称（从申请表冗余）';

-- 更新现有记录的 buyer_name（从申请表同步）
UPDATE bill_invoice_record r
SET buyer_name = (SELECT buyer_name FROM bill_invoice_request WHERE id = r.request_id)
WHERE r.buyer_name IS NULL;
