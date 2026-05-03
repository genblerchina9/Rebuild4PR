-- P0 报表菜单注册 + 权限按钮
-- 执行前请先确认现有菜单ID，避免冲突

-- ==================== 资产报表子菜单 ====================

-- R2: 合同台账（资产报表下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6014, 6010, '合同台账', 'contract-ledger', 'report/asset/ContractLedger', 'C', 4, 'FileText', 1, 1, NOW());

-- R2 合同台账 权限按钮
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (601401, 6014, '查询', '', '', 'F', 'report:asset:contractLedger', 1, 1, 1, NOW());

-- R3: 空置资产明细（资产报表下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6015, 6010, '空置资产明细', 'vacant-asset', 'report/asset/VacantAssetDetail', 'C', 5, 'Square', 1, 1, NOW());

-- R3 空置资产明细 权限按钮
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (601501, 6015, '查询', '', '', 'F', 'report:asset:vacantAsset', 1, 1, 1, NOW());

-- ==================== 财务报表子菜单 ====================

-- R1: 应收明细台账（财务报表下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6033, 6030, '应收明细', 'receivable-detail', 'report/finance/ReceivableDetail', 'C', 3, 'FileSpreadsheet', 1, 1, NOW());

-- R1 应收明细 权限按钮
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (603301, 6033, '查询', '', '', 'F', 'report:finance:receivable', 1, 1, 1, NOW());

-- R4: 账龄分析表（财务报表下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6034, 6030, '账龄分析', 'aging-analysis', 'report/finance/AgingAnalysis', 'C', 4, 'BarChart3', 1, 1, NOW());

-- R4 账龄分析 权限按钮
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (603401, 6034, '查询', '', '', 'F', 'report:finance:aging', 1, 1, 1, NOW());

-- ==================== 给管理员角色授权 ====================
-- 假设 admin 角色 id = 1
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 6014), (1, 601401),
(1, 6015), (1, 601501),
(1, 6033), (1, 603301),
(1, 6034), (1, 603401);

-- ==================== P1 报表菜单注册 ====================

-- R5: 收款对账表（财务报表 6030 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6035, 6030, '收款对账', 'payment-reconciliation', 'report/finance/PaymentReconciliation', 'C', 5, 'CheckSquare', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (603501, 6035, '查询', '', '', 'F', 'report:finance:reconciliation', 1, 1, 1, NOW());

-- R6: 续签预警表（资产报表 6010 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6016, 6010, '续签预警', 'renewal-warning', 'report/asset/RenewalWarning', 'C', 6, 'RefreshCw', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (601601, 6016, '查询', '', '', 'F', 'report:asset:renewalWarning', 1, 1, 1, NOW());

-- R7: 洽谈跟进明细表（招商报表 6020 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6025, 6020, '洽谈明细', 'negotiation-detail', 'report/leasing/NegotiationDetail', 'C', 5, 'MessageSquare', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (602501, 6025, '查询', '', '', 'F', 'report:leasing:negotiationDetail', 1, 1, 1, NOW());

-- R8: 销售上报汇总表（营运报表 6040 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6045, 6040, '销售汇总', 'sales-summary', 'report/operation/SalesSummary', 'C', 5, 'TrendingUp', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (604501, 6045, '查询', '', '', 'F', 'report:operation:salesSummary', 1, 1, 1, NOW());

-- R9: 工单处理明细表（物业报表 6070 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6054, 6070, '工单明细', 'work-order-detail', 'report/property/WorkOrderDetail', 'C', 6, 'ClipboardList', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (605401, 6054, '查询', '', '', 'F', 'report:property:workOrderDetail', 1, 1, 1, NOW());

-- P1 管理员角色授权
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 6035), (1, 603501),
(1, 6016), (1, 601601),
(1, 6025), (1, 602501),
(1, 6045), (1, 604501),
(1, 6054), (1, 605401);

-- ==================== P2 报表菜单注册 ====================

-- R10: 保证金台账（财务报表 6030 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6036, 6030, '保证金台账', 'deposit-ledger', 'report/finance/DepositLedger', 'C', 6, 'Shield', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (603601, 6036, '查询', '', '', 'F', 'report:finance:depositLedger', 1, 1, 1, NOW());

-- R11: 意向转化分析（招商报表 6020 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6026, 6020, '意向转化', 'intention-conversion', 'report/leasing/IntentionConversion', 'C', 6, 'GitBranch', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (602601, 6026, '查询', '', '', 'F', 'report:leasing:intentionConversion', 1, 1, 1, NOW());

-- R12: 租售比分析（营运报表 6040 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6046, 6040, '租售比分析', 'rent-sales-ratio', 'report/operation/RentSalesRatio', 'C', 6, 'Percent', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (604601, 6046, '查询', '', '', 'F', 'report:operation:rentSalesRatio', 1, 1, 1, NOW());

-- R13: 能耗分摊明细（物业报表 6070 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6055, 6070, '能耗分摊', 'energy-allocation', 'report/property/EnergyAllocation', 'C', 7, 'Zap', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (605501, 6055, '查询', '', '', 'F', 'report:property:energyAllocation', 1, 1, 1, NOW());

-- R14: 逾期明细表（财务报表 6030 下）
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, order_num, icon, visible, status, create_time)
VALUES (6037, 6030, '逾期明细', 'overdue-detail', 'report/finance/OverdueDetail', 'C', 7, 'AlertTriangle', 1, 1, NOW());
INSERT INTO sys_menu (id, parent_id, menu_name, path, component, menu_type, perms, order_num, visible, status, create_time)
VALUES (603701, 6037, '查询', '', '', 'F', 'report:finance:overdueDetail', 1, 1, 1, NOW());

-- P2 管理员角色授权
INSERT INTO sys_role_menu (role_id, menu_id) VALUES
(1, 6036), (1, 603601),
(1, 6026), (1, 602601),
(1, 6046), (1, 604601),
(1, 6055), (1, 605501),
(1, 6037), (1, 603701);
