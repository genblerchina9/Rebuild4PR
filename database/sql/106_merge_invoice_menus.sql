-- 合并发票处理和发票记录为一个页面
-- 执行时间: 2026-03-17

-- 1. 更新菜单1802（开票处理）为合并后的发票管理页面
UPDATE sys_menu SET
    menu_name = '发票管理',
    component = 'payment/invoice/index',
    perms = 'invoice:process:list,invoice:process:query,invoice:process:issue,invoice:record:list,invoice:record:query,invoice:record:detail,invoice:record:redFlush,invoice:record:deliver'
WHERE id = 1802;

-- 2. 隐藏菜单1803（发票记录），因为已合并到1802
UPDATE sys_menu SET visible = 0 WHERE id = 1803;

-- 3. 更新菜单1801（开票申请）的路径，使其更清晰
-- UPDATE sys_menu SET menu_name = '开票申请' WHERE id = 1801;
