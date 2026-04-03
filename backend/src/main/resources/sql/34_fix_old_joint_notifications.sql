-- =====================================================
-- 34_fix_old_joint_notifications.sql
-- 修复旧联营合同通知的链接和标题
-- 这些通知是在修复模板前生成的，link 指向了租赁合同页面
-- =====================================================

-- 修复联营合同通知的 link：/contract/rent → /contract/joint-contract
UPDATE sys_notification
SET link = REPLACE(link, '/contract/rent?id=', '/contract/joint-contract?id=')
WHERE title LIKE '%联营%'
  AND link LIKE '/contract/rent%';
