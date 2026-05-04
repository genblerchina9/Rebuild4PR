-- =============================================================
-- Phase 0-B · Task 6
-- 重命名 joint_settlement → business_settlement
-- spec §2.3.7：统一结算域命名
-- 子表 joint_settlement_fee / joint_settlement_item 暂不重命名（spec 仅要求父表）
-- =============================================================
RENAME TABLE joint_settlement TO business_settlement;
