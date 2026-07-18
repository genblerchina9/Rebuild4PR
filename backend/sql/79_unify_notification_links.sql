-- =====================================================
-- 统一所有工作流通知链接为稳定业务路径
-- 规则：/{业务}/detail/{bizId}，不再跟菜单层级耦合
-- =====================================================

-- ==================== 1. 更新通知模板 link_pattern ====================

-- 租赁合同：/contract/rent?id= → /contract/detail/
UPDATE sys_notification_template SET link_pattern = '/contract/detail/{bizId}' WHERE template_key IN ('CONTRACT_APPROVED','CONTRACT_REJECTED','EXPIRING_CONTRACT','OVERDUE_CONTRACT');

-- 联营合同：/contract/joint-contract?id= → /joint-contract/detail/
UPDATE sys_notification_template SET link_pattern = '/joint-contract/detail/{bizId}' WHERE template_key IN ('JOINT_CONTRACT_APPROVED','JOINT_CONTRACT_REJECTED','JOINT_CONTRACT_SUBMITTED');

-- 账单（部分已正确使用 /bill/detail/，部分还在用 /payment/billing）
UPDATE sys_notification_template SET link_pattern = '/bill/detail/{bizId}' WHERE template_key IN ('BILL_APPROVED','BILL_CONFIRMED','BILL_MERCHANT_CONFIRMED','BILL_OPERATION_APPROVED','BILL_OPERATION_TASK','BILL_READY_FOR_CONFIRM','BILL_REJECTED','OVERDUE_BILL');
-- 账单逾期批量通知（无bizId，保持原路径）
-- BILL_OVERDUE_BATCH 保持 /payment/billing?status=OVERDUE 不变

-- 联营结算：/payment/joint-settlement?id= → /settlement/detail/
UPDATE sys_notification_template SET link_pattern = '/settlement/detail/{bizId}' WHERE template_key IN ('SETTLEMENT_APPROVED','SETTLEMENT_OPERATION_APPROVED','SETTLEMENT_OPERATION_TASK','SETTLEMENT_REJECTED');

-- 采购合同：统一为 /purchase-contract/detail/
UPDATE sys_notification_template SET link_pattern = '/purchase-contract/detail/{bizId}' WHERE template_key IN ('PURCHASE_CONTRACT_SUBMITTED','PURCHASE_CONTRACT_APPROVED','PURCHASE_CONTRACT_REJECTED');

-- 意向：/merchant/intention?id= → /intention/detail/
UPDATE sys_notification_template SET link_pattern = '/intention/detail/{bizId}' WHERE template_key IN ('INTENTION_CONFIRMED','INTENTION_REJECTED','INTENTION_SUBMITTED','EXPIRING_INTENTION');

-- 装修：/operation/renovation?id= → /renovation/detail/
UPDATE sys_notification_template SET link_pattern = '/renovation/detail/{bizId}' WHERE template_key IN ('RENOVATION_BLUEPRINT_APPROVED','RENOVATION_BLUEPRINT_REJECTED','RENOVATION_BLUEPRINT_SUBMITTED','RENOVATION_ENTRY_APPROVED','RENOVATION_INSPECTION_FAILED','RENOVATION_INSPECTION_PASSED','RENOVATION_OPENED','OVERDUE_RENOVATION');

-- ==================== 2. 修复已发出的旧通知链接 ====================

-- 租赁合同旧链接
UPDATE sys_notification SET link = REPLACE(link, '/contract/rent?id=', '/contract/detail/') WHERE link LIKE '/contract/rent?id=%';

-- 联营合同旧链接
UPDATE sys_notification SET link = REPLACE(link, '/contract/joint-contract?id=', '/joint-contract/detail/') WHERE link LIKE '/contract/joint-contract?id=%';

-- 账单旧链接（带 query 参数格式的）
UPDATE sys_notification SET link = REPLACE(link, '/payment/billing?id=', '/bill/detail/') WHERE link LIKE '/payment/billing?id=%';
UPDATE sys_notification SET link = REPLACE(link, '/payment/bill?id=', '/bill/detail/') WHERE link LIKE '/payment/bill?id=%';

-- 联营结算旧链接
UPDATE sys_notification SET link = REPLACE(link, '/payment/joint-settlement?id=', '/settlement/detail/') WHERE link LIKE '/payment/joint-settlement?id=%';

-- 采购合同旧链接（两种旧格式都要修）
UPDATE sys_notification SET link = REPLACE(link, '/self/purchase-contract?id=', '/purchase-contract/detail/') WHERE link LIKE '/self/purchase-contract?id=%';
UPDATE sys_notification SET link = REPLACE(link, '/self-management/purchase/purchase-contract?id=', '/purchase-contract/detail/') WHERE link LIKE '/self-management/purchase/purchase-contract?id=%';

-- 意向旧链接
UPDATE sys_notification SET link = REPLACE(link, '/merchant/intention?id=', '/intention/detail/') WHERE link LIKE '/merchant/intention?id=%';

-- 装修旧链接
UPDATE sys_notification SET link = REPLACE(link, '/operation/renovation?id=', '/renovation/detail/') WHERE link LIKE '/operation/renovation?id=%';

-- ==================== 验证 ====================
-- SELECT template_key, link_pattern FROM sys_notification_template WHERE status = 1 AND link_pattern LIKE '%detail%' ORDER BY template_key;
-- SELECT DISTINCT link FROM sys_notification ORDER BY link;
