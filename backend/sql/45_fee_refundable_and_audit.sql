-- =====================================================
-- 费用审核确认 + 可退还费用 字段增强
-- 请逐条执行，或确保 SQL 客户端的 delimiter 为 ;
-- =====================================================

-- 1. base_fee_item 增加可退还默认标志
ALTER TABLE base_fee_item ADD COLUMN is_refundable TINYINT DEFAULT 0 COMMENT '是否可退还(0否1是)';

-- 2. 押金类费用项默认设为可退还
UPDATE base_fee_item SET is_refundable = 1 WHERE item_category = 'DEPOSIT';

-- 3. contract_monthly_fee 增加可退还标志
ALTER TABLE contract_monthly_fee ADD COLUMN is_refundable TINYINT DEFAULT 0 COMMENT '是否可退还(0否1是)';

-- 4. contract_monthly_fee 增加退还状态
ALTER TABLE contract_monthly_fee ADD COLUMN refund_status VARCHAR(20) DEFAULT 'NONE' COMMENT '退还状态(NONE/PENDING_REFUND/REFUNDED)';

-- 5. contract_monthly_fee 增加退还金额
ALTER TABLE contract_monthly_fee ADD COLUMN refund_amount DECIMAL(14,2) DEFAULT NULL COMMENT '退还金额';

-- 6. contract_monthly_fee 增加退还时间
ALTER TABLE contract_monthly_fee ADD COLUMN refund_time DATETIME DEFAULT NULL COMMENT '退还时间';

-- 7. contract_monthly_fee 增加退还备注
ALTER TABLE contract_monthly_fee ADD COLUMN refund_remark VARCHAR(500) DEFAULT NULL COMMENT '退还备注';

-- 8. 将已有 MANUAL/IMPORTED 费用的 status 从 PENDING 改为 DRAFT（未关联账单的）
UPDATE contract_monthly_fee
SET status = 'DRAFT'
WHERE fee_source IN ('MANUAL', 'IMPORTED')
  AND payment_plan_id IS NULL
  AND status = 'PENDING'
  AND deleted = 0;
