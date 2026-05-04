-- =============================================================
-- Self-Operated Management Menu Tree
-- 自营管理完整菜单树 (1 top-M + 5 sub-M + 22 C + 27 F = 55 rows)
-- =============================================================

-- =============================================================
-- 1. Top-level directory: 自营管理 (M)
-- =============================================================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681000000000001, '自营管理', 0, 81, 'self-management', NULL, 'M', 1, 1, NULL, 'ShoppingBag', 0, NOW());

-- =============================================================
-- 2. Sub-directories (M-type)
-- =============================================================
-- 2.1 主数据
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681000000000002, '主数据', 2047681000000000001, 1, 'master', NULL, 'M', 1, 1, NULL, 'Database', 0, NOW());

-- 2.2 采购管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681000000000003, '采购管理', 2047681000000000001, 2, 'purchase', NULL, 'M', 1, 1, NULL, 'ShoppingCart', 0, NOW());

-- 2.3 库存管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681000000000004, '库存管理', 2047681000000000001, 3, 'stock', NULL, 'M', 1, 1, NULL, 'Package', 0, NOW());

-- 2.4 销售管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681000000000005, '销售管理', 2047681000000000001, 4, 'sales', NULL, 'M', 1, 1, NULL, 'TrendingUp', 0, NOW());

-- 2.5 结算付款
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681000000000006, '结算付款', 2047681000000000001, 5, 'settlement', NULL, 'M', 1, 1, NULL, 'CreditCard', 0, NOW());

-- =============================================================
-- 3. C-type menus (page menus)
-- =============================================================

-- ----- 3.1 主数据 C-menus -----
-- 供应商档案
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000000001, '供应商档案', 2047681000000000002, 1, 'partner-list', 'self/master/PartnerList', 'C', 1, 1, 'self:partner:list', 'Users', 0, NOW());

-- 自营商品
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000000002, '自营商品', 2047681000000000002, 2, 'product-list', 'self/master/ProductList', 'C', 1, 1, 'self:product:list', 'PackageOpen', 0, NOW());

-- 商品类目
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000000003, '商品类目', 2047681000000000002, 3, 'category-list', 'self/master/CategoryList', 'C', 1, 1, 'self:category:list', 'ListTree', 0, NOW());

-- 仓库管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000000004, '仓库管理', 2047681000000000002, 4, 'warehouse-list', 'self/master/WarehouseList', 'C', 1, 1, 'self:warehouse:list', 'Warehouse', 0, NOW());

-- 核算方式配置
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000000005, '核算方式配置', 2047681000000000002, 5, 'costing-config', 'self/master/CostingConfig', 'C', 1, 1, 'self:costing:config', 'Calculator', 0, NOW());

-- ----- 3.2 采购管理 C-menus -----
-- 采购合同
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000000001, '采购合同', 2047681000000000003, 1, 'purchase-contract', 'self/purchase/PurchaseContract', 'C', 1, 1, 'self:purchase:contract', 'FileText', 0, NOW());

-- 采购订单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000000002, '采购订单', 2047681000000000003, 2, 'purchase-order', 'self/purchase/PurchaseOrder', 'C', 1, 1, 'self:purchase:order', 'ClipboardList', 0, NOW());

-- 采购入库
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000000003, '采购入库', 2047681000000000003, 3, 'inbound-list', 'self/purchase/InboundList', 'C', 1, 1, 'self:inbound:list', 'PackagePlus', 0, NOW());

-- 采购退货
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000000004, '采购退货', 2047681000000000003, 4, 'purchase-return', 'self/purchase/PurchaseReturn', 'C', 1, 1, 'self:purchase:return', 'RotateCcw', 0, NOW());

-- ----- 3.3 库存管理 C-menus -----
-- 实时库存
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000001, '实时库存', 2047681000000000004, 1, 'stock-realtime', 'self/stock/StockRealtime', 'C', 1, 1, 'self:stock:realtime', 'BarChart3', 0, NOW());

-- 库存批次
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000002, '库存批次', 2047681000000000004, 2, 'stock-batch', 'self/stock/StockBatch', 'C', 1, 1, 'self:stock:batch', 'Layers', 0, NOW());

-- 库存调拨
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000003, '库存调拨', 2047681000000000004, 3, 'transfer-list', 'self/stock/TransferList', 'C', 1, 1, 'self:transfer:list', 'ArrowLeftRight', 0, NOW());

-- 库存盘点
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000004, '库存盘点', 2047681000000000004, 4, 'stocktake-list', 'self/stock/StocktakeList', 'C', 1, 1, 'self:stocktake:list', 'CheckSquare', 0, NOW());

-- 损溢管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000005, '损溢管理', 2047681000000000004, 5, 'loss-list', 'self/stock/LossList', 'C', 1, 1, 'self:loss:list', 'AlertTriangle', 0, NOW());

-- 负库存预警
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000006, '负库存预警', 2047681000000000004, 6, 'stock-negative', 'self/stock/StockNegative', 'C', 1, 1, 'self:stock:negative', 'AlertCircle', 0, NOW());

-- 暂估成本调整
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000000007, '暂估成本调整', 2047681000000000004, 7, 'cost-adjustment', 'self/stock/CostAdjustment', 'C', 1, 1, 'self:cost:adjustment', 'RefreshCcw', 0, NOW());

-- ----- 3.4 销售管理 C-menus -----
-- 销售单录入
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681400000000001, '销售单录入', 2047681000000000005, 1, 'sales-order-create', 'self/sales/SalesOrderCreate', 'C', 1, 1, 'sales:order:create', 'Receipt', 0, NOW());

-- ----- 3.5 结算付款 C-menus -----
-- 进项发票管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000000001, '进项发票管理', 2047681000000000006, 1, 'invoice-input', 'self/settlement/InvoiceInput', 'C', 1, 1, 'self:invoice:input', 'FileInput', 0, NOW());

-- 应付账款
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000000002, '应付账款', 2047681000000000006, 2, 'payable-list', 'self/settlement/PayableList', 'C', 1, 1, 'self:payable:list', 'BookOpen', 0, NOW());

-- 付款审批
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000000003, '付款审批', 2047681000000000006, 3, 'payment-approve', 'self/settlement/PaymentApprove', 'C', 1, 1, 'self:payment:approve', 'CheckCircle', 0, NOW());

-- 付款单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000000004, '付款单', 2047681000000000006, 4, 'payment-list', 'self/settlement/PaymentList', 'C', 1, 1, 'self:payment:list', 'Banknote', 0, NOW());

-- 代销月结对账
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000000005, '代销月结对账', 2047681000000000006, 5, 'consign-settle', 'self/settlement/ConsignSettle', 'C', 1, 1, 'self:consign:settle', 'FileSpreadsheet', 0, NOW());

-- =============================================================
-- 4. F-type buttons (permission controls)
-- =============================================================

-- ----- 4.1 仓库管理 buttons (3) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000001001, '新增仓库', 2047681100000000004, 1, '', '', 'F', 1, 1, 'self:warehouse:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000001002, '编辑仓库', 2047681100000000004, 2, '', '', 'F', 1, 1, 'self:warehouse:edit', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000001003, '删除仓库', 2047681100000000004, 3, '', '', 'F', 1, 1, 'self:warehouse:delete', NULL, 0, NOW());

-- ----- 4.2 核算方式配置 buttons (1) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681100000002001, '编辑核算方式', 2047681100000000005, 1, '', '', 'F', 1, 1, 'self:costing:edit', NULL, 0, NOW());

-- ----- 4.3 采购合同 buttons (4) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000001001, '创建采购合同', 2047681200000000001, 1, '', '', 'F', 1, 1, 'self:purchase:contract:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000001002, '编辑采购合同', 2047681200000000001, 2, '', '', 'F', 1, 1, 'self:purchase:contract:edit', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000001003, '删除采购合同', 2047681200000000001, 3, '', '', 'F', 1, 1, 'self:purchase:contract:delete', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000001004, '提交采购合同', 2047681200000000001, 4, '', '', 'F', 1, 1, 'self:purchase:contract:submit', NULL, 0, NOW());

-- ----- 4.4 采购订单 buttons (3) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000002001, '创建采购订单', 2047681200000000002, 1, '', '', 'F', 1, 1, 'self:purchase:order:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000002002, '编辑采购订单', 2047681200000000002, 2, '', '', 'F', 1, 1, 'self:purchase:order:edit', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000002003, '删除采购订单', 2047681200000000002, 3, '', '', 'F', 1, 1, 'self:purchase:order:delete', NULL, 0, NOW());

-- ----- 4.5 采购入库 buttons (3) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000003001, '创建采购入库', 2047681200000000003, 1, '', '', 'F', 1, 1, 'self:inbound:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000003002, '编辑采购入库', 2047681200000000003, 2, '', '', 'F', 1, 1, 'self:inbound:edit', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000003003, '删除采购入库', 2047681200000000003, 3, '', '', 'F', 1, 1, 'self:inbound:delete', NULL, 0, NOW());

-- ----- 4.6 采购退货 buttons (2) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000004001, '创建采购退货', 2047681200000000004, 1, '', '', 'F', 1, 1, 'self:purchase:return:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681200000004002, '删除采购退货', 2047681200000000004, 2, '', '', 'F', 1, 1, 'self:purchase:return:delete', NULL, 0, NOW());

-- ----- 4.7 库存调拨 buttons (2) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000001001, '创建库存调拨', 2047681300000000003, 1, '', '', 'F', 1, 1, 'self:transfer:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000001002, '删除库存调拨', 2047681300000000003, 2, '', '', 'F', 1, 1, 'self:transfer:delete', NULL, 0, NOW());

-- ----- 4.8 库存盘点 buttons (2) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000002001, '创建库存盘点', 2047681300000000004, 1, '', '', 'F', 1, 1, 'self:stocktake:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000002002, '删除库存盘点', 2047681300000000004, 2, '', '', 'F', 1, 1, 'self:stocktake:delete', NULL, 0, NOW());

-- ----- 4.9 损溢管理 buttons (1) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000003001, '确认损溢', 2047681300000000005, 1, '', '', 'F', 1, 1, 'self:loss:confirm', NULL, 0, NOW());

-- ----- 4.10 暂估成本调整 buttons (1) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681300000004001, '编辑暂估成本调整', 2047681300000000007, 1, '', '', 'F', 1, 1, 'self:cost:adjustment:edit', NULL, 0, NOW());

-- ----- 4.11 销售单录入 buttons (2) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681400000001001, '创建销售单', 2047681400000000001, 1, '', '', 'F', 1, 1, 'sales:order:create', NULL, 0, NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681400000001002, '编辑销售单', 2047681400000000001, 2, '', '', 'F', 1, 1, 'sales:order:edit', NULL, 0, NOW());

-- ----- 4.12 付款审批 buttons (1) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000001001, '审批付款', 2047681500000000003, 1, '', '', 'F', 1, 1, 'self:payment:approve', NULL, 0, NOW());

-- ----- 4.13 付款单 buttons (1) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000002001, '创建付款单', 2047681500000000004, 1, '', '', 'F', 1, 1, 'self:payment:create', NULL, 0, NOW());

-- ----- 4.14 代销月结对账 buttons (1) -----
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, deleted, create_time)
VALUES (2047681500000003001, '确认对账', 2047681500000000005, 1, '', '', 'F', 1, 1, 'self:consign:settle:confirm', NULL, 0, NOW());
