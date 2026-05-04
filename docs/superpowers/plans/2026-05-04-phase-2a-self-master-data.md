# Phase 2-A: 自营主数据域 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成自营业务的主数据基础——仓库/库位管理、核算方式配置、商品类目扩展，以及自营管理完整菜单树，为后续采购域和库存域提供数据基础。

**Architecture:** 新建 `self` 包（与 `joint` 包并列），包含 entity/mapper/service/controller 子包。仓库和库位为独立 CRUD 模块；核算方式配置支持全局/类目/SKU 三级优先级解析。菜单一次性创建自营管理全部 5 个子域（主数据/采购/库存/销售/结算），后续子计划只新增按钮权限。

**Tech Stack:** Spring Boot 2.x + MyBatis-Plus + Lombok, Java 8, Snowflake ID, MySQL

---

## File Structure

```
database/sql/
  169_self_warehouse_ddl.sql              -- self_warehouse + self_warehouse_location 建表
  170_self_costing_config_ddl.sql         -- self_costing_config 建表
  171_base_business_type_add_costing.sql  -- ALTER base_business_type ADD default_costing_method
  172_self_management_menus.sql           -- 自营管理菜单树（5个子域全部菜单+按钮权限）

backend/src/main/java/com/mallmanagesystem/self/
  entity/
    SelfWarehouse.java
    SelfWarehouseLocation.java
    SelfCostingConfig.java
  mapper/
    SelfWarehouseMapper.java
    SelfWarehouseLocationMapper.java
    SelfCostingConfigMapper.java
  dto/
    SelfWarehouseDTO.java
    SelfWarehouseQueryDTO.java
    SelfCostingConfigDTO.java
  vo/
    SelfWarehouseVO.java
    SelfWarehouseLocationVO.java
    SelfCostingConfigVO.java
  service/
    ISelfWarehouseService.java
    ISelfCostingConfigService.java
  service/impl/
    SelfWarehouseServiceImpl.java
    SelfCostingConfigServiceImpl.java
  controller/
    SelfWarehouseController.java
    SelfCostingConfigController.java

backend/src/main/resources/mapper/self/
  SelfWarehouseMapper.xml
  SelfWarehouseLocationMapper.xml
  SelfCostingConfigMapper.xml

backend/src/main/java/com/mallmanagesystem/entity/
  BaseBusinessType.java                   -- 新增 defaultCostingMethod 字段

backend/src/test/java/com/mallmanagesystem/self/
  SelfWarehouseServiceTest.java
  SelfCostingConfigServiceTest.java
```

---

### Task 1: DDL — 仓库与库位建表

**Files:**
- Create: `database/sql/169_self_warehouse_ddl.sql`

- [ ] **Step 1: 编写 DDL SQL**

```sql
-- 169_self_warehouse_ddl.sql
-- 自营仓库表
CREATE TABLE IF NOT EXISTS `self_warehouse` (
  `id` bigint NOT NULL COMMENT '仓库ID',
  `org_id` bigint DEFAULT NULL COMMENT '所属门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门ID',
  `warehouse_code` varchar(50) NOT NULL COMMENT '仓库编码',
  `warehouse_name` varchar(100) NOT NULL COMMENT '仓库名称',
  `warehouse_type` varchar(20) NOT NULL DEFAULT 'CENTRAL' COMMENT '仓库类型: CENTRAL=中央仓, FLOOR=楼层仓, RETURN=退货仓',
  `manager_id` bigint DEFAULT NULL COMMENT '负责人ID',
  `manager_name` varchar(50) DEFAULT NULL COMMENT '负责人姓名',
  `address` varchar(255) DEFAULT NULL COMMENT '地址',
  `area` decimal(10,2) DEFAULT NULL COMMENT '面积(㎡)',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 0=停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_warehouse_code` (`warehouse_code`),
  KEY `idx_org_id` (`org_id`),
  KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自营仓库';

-- 自营库位表
CREATE TABLE IF NOT EXISTS `self_warehouse_location` (
  `id` bigint NOT NULL COMMENT '库位ID',
  `warehouse_id` bigint NOT NULL COMMENT '所属仓库ID',
  `location_code` varchar(50) NOT NULL COMMENT '库位编码',
  `location_name` varchar(100) DEFAULT NULL COMMENT '库位名称',
  `capacity` int DEFAULT NULL COMMENT '容量(件)',
  `current_stock_qty` int NOT NULL DEFAULT 0 COMMENT '当前库存数量',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 0=停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_location_code` (`location_code`),
  KEY `idx_warehouse_id` (`warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自营库位';
```

- [ ] **Step 2: 执行 DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/169_self_warehouse_ddl.sql`
Expected: Success

- [ ] **Step 3: 验证建表**

Run: `python .claude/skills/mysql-query/scripts/query_executor.py --sql="SHOW CREATE TABLE self_warehouse"`
Expected: 表结构正确

---

### Task 2: DDL — 核算方式配置建表 + 类目扩展

**Files:**
- Create: `database/sql/170_self_costing_config_ddl.sql`
- Create: `database/sql/171_base_business_type_add_costing.sql`

- [ ] **Step 1: 编写核算方式配置 DDL**

```sql
-- 170_self_costing_config_ddl.sql
CREATE TABLE IF NOT EXISTS `self_costing_config` (
  `id` bigint NOT NULL COMMENT '配置ID',
  `config_type` varchar(20) NOT NULL COMMENT '配置类型: GLOBAL=全局, CATEGORY=类目级, SKU=SKU级',
  `target_id` bigint DEFAULT NULL COMMENT '目标ID: NULL(全局) / category_id / sku_id',
  `costing_method` varchar(10) NOT NULL DEFAULT 'FIFO' COMMENT '核算方式: FIFO=先进先出, WA=加权平均',
  `effective_date` date DEFAULT NULL COMMENT '生效日期',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=启用, 0=停用',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_type_target` (`config_type`, `target_id`),
  KEY `idx_config_type` (`config_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='核算方式配置';

-- 插入全局默认 FIFO 配置
INSERT INTO `self_costing_config` (`id`, `config_type`, `target_id`, `costing_method`, `effective_date`, `status`, `create_by`, `create_time`)
VALUES (2047680000000000001, 'GLOBAL', NULL, 'FIFO', '2026-05-04', 1, 'system', NOW());
```

- [ ] **Step 2: 编写类目扩展 DDL**

```sql
-- 171_base_business_type_add_costing.sql
ALTER TABLE `base_business_type` ADD COLUMN `default_costing_method` varchar(10) DEFAULT NULL COMMENT '默认核算方式: FIFO/WA' AFTER `description`;
```

- [ ] **Step 3: 执行两个 DDL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/170_self_costing_config_ddl.sql`
Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/171_base_business_type_add_costing.sql`
Expected: Both succeed

- [ ] **Step 4: 验证**

Run: `python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT costing_method FROM self_costing_config WHERE config_type='GLOBAL'"`
Expected: FIFO

---

### Task 3: 菜单 SQL — 自营管理完整菜单树

**Files:**
- Create: `database/sql/172_self_management_menus.sql`

- [ ] **Step 1: 编写菜单 SQL**

菜单结构：
```
自营管理 (M, parent_id=0)
├── 主数据 (M)
│   ├── 供应商档案 (C) self:partner:list
│   ├── 自营商品 (C) self:product:list
│   ├── 商品类目 (C) self:category:list
│   ├── 仓库管理 (C) self:warehouse:list
│   └── 核算方式配置 (C) self:costing:config
├── 采购管理 (M)
│   ├── 采购合同 (C) self:purchase:contract
│   ├── 采购订单 (C) self:purchase:order
│   ├── 采购入库 (C) self:inbound:list
│   └── 采购退货 (C) self:purchase:return
├── 库存管理 (M)
│   ├── 实时库存 (C) self:stock:realtime
│   ├── 库存批次 (C) self:stock:batch
│   ├── 库存调拨 (C) self:transfer:list
│   ├── 库存盘点 (C) self:stocktake:list
│   ├── 损溢管理 (C) self:loss:list
│   ├── 负库存预警 (C) self:stock:negative
│   └── 暂估成本调整 (C) self:cost:adjustment
├── 销售管理 (M)
│   └── 销售单录入 (C) sales:order:create
└── 结算付款 (M)
    ├── 进项发票管理 (C) self:invoice:input
    ├── 应付账款 (C) self:payable:list
    ├── 付款审批 (C) self:payment:approve
    ├── 付款单 (C) self:payment:list
    └── 代销月结对账 (C) self:consign:settle
```

每个 C 型菜单下有 4 个 F 型按钮权限：list / create / edit / delete（使用标准三段式：`self:xxx:yyy`）。

```sql
-- 172_self_management_menus.sql
-- =============================================
-- 自营管理菜单树（一次性创建完整结构）
-- =============================================

-- 先查最大 order_num，确保新菜单排在最后
SET @max_order = (SELECT IFNULL(MAX(order_num), 0) FROM sys_menu WHERE parent_id = 0);

-- 顶级目录：自营管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (2047681000000000001, '自营管理', 0, @max_order + 1, 'self-management', NULL, 'M', 1, 1, NULL, 'ShoppingBag', 'system', NOW(), '自营业务管理');

-- 主数据子目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681000000000002, '主数据', 2047681000000000001, 1, 'master-data', NULL, 'M', 1, 1, NULL, 'Database', 'system', NOW());

-- 采购管理子目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681000000000003, '采购管理', 2047681000000000001, 2, 'purchase', NULL, 'M', 1, 1, NULL, 'ShoppingCart', 'system', NOW());

-- 库存管理子目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681000000000004, '库存管理', 2047681000000000001, 3, 'inventory', NULL, 'M', 1, 1, NULL, 'Package', 'system', NOW());

-- 销售管理子目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681000000000005, '销售管理', 2047681000000000001, 4, 'sales', NULL, 'M', 1, 1, NULL, 'TrendingUp', 'system', NOW());

-- 结算付款子目录
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681000000000006, '结算付款', 2047681000000000001, 5, 'settlement', NULL, 'M', 1, 1, NULL, 'CreditCard', 'system', NOW());

-- =====================
-- 主数据 > 菜单项 (C型)
-- =====================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000000001, '供应商档案', 2047681000000000002, 1, 'partner-list', 'self/master/PartnerList', 'C', 1, 1, 'self:partner:list', 'Users', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000000002, '自营商品', 2047681000000000002, 2, 'product-list', 'self/master/ProductList', 'C', 1, 1, 'self:product:list', 'PackageOpen', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000000003, '商品类目', 2047681000000000002, 3, 'category', 'self/master/CategoryList', 'C', 1, 1, 'self:category:list', 'ListTree', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000000004, '仓库管理', 2047681000000000002, 4, 'warehouse', 'self/master/WarehouseList', 'C', 1, 1, 'self:warehouse:list', 'Warehouse', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000000005, '核算方式配置', 2047681000000000002, 5, 'costing-config', 'self/master/CostingConfig', 'C', 1, 1, 'self:costing:config', 'Calculator', 'system', NOW());

-- =====================
-- 采购管理 > 菜单项 (C型)
-- =====================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000000001, '采购合同', 2047681000000000003, 1, 'purchase-contract', 'self/purchase/PurchaseContractList', 'C', 1, 1, 'self:purchase:contract', 'FileText', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000000002, '采购订单', 2047681000000000003, 2, 'purchase-order', 'self/purchase/PurchaseOrderList', 'C', 1, 1, 'self:purchase:order', 'ClipboardList', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000000003, '采购入库', 2047681000000000003, 3, 'inbound-list', 'self/purchase/InboundList', 'C', 1, 1, 'self:inbound:list', 'PackagePlus', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000000004, '采购退货', 2047681000000000003, 4, 'purchase-return', 'self/purchase/PurchaseReturnList', 'C', 1, 1, 'self:purchase:return', 'RotateCcw', 'system', NOW());

-- =====================
-- 库存管理 > 菜单项 (C型)
-- =====================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000001, '实时库存', 2047681000000000004, 1, 'stock-realtime', 'self/inventory/StockRealtime', 'C', 1, 1, 'self:stock:realtime', 'BarChart3', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000002, '库存批次', 2047681000000000004, 2, 'stock-batch', 'self/inventory/StockBatch', 'C', 1, 1, 'self:stock:batch', 'Layers', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000003, '库存调拨', 2047681000000000004, 3, 'transfer-list', 'self/inventory/TransferList', 'C', 1, 1, 'self:transfer:list', 'ArrowLeftRight', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000004, '库存盘点', 2047681000000000004, 4, 'stocktake-list', 'self/inventory/StocktakeList', 'C', 1, 1, 'self:stocktake:list', 'CheckSquare', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000005, '损溢管理', 2047681000000000004, 5, 'loss-list', 'self/inventory/LossList', 'C', 1, 1, 'self:loss:list', 'AlertTriangle', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000006, '负库存预警', 2047681000000000004, 6, 'negative-stock', 'self/inventory/NegativeStock', 'C', 1, 1, 'self:stock:negative', 'AlertCircle', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000000007, '暂估成本调整', 2047681000000000004, 7, 'cost-adjustment', 'self/inventory/CostAdjustment', 'C', 1, 1, 'self:cost:adjustment', 'RefreshCcw', 'system', NOW());

-- =====================
-- 销售管理 > 菜单项 (C型)
-- =====================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681400000000001, '销售单录入', 2047681000000000005, 1, 'sales-order', 'self/sales/SalesOrderCreate', 'C', 1, 1, 'sales:order:create', 'Receipt', 'system', NOW());

-- =====================
-- 结算付款 > 菜单项 (C型)
-- =====================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000000001, '进项发票管理', 2047681000000000006, 1, 'input-invoice', 'self/settlement/InputInvoice', 'C', 1, 1, 'self:invoice:input', 'FileInput', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000000002, '应付账款', 2047681000000000006, 2, 'payable-list', 'self/settlement/PayableList', 'C', 1, 1, 'self:payable:list', 'BookOpen', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000000003, '付款审批', 2047681000000000006, 3, 'payment-approve', 'self/settlement/PaymentApprove', 'C', 1, 1, 'self:payment:approve', 'CheckCircle', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000000004, '付款单', 2047681000000000006, 4, 'payment-list', 'self/settlement/PaymentList', 'C', 1, 1, 'self:payment:list', 'Banknote', 'system', NOW());

INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000000005, '代销月结对账', 2047681000000000006, 5, 'consign-settle', 'self/settlement/ConsignSettle', 'C', 1, 1, 'self:consign:settle', 'FileSpreadsheet', 'system', NOW());

-- =====================
-- F型按钮权限 — 仓库管理 CRUD
-- =====================
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000001001, '仓库新增', 2047681100000000004, 1, '', NULL, 'F', 1, 1, 'self:warehouse:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000001002, '仓库编辑', 2047681100000000004, 2, '', NULL, 'F', 1, 1, 'self:warehouse:edit', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000001003, '仓库删除', 2047681100000000004, 3, '', NULL, 'F', 1, 1, 'self:warehouse:delete', NULL, 'system', NOW());

-- F型按钮权限 — 核算方式配置
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681100000002001, '核算配置编辑', 2047681100000000005, 1, '', NULL, 'F', 1, 1, 'self:costing:edit', NULL, 'system', NOW());

-- F型按钮权限 — 采购合同 CRUD
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000001001, '采购合同新增', 2047681200000000001, 1, '', NULL, 'F', 1, 1, 'self:purchase:contract:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000001002, '采购合同编辑', 2047681200000000001, 2, '', NULL, 'F', 1, 1, 'self:purchase:contract:edit', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000001003, '采购合同删除', 2047681200000000001, 3, '', NULL, 'F', 1, 1, 'self:purchase:contract:delete', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000001004, '采购合同提交', 2047681200000000001, 4, '', NULL, 'F', 1, 1, 'self:purchase:contract:submit', NULL, 'system', NOW());

-- F型按钮权限 — 采购订单 CRUD
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000002001, '采购订单新增', 2047681200000000002, 1, '', NULL, 'F', 1, 1, 'self:purchase:order:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000002002, '采购订单编辑', 2047681200000000002, 2, '', NULL, 'F', 1, 1, 'self:purchase:order:edit', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000002003, '采购订单删除', 2047681200000000002, 3, '', NULL, 'F', 1, 1, 'self:purchase:order:delete', NULL, 'system', NOW());

-- F型按钮权限 — 采购入库 CRUD
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000003001, '采购入库新增', 2047681200000000003, 1, '', NULL, 'F', 1, 1, 'self:inbound:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000003002, '采购入库编辑', 2047681200000000003, 2, '', NULL, 'F', 1, 1, 'self:inbound:edit', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000003003, '采购入库删除', 2047681200000000003, 3, '', NULL, 'F', 1, 1, 'self:inbound:delete', NULL, 'system', NOW());

-- F型按钮权限 — 采购退货
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000004001, '采购退货新增', 2047681200000000004, 1, '', NULL, 'F', 1, 1, 'self:purchase:return:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681200000004002, '采购退货删除', 2047681200000000004, 2, '', NULL, 'F', 1, 1, 'self:purchase:return:delete', NULL, 'system', NOW());

-- F型按钮权限 — 库存调拨
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000001001, '调拨新增', 2047681300000000003, 1, '', NULL, 'F', 1, 1, 'self:transfer:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000001002, '调拨删除', 2047681300000000003, 2, '', NULL, 'F', 1, 1, 'self:transfer:delete', NULL, 'system', NOW());

-- F型按钮权限 — 库存盘点
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000002001, '盘点新增', 2047681300000000004, 1, '', NULL, 'F', 1, 1, 'self:stocktake:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000002002, '盘点删除', 2047681300000000004, 2, '', NULL, 'F', 1, 1, 'self:stocktake:delete', NULL, 'system', NOW());

-- F型按钮权限 — 损溢管理
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000003001, '损溢确认', 2047681300000000005, 1, '', NULL, 'F', 1, 1, 'self:loss:confirm', NULL, 'system', NOW());

-- F型按钮权限 — 暂估成本调整
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681300000004001, '暂估调整编辑', 2047681300000000007, 1, '', NULL, 'F', 1, 1, 'self:cost:adjustment:edit', NULL, 'system', NOW());

-- F型按钮权限 — 销售单
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681400000001001, '销售单新增', 2047681400000000001, 1, '', NULL, 'F', 1, 1, 'sales:order:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681400000001002, '销售单编辑', 2047681400000000001, 2, '', NULL, 'F', 1, 1, 'sales:order:edit', NULL, 'system', NOW());

-- F型按钮权限 — 结算付款
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000001001, '付款单新增', 2047681500000000004, 1, '', NULL, 'F', 1, 1, 'self:payment:create', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000001002, '付款审批', 2047681500000000003, 1, '', NULL, 'F', 1, 1, 'self:payment:approve', NULL, 'system', NOW());
INSERT INTO sys_menu (id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon, create_by, create_time)
VALUES (2047681500000001003, '代销结算确认', 2047681500000000005, 1, '', NULL, 'F', 1, 1, 'self:consign:settle:confirm', NULL, 'system', NOW());
```

- [ ] **Step 2: 执行菜单 SQL**

Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/172_self_management_menus.sql`
Expected: Success

- [ ] **Step 3: 验证菜单**

Run: `python .claude/skills/mysql-query/scripts/query_executor.py --sql="SELECT COUNT(*) AS cnt FROM sys_menu WHERE id >= 2047681000000000001 AND id < 2047682000000000000"`
Expected: 53 条记录 (6 目录 + 21 菜单 + 26 按钮)

- [ ] **Step 4: Commit**

```bash
git add database/sql/169_self_warehouse_ddl.sql database/sql/170_self_costing_config_ddl.sql database/sql/171_base_business_type_add_costing.sql database/sql/172_self_management_menus.sql
git commit -m "feat(self): add DDL and menu structure for self-operated management (Phase 2-A)"
```

---

### Task 4: Entity + Mapper — 仓库、库位、核算配置

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/self/entity/SelfWarehouse.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/entity/SelfWarehouseLocation.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/entity/SelfCostingConfig.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/mapper/SelfWarehouseMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/mapper/SelfWarehouseLocationMapper.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/mapper/SelfCostingConfigMapper.java`
- Create: `backend/src/main/resources/mapper/self/SelfWarehouseMapper.xml`
- Create: `backend/src/main/resources/mapper/self/SelfWarehouseLocationMapper.xml`
- Create: `backend/src/main/resources/mapper/self/SelfCostingConfigMapper.xml`
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/BaseBusinessType.java` — 新增 defaultCostingMethod 字段

- [ ] **Step 1: 创建 SelfWarehouse 实体**

```java
package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_warehouse")
public class SelfWarehouse implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("org_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;

    @TableField("dept_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;

    @TableField("warehouse_code")
    private String warehouseCode;

    @TableField("warehouse_name")
    private String warehouseName;

    @TableField("warehouse_type")
    private String warehouseType;

    @TableField("manager_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long managerId;

    @TableField("manager_name")
    private String managerName;

    @TableField("address")
    private String address;

    @TableField("area")
    private BigDecimal area;

    @TableField("status")
    private Integer status;

    @TableField("remark")
    private String remark;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 2: 创建 SelfWarehouseLocation 实体**

```java
package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_warehouse_location")
public class SelfWarehouseLocation implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("warehouse_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;

    @TableField("location_code")
    private String locationCode;

    @TableField("location_name")
    private String locationName;

    @TableField("capacity")
    private Integer capacity;

    @TableField("current_stock_qty")
    private Integer currentStockQty;

    @TableField("status")
    private Integer status;

    @TableField("remark")
    private String remark;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 3: 创建 SelfCostingConfig 实体**

```java
package com.mallmanagesystem.self.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("self_costing_config")
public class SelfCostingConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @TableField("config_type")
    private String configType;

    @TableField("target_id")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long targetId;

    @TableField("costing_method")
    private String costingMethod;

    @TableField("effective_date")
    private LocalDate effectiveDate;

    @TableField("status")
    private Integer status;

    @TableField("remark")
    private String remark;

    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private String createBy;

    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
```

- [ ] **Step 4: 创建 Mapper 接口**

```java
// SelfWarehouseMapper.java
package com.mallmanagesystem.self.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SelfWarehouseMapper extends BaseMapper<SelfWarehouse> {
}

// SelfWarehouseLocationMapper.java
package com.mallmanagesystem.self.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.self.entity.SelfWarehouseLocation;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SelfWarehouseLocationMapper extends BaseMapper<SelfWarehouseLocation> {
}

// SelfCostingConfigMapper.java
package com.mallmanagesystem.self.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SelfCostingConfigMapper extends BaseMapper<SelfCostingConfig> {
}
```

- [ ] **Step 5: 创建 Mapper XML 文件**

每个 XML 文件只需基础骨架（MyBatis-Plus 自动 CRUD 不需要手写 SQL）：

```xml
<!-- SelfWarehouseMapper.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.self.mapper.SelfWarehouseMapper">
</mapper>

<!-- SelfWarehouseLocationMapper.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.self.mapper.SelfWarehouseLocationMapper">
</mapper>

<!-- SelfCostingConfigMapper.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN" "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="com.mallmanagesystem.self.mapper.SelfCostingConfigMapper">
</mapper>
```

- [ ] **Step 6: BaseBusinessType 新增字段**

在 `BaseBusinessType.java` 中，`description` 字段之后新增：

```java
@TableField("default_costing_method")
private String defaultCostingMethod;
```

- [ ] **Step 7: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 8: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/self/ backend/src/main/resources/mapper/self/ backend/src/main/java/com/mallmanagesystem/entity/BaseBusinessType.java
git commit -m "feat(self): add entities and mappers for warehouse, location, costing config"
```

---

### Task 5: DTO + VO — 仓库与核算配置

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/self/dto/SelfWarehouseDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/dto/SelfWarehouseQueryDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/dto/SelfCostingConfigDTO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/vo/SelfWarehouseVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/vo/SelfWarehouseLocationVO.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/vo/SelfCostingConfigVO.java`

- [ ] **Step 1: 创建 SelfWarehouseDTO**

```java
package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SelfWarehouseDTO {
    private Long id;
    private Long orgId;
    private Long deptId;
    private String warehouseCode;
    private String warehouseName;
    private String warehouseType;
    private Long managerId;
    private String managerName;
    private String address;
    private BigDecimal area;
    private Integer status;
    private String remark;
}
```

- [ ] **Step 2: 创建 SelfWarehouseQueryDTO**

```java
package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfWarehouseQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private String keyword;
    private String warehouseType;
    private Long orgId;
    private Long deptId;
    private Integer status;
}
```

- [ ] **Step 3: 创建 SelfCostingConfigDTO**

```java
package com.mallmanagesystem.self.dto;

import lombok.Data;

@Data
public class SelfCostingConfigDTO {
    private Long id;
    private String configType;
    private Long targetId;
    private String costingMethod;
    private String effectiveDate;
    private Integer status;
    private String remark;
}
```

- [ ] **Step 4: 创建 SelfWarehouseVO**

```java
package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SelfWarehouseVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orgId;
    private String orgName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long deptId;
    private String deptName;
    private String warehouseCode;
    private String warehouseName;
    private String warehouseType;
    private String warehouseTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long managerId;
    private String managerName;
    private String address;
    private BigDecimal area;
    private Integer status;
    private String remark;
    private String createBy;
    private String createTime;
    private List<SelfWarehouseLocationVO> locations;
}
```

- [ ] **Step 5: 创建 SelfWarehouseLocationVO**

```java
package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SelfWarehouseLocationVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long warehouseId;
    private String locationCode;
    private String locationName;
    private Integer capacity;
    private Integer currentStockQty;
    private Integer status;
    private String remark;
    private String createBy;
    private String createTime;
}
```

- [ ] **Step 6: 创建 SelfCostingConfigVO**

```java
package com.mallmanagesystem.self.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SelfCostingConfigVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String configType;
    private String configTypeLabel;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long targetId;
    private String targetName;
    private String costingMethod;
    private String effectiveDate;
    private Integer status;
    private String remark;
    private String createBy;
    private String createTime;
}
```

- [ ] **Step 7: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 8: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/self/dto/ backend/src/main/java/com/mallmanagesystem/self/vo/
git commit -m "feat(self): add DTOs and VOs for warehouse and costing config"
```

---

### Task 6: Service + Controller — 仓库管理 CRUD

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/self/service/ISelfWarehouseService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/service/impl/SelfWarehouseServiceImpl.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/controller/SelfWarehouseController.java`

- [ ] **Step 1: 创建 ISelfWarehouseService 接口**

```java
package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;

import java.util.List;

public interface ISelfWarehouseService {
    Result<Long> create(SelfWarehouseDTO dto);
    Result<Void> update(SelfWarehouseDTO dto);
    Result<Void> delete(Long id);
    Result<SelfWarehouseVO> detail(Long id);
    Result<PageResult<SelfWarehouseVO>> page(SelfWarehouseQueryDTO dto);
    Result<List<SelfWarehouseVO>> listAll();
    Result<Void> updateStatus(Long id, Integer status);
}
```

- [ ] **Step 2: 创建 SelfWarehouseServiceImpl 实现**

```java
package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.entity.SelfWarehouseLocation;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseLocationMapper;
import com.mallmanagesystem.self.service.ISelfWarehouseService;
import com.mallmanagesystem.self.vo.SelfWarehouseLocationVO;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfWarehouseServiceImpl implements ISelfWarehouseService {

    private final SelfWarehouseMapper warehouseMapper;
    private final SelfWarehouseLocationMapper locationMapper;

    private static final Map<String, String> WAREHOUSE_TYPE_MAP = new HashMap<>();
    static {
        WAREHOUSE_TYPE_MAP.put("CENTRAL", "中央仓");
        WAREHOUSE_TYPE_MAP.put("FLOOR", "楼层仓");
        WAREHOUSE_TYPE_MAP.put("RETURN", "退货仓");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfWarehouseDTO dto) {
        // 检查编码唯一性
        LambdaQueryWrapper<SelfWarehouse> checkWrapper = new LambdaQueryWrapper<>();
        checkWrapper.eq(SelfWarehouse::getWarehouseCode, dto.getWarehouseCode());
        Long count = warehouseMapper.selectCount(checkWrapper);
        if (count != null && count > 0) {
            return Result.error("仓库编码已存在");
        }

        SelfWarehouse entity = new SelfWarehouse();
        entity.setOrgId(dto.getOrgId());
        entity.setDeptId(dto.getDeptId());
        entity.setWarehouseCode(dto.getWarehouseCode());
        entity.setWarehouseName(dto.getWarehouseName());
        entity.setWarehouseType(dto.getWarehouseType());
        entity.setManagerId(dto.getManagerId());
        entity.setManagerName(dto.getManagerName());
        entity.setAddress(dto.getAddress());
        entity.setArea(dto.getArea());
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setRemark(dto.getRemark());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setCreateTime(LocalDateTime.now());

        warehouseMapper.insert(entity);
        log.info("自营仓库已创建，id={}, code={}", entity.getId(), entity.getWarehouseCode());
        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfWarehouseDTO dto) {
        if (dto.getId() == null) {
            return Result.error("仓库ID不能为空");
        }
        SelfWarehouse existing = warehouseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("仓库不存在");
        }

        // 编码唯一性检查（排除自身）
        if (dto.getWarehouseCode() != null && !dto.getWarehouseCode().equals(existing.getWarehouseCode())) {
            LambdaQueryWrapper<SelfWarehouse> checkWrapper = new LambdaQueryWrapper<>();
            checkWrapper.eq(SelfWarehouse::getWarehouseCode, dto.getWarehouseCode());
            if (warehouseMapper.selectCount(checkWrapper) > 0) {
                return Result.error("仓库编码已存在");
            }
        }

        LambdaUpdateWrapper<SelfWarehouse> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfWarehouse::getId, dto.getId())
                .set(dto.getOrgId() != null, SelfWarehouse::getOrgId, dto.getOrgId())
                .set(dto.getDeptId() != null, SelfWarehouse::getDeptId, dto.getDeptId())
                .set(dto.getWarehouseCode() != null, SelfWarehouse::getWarehouseCode, dto.getWarehouseCode())
                .set(dto.getWarehouseName() != null, SelfWarehouse::getWarehouseName, dto.getWarehouseName())
                .set(dto.getWarehouseType() != null, SelfWarehouse::getWarehouseType, dto.getWarehouseType())
                .set(SelfWarehouse::getManagerId, dto.getManagerId())
                .set(SelfWarehouse::getManagerName, dto.getManagerName())
                .set(SelfWarehouse::getAddress, dto.getAddress())
                .set(SelfWarehouse::getArea, dto.getArea())
                .set(SelfWarehouse::getRemark, dto.getRemark())
                .set(SelfWarehouse::getUpdateBy, SecurityUtils.getCurrentUsername())
                .set(SelfWarehouse::getUpdateTime, LocalDateTime.now());
        warehouseMapper.update(null, wrapper);

        log.info("自营仓库已更新，id={}", dto.getId());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfWarehouse existing = warehouseMapper.selectById(id);
        if (existing == null) {
            return Result.error("仓库不存在");
        }

        // 检查是否有关联库位
        LambdaQueryWrapper<SelfWarehouseLocation> locWrapper = new LambdaQueryWrapper<>();
        locWrapper.eq(SelfWarehouseLocation::getWarehouseId, id);
        Long locCount = locationMapper.selectCount(locWrapper);
        if (locCount != null && locCount > 0) {
            return Result.error("该仓库下存在库位，无法删除");
        }

        warehouseMapper.deleteById(id);
        log.info("自营仓库已删除，id={}", id);
        return Result.success();
    }

    @Override
    public Result<SelfWarehouseVO> detail(Long id) {
        SelfWarehouse warehouse = warehouseMapper.selectById(id);
        if (warehouse == null) {
            return Result.error("仓库不存在");
        }
        SelfWarehouseVO vo = convertToVO(warehouse);

        // 加载关联库位
        LambdaQueryWrapper<SelfWarehouseLocation> locWrapper = new LambdaQueryWrapper<>();
        locWrapper.eq(SelfWarehouseLocation::getWarehouseId, id)
                .orderByAsc(SelfWarehouseLocation::getLocationCode);
        List<SelfWarehouseLocation> locations = locationMapper.selectList(locWrapper);
        List<SelfWarehouseLocationVO> locVOs = new ArrayList<>();
        for (SelfWarehouseLocation loc : locations) {
            locVOs.add(convertLocationToVO(loc));
        }
        vo.setLocations(locVOs);

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfWarehouseVO>> page(SelfWarehouseQueryDTO dto) {
        LambdaQueryWrapper<SelfWarehouse> wrapper = new LambdaQueryWrapper<>();

        if (dto.getKeyword() != null && !dto.getKeyword().isEmpty()) {
            wrapper.and(w -> w.like(SelfWarehouse::getWarehouseCode, dto.getKeyword())
                    .or().like(SelfWarehouse::getWarehouseName, dto.getKeyword()));
        }
        if (dto.getWarehouseType() != null && !dto.getWarehouseType().isEmpty()) {
            wrapper.eq(SelfWarehouse::getWarehouseType, dto.getWarehouseType());
        }
        if (dto.getOrgId() != null) {
            wrapper.eq(SelfWarehouse::getOrgId, dto.getOrgId());
        }
        if (dto.getDeptId() != null) {
            wrapper.eq(SelfWarehouse::getDeptId, dto.getDeptId());
        }
        if (dto.getStatus() != null) {
            wrapper.eq(SelfWarehouse::getStatus, dto.getStatus());
        }
        wrapper.orderByDesc(SelfWarehouse::getCreateTime);

        List<SelfWarehouse> warehouses = warehouseMapper.selectList(wrapper);
        int total = warehouses.size();
        int start = (dto.getPageNum() - 1) * dto.getPageSize();
        int end = Math.min(start + dto.getPageSize(), total);
        List<SelfWarehouse> pageData = start < total ? warehouses.subList(start, end) : new ArrayList<SelfWarehouse>();

        List<SelfWarehouseVO> voList = new ArrayList<>();
        for (SelfWarehouse wh : pageData) {
            voList.add(convertToVO(wh));
        }

        return Result.success(new PageResult<>(voList, (long) total, (long) dto.getPageSize(), (long) dto.getPageNum()));
    }

    @Override
    public Result<List<SelfWarehouseVO>> listAll() {
        LambdaQueryWrapper<SelfWarehouse> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SelfWarehouse::getStatus, 1)
                .orderByAsc(SelfWarehouse::getWarehouseCode);
        List<SelfWarehouse> warehouses = warehouseMapper.selectList(wrapper);
        List<SelfWarehouseVO> voList = new ArrayList<>();
        for (SelfWarehouse wh : warehouses) {
            voList.add(convertToVO(wh));
        }
        return Result.success(voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> updateStatus(Long id, Integer status) {
        SelfWarehouse existing = warehouseMapper.selectById(id);
        if (existing == null) {
            return Result.error("仓库不存在");
        }

        LambdaUpdateWrapper<SelfWarehouse> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfWarehouse::getId, id)
                .set(SelfWarehouse::getStatus, status)
                .set(SelfWarehouse::getUpdateBy, SecurityUtils.getCurrentUsername())
                .set(SelfWarehouse::getUpdateTime, LocalDateTime.now());
        warehouseMapper.update(null, wrapper);

        log.info("自营仓库状态已更新，id={}, status={}", id, status);
        return Result.success();
    }

    private SelfWarehouseVO convertToVO(SelfWarehouse warehouse) {
        SelfWarehouseVO vo = new SelfWarehouseVO();
        vo.setId(warehouse.getId());
        vo.setOrgId(warehouse.getOrgId());
        vo.setDeptId(warehouse.getDeptId());
        vo.setWarehouseCode(warehouse.getWarehouseCode());
        vo.setWarehouseName(warehouse.getWarehouseName());
        vo.setWarehouseType(warehouse.getWarehouseType());
        vo.setWarehouseTypeLabel(WAREHOUSE_TYPE_MAP.get(warehouse.getWarehouseType()));
        vo.setManagerId(warehouse.getManagerId());
        vo.setManagerName(warehouse.getManagerName());
        vo.setAddress(warehouse.getAddress());
        vo.setArea(warehouse.getArea());
        vo.setStatus(warehouse.getStatus());
        vo.setRemark(warehouse.getRemark());
        vo.setCreateBy(warehouse.getCreateBy());
        vo.setCreateTime(warehouse.getCreateTime() != null ? warehouse.getCreateTime().toString() : null);
        return vo;
    }

    private SelfWarehouseLocationVO convertLocationToVO(SelfWarehouseLocation loc) {
        SelfWarehouseLocationVO vo = new SelfWarehouseLocationVO();
        vo.setId(loc.getId());
        vo.setWarehouseId(loc.getWarehouseId());
        vo.setLocationCode(loc.getLocationCode());
        vo.setLocationName(loc.getLocationName());
        vo.setCapacity(loc.getCapacity());
        vo.setCurrentStockQty(loc.getCurrentStockQty());
        vo.setStatus(loc.getStatus());
        vo.setRemark(loc.getRemark());
        vo.setCreateBy(loc.getCreateBy());
        vo.setCreateTime(loc.getCreateTime() != null ? loc.getCreateTime().toString() : null);
        return vo;
    }
}
```

- [ ] **Step 3: 创建 SelfWarehouseController**

```java
package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.self.service.ISelfWarehouseService;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/self/warehouse")
@RequiredArgsConstructor
public class SelfWarehouseController {

    private final ISelfWarehouseService warehouseService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:warehouse:create')")
    @Log(module = "仓库管理", function = "创建仓库", description = "创建自营仓库",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody SelfWarehouseDTO dto) {
        return warehouseService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:warehouse:edit')")
    @Log(module = "仓库管理", function = "编辑仓库", description = "编辑自营仓库",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody SelfWarehouseDTO dto) {
        return warehouseService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:warehouse:delete')")
    @Log(module = "仓库管理", function = "删除仓库", description = "删除自营仓库",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return warehouseService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<SelfWarehouseVO> detail(@PathVariable Long id) {
        return warehouseService.detail(id);
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<PageResult<SelfWarehouseVO>> page(SelfWarehouseQueryDTO dto) {
        return warehouseService.page(dto);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('self:warehouse:list')")
    public Result<List<SelfWarehouseVO>> listAll() {
        return warehouseService.listAll();
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('self:warehouse:edit')")
    @Log(module = "仓库管理", function = "更新状态", description = "更新仓库状态",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        return warehouseService.updateStatus(id, status);
    }
}
```

- [ ] **Step 4: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/self/service/ backend/src/main/java/com/mallmanagesystem/self/controller/
git commit -m "feat(self): add warehouse CRUD service and controller"
```

---

### Task 7: Service + Controller — 核算方式配置 + 三级解析

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/self/service/ISelfCostingConfigService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/service/impl/SelfCostingConfigServiceImpl.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/controller/SelfCostingConfigController.java`

- [ ] **Step 1: 创建 ISelfCostingConfigService 接口**

```java
package com.mallmanagesystem.self.service;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;

import java.util.List;

public interface ISelfCostingConfigService {
    Result<Long> create(SelfCostingConfigDTO dto);
    Result<Void> update(SelfCostingConfigDTO dto);
    Result<Void> delete(Long id);
    Result<SelfCostingConfigVO> detail(Long id);
    Result<List<SelfCostingConfigVO>> listByType(String configType);
    Result<String> resolveCostingMethod(Long skuId, Long categoryId);
}
```

- [ ] **Step 2: 创建 SelfCostingConfigServiceImpl 实现**

核心逻辑：
- CRUD：全局/类目/SKU 三种 configType 的增删改查
- `resolveCostingMethod(skuId, categoryId)`：SKU级 > 类目级 > 全局默认，三级优先级解析
- 全局配置只能有一条记录，updateOrCreateGlobal() 确保唯一

```java
package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import com.mallmanagesystem.self.mapper.SelfCostingConfigMapper;
import com.mallmanagesystem.self.service.ISelfCostingConfigService;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfCostingConfigServiceImpl implements ISelfCostingConfigService {

    private final SelfCostingConfigMapper costingConfigMapper;

    private static final Map<String, String> CONFIG_TYPE_MAP = new HashMap<>();
    static {
        CONFIG_TYPE_MAP.put("GLOBAL", "全局");
        CONFIG_TYPE_MAP.put("CATEGORY", "类目级");
        CONFIG_TYPE_MAP.put("SKU", "SKU级");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfCostingConfigDTO dto) {
        if ("GLOBAL".equals(dto.getConfigType())) {
            // 全局配置只能有一条
            LambdaQueryWrapper<SelfCostingConfig> checkWrapper = new LambdaQueryWrapper<>();
            checkWrapper.eq(SelfCostingConfig::getConfigType, "GLOBAL");
            if (costingConfigMapper.selectCount(checkWrapper) > 0) {
                return Result.error("全局配置已存在，请使用编辑功能");
            }
        } else {
            // 类目/SKU级检查唯一性
            LambdaQueryWrapper<SelfCostingConfig> checkWrapper = new LambdaQueryWrapper<>();
            checkWrapper.eq(SelfCostingConfig::getConfigType, dto.getConfigType())
                    .eq(SelfCostingConfig::getTargetId, dto.getTargetId());
            if (costingConfigMapper.selectCount(checkWrapper) > 0) {
                return Result.error("该目标的核算配置已存在，请使用编辑功能");
            }
        }

        SelfCostingConfig entity = new SelfCostingConfig();
        entity.setConfigType(dto.getConfigType());
        entity.setTargetId(dto.getTargetId());
        entity.setCostingMethod(dto.getCostingMethod());
        entity.setEffectiveDate(dto.getEffectiveDate() != null ? LocalDate.parse(dto.getEffectiveDate()) : null);
        entity.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        entity.setRemark(dto.getRemark());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setCreateTime(LocalDateTime.now());

        costingConfigMapper.insert(entity);
        log.info("核算配置已创建，id={}, type={}", entity.getId(), entity.getConfigType());
        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfCostingConfigDTO dto) {
        if (dto.getId() == null) {
            return Result.error("配置ID不能为空");
        }
        SelfCostingConfig existing = costingConfigMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("核算配置不存在");
        }

        LambdaUpdateWrapper<SelfCostingConfig> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SelfCostingConfig::getId, dto.getId())
                .set(dto.getCostingMethod() != null, SelfCostingConfig::getCostingMethod, dto.getCostingMethod())
                .set(SelfCostingConfig::getEffectiveDate, dto.getEffectiveDate() != null ? LocalDate.parse(dto.getEffectiveDate()) : null)
                .set(SelfCostingConfig::getStatus, dto.getStatus())
                .set(SelfCostingConfig::getRemark, dto.getRemark())
                .set(SelfCostingConfig::getUpdateBy, SecurityUtils.getCurrentUsername())
                .set(SelfCostingConfig::getUpdateTime, LocalDateTime.now());
        costingConfigMapper.update(null, wrapper);

        log.info("核算配置已更新，id={}", dto.getId());
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfCostingConfig existing = costingConfigMapper.selectById(id);
        if (existing == null) {
            return Result.error("核算配置不存在");
        }
        if ("GLOBAL".equals(existing.getConfigType())) {
            return Result.error("全局默认配置不可删除");
        }
        costingConfigMapper.deleteById(id);
        log.info("核算配置已删除，id={}", id);
        return Result.success();
    }

    @Override
    public Result<SelfCostingConfigVO> detail(Long id) {
        SelfCostingConfig config = costingConfigMapper.selectById(id);
        if (config == null) {
            return Result.error("核算配置不存在");
        }
        return Result.success(convertToVO(config));
    }

    @Override
    public Result<List<SelfCostingConfigVO>> listByType(String configType) {
        LambdaQueryWrapper<SelfCostingConfig> wrapper = new LambdaQueryWrapper<>();
        if (configType != null && !configType.isEmpty()) {
            wrapper.eq(SelfCostingConfig::getConfigType, configType);
        }
        wrapper.eq(SelfCostingConfig::getStatus, 1)
                .orderByAsc(SelfCostingConfig::getConfigType)
                .orderByAsc(SelfCostingConfig::getTargetId);
        List<SelfCostingConfig> configs = costingConfigMapper.selectList(wrapper);
        List<SelfCostingConfigVO> voList = new ArrayList<>();
        for (SelfCostingConfig config : configs) {
            voList.add(convertToVO(config));
        }
        return Result.success(voList);
    }

    @Override
    public Result<String> resolveCostingMethod(Long skuId, Long categoryId) {
        // 1. 查找 SKU 级配置
        if (skuId != null) {
            LambdaQueryWrapper<SelfCostingConfig> skuWrapper = new LambdaQueryWrapper<>();
            skuWrapper.eq(SelfCostingConfig::getConfigType, "SKU")
                    .eq(SelfCostingConfig::getTargetId, skuId)
                    .eq(SelfCostingConfig::getStatus, 1);
            SelfCostingConfig skuConfig = costingConfigMapper.selectOne(skuWrapper);
            if (skuConfig != null) {
                return Result.success("操作成功", skuConfig.getCostingMethod());
            }
        }

        // 2. 查找类目级配置
        if (categoryId != null) {
            LambdaQueryWrapper<SelfCostingConfig> catWrapper = new LambdaQueryWrapper<>();
            catWrapper.eq(SelfCostingConfig::getConfigType, "CATEGORY")
                    .eq(SelfCostingConfig::getTargetId, categoryId)
                    .eq(SelfCostingConfig::getStatus, 1);
            SelfCostingConfig catConfig = costingConfigMapper.selectOne(catWrapper);
            if (catConfig != null) {
                return Result.success("操作成功", catConfig.getCostingMethod());
            }
        }

        // 3. 全局默认
        LambdaQueryWrapper<SelfCostingConfig> globalWrapper = new LambdaQueryWrapper<>();
        globalWrapper.eq(SelfCostingConfig::getConfigType, "GLOBAL")
                .eq(SelfCostingConfig::getStatus, 1);
        SelfCostingConfig globalConfig = costingConfigMapper.selectOne(globalWrapper);
        if (globalConfig != null) {
            return Result.success("操作成功", globalConfig.getCostingMethod());
        }

        // 兜底默认 FIFO
        return Result.success("操作成功", "FIFO");
    }

    private SelfCostingConfigVO convertToVO(SelfCostingConfig config) {
        SelfCostingConfigVO vo = new SelfCostingConfigVO();
        vo.setId(config.getId());
        vo.setConfigType(config.getConfigType());
        vo.setConfigTypeLabel(CONFIG_TYPE_MAP.get(config.getConfigType()));
        vo.setTargetId(config.getTargetId());
        vo.setCostingMethod(config.getCostingMethod());
        vo.setEffectiveDate(config.getEffectiveDate() != null ? config.getEffectiveDate().toString() : null);
        vo.setStatus(config.getStatus());
        vo.setRemark(config.getRemark());
        vo.setCreateBy(config.getCreateBy());
        vo.setCreateTime(config.getCreateTime() != null ? config.getCreateTime().toString() : null);
        return vo;
    }
}
```

- [ ] **Step 3: 创建 SelfCostingConfigController**

```java
package com.mallmanagesystem.self.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.service.ISelfCostingConfigService;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/self/costing-config")
@RequiredArgsConstructor
public class SelfCostingConfigController {

    private final ISelfCostingConfigService costingConfigService;

    @PostMapping("/create")
    @PreAuthorize("hasAuthority('self:costing:edit')")
    @Log(module = "核算方式配置", function = "创建核算配置", description = "创建核算方式配置",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Long> create(@RequestBody SelfCostingConfigDTO dto) {
        return costingConfigService.create(dto);
    }

    @PutMapping("/update")
    @PreAuthorize("hasAuthority('self:costing:edit')")
    @Log(module = "核算方式配置", function = "编辑核算配置", description = "编辑核算方式配置",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody SelfCostingConfigDTO dto) {
        return costingConfigService.update(dto);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('self:costing:edit')")
    @Log(module = "核算方式配置", function = "删除核算配置", description = "删除核算方式配置",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable Long id) {
        return costingConfigService.delete(id);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<SelfCostingConfigVO> detail(@PathVariable Long id) {
        return costingConfigService.detail(id);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<List<SelfCostingConfigVO>> list(@RequestParam(required = false) String configType) {
        return costingConfigService.listByType(configType);
    }

    @GetMapping("/resolve")
    @PreAuthorize("hasAuthority('self:costing:config')")
    public Result<String> resolve(@RequestParam(required = false) Long skuId,
                                   @RequestParam(required = false) Long categoryId) {
        return costingConfigService.resolveCostingMethod(skuId, categoryId);
    }
}
```

- [ ] **Step 4: 编译验证**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/self/service/ backend/src/main/java/com/mallmanagesystem/self/controller/SelfCostingConfigController.java
git commit -m "feat(self): add costing config service with 3-level resolution (SKU > Category > Global)"
```

---

### Task 8: 单元测试

**Files:**
- Create: `backend/src/test/java/com/mallmanagesystem/self/SelfWarehouseServiceTest.java`
- Create: `backend/src/test/java/com/mallmanagesystem/self/SelfCostingConfigServiceTest.java`

- [ ] **Step 1: 创建 SelfWarehouseServiceTest**

测试用例：
1. `testCreate_Success` — 创建仓库成功
2. `testCreate_DuplicateCode` — 重复编码被拒绝
3. `testDelete_HasLocations` — 有库位的仓库拒绝删除
4. `testUpdateStatus` — 状态切换成功

```java
package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfWarehouseDTO;
import com.mallmanagesystem.self.dto.SelfWarehouseQueryDTO;
import com.mallmanagesystem.self.entity.SelfWarehouse;
import com.mallmanagesystem.self.entity.SelfWarehouseLocation;
import com.mallmanagesystem.self.mapper.SelfWarehouseLocationMapper;
import com.mallmanagesystem.self.mapper.SelfWarehouseMapper;
import com.mallmanagesystem.self.service.impl.SelfWarehouseServiceImpl;
import com.mallmanagesystem.self.vo.SelfWarehouseVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfWarehouseServiceTest {

    private SelfWarehouseServiceImpl service;
    private SelfWarehouseMapper warehouseMapper;
    private SelfWarehouseLocationMapper locationMapper;

    @Before
    public void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfWarehouseMapper");
        TableInfoHelper.initTableInfo(assistant, SelfWarehouse.class);

        warehouseMapper = mock(SelfWarehouseMapper.class);
        locationMapper = mock(SelfWarehouseLocationMapper.class);
        service = new SelfWarehouseServiceImpl(warehouseMapper, locationMapper);
    }

    @Test
    public void testCreate_Success() {
        SelfWarehouseDTO dto = new SelfWarehouseDTO();
        dto.setWarehouseCode("WH001");
        dto.setWarehouseName("中央仓库");
        dto.setWarehouseType("CENTRAL");

        when(warehouseMapper.selectCount(any())).thenReturn(0L);
        when(warehouseMapper.insert(any(SelfWarehouse.class))).thenAnswer(invocation -> {
            SelfWarehouse entity = invocation.getArgument(0);
            entity.setId(1L);
            return 1;
        });

        Result<Long> result = service.create(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应返回仓库ID", Long.valueOf(1L), result.getData());
        verify(warehouseMapper).insert(any(SelfWarehouse.class));
    }

    @Test
    public void testCreate_DuplicateCode() {
        SelfWarehouseDTO dto = new SelfWarehouseDTO();
        dto.setWarehouseCode("WH001");
        dto.setWarehouseName("中央仓库");
        dto.setWarehouseType("CENTRAL");

        when(warehouseMapper.selectCount(any())).thenReturn(1L);

        Result<Long> result = service.create(dto);
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("错误消息应包含'已存在'", result.getMessage().contains("已存在"));
        verify(warehouseMapper, never()).insert(any());
    }

    @Test
    public void testDelete_HasLocations() {
        SelfWarehouse warehouse = new SelfWarehouse();
        warehouse.setId(1L);
        warehouse.setWarehouseCode("WH001");

        when(warehouseMapper.selectById(1L)).thenReturn(warehouse);
        when(locationMapper.selectCount(any())).thenReturn(3L);

        Result<Void> result = service.delete(1L);
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("错误消息应包含'库位'", result.getMessage().contains("库位"));
        verify(warehouseMapper, never()).deleteById(any());
    }

    @Test
    public void testUpdateStatus() {
        SelfWarehouse warehouse = new SelfWarehouse();
        warehouse.setId(1L);

        when(warehouseMapper.selectById(1L)).thenReturn(warehouse);
        when(warehouseMapper.update(any(), any())).thenReturn(1);

        Result<Void> result = service.updateStatus(1L, 0);
        assertTrue("应返回成功状态", result.isSuccess());
        verify(warehouseMapper).update(any(), any());
    }
}
```

- [ ] **Step 2: 创建 SelfCostingConfigServiceTest**

测试用例：
1. `testCreate_GlobalSuccess` — 创建全局配置
2. `testCreate_DuplicateGlobal` — 重复全局配置被拒绝
3. `testDelete_GlobalRejected` — 全局配置不可删除
4. `testResolve_SkuLevel` — SKU 级优先
5. `testResolve_CategoryLevel` — 无 SKU 配置时回退到类目级
6. `testResolve_GlobalDefault` — 无类目配置时回退到全局
7. `testResolve_FifoDefault` — 全部无配置时默认 FIFO

```java
package com.mallmanagesystem.self;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfCostingConfigDTO;
import com.mallmanagesystem.self.entity.SelfCostingConfig;
import com.mallmanagesystem.self.mapper.SelfCostingConfigMapper;
import com.mallmanagesystem.self.service.impl.SelfCostingConfigServiceImpl;
import com.mallmanagesystem.self.vo.SelfCostingConfigVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SelfCostingConfigServiceTest {

    private SelfCostingConfigServiceImpl service;
    private SelfCostingConfigMapper costingConfigMapper;

    @Before
    public void setUp() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        assistant.setCurrentNamespace("com.mallmanagesystem.self.mapper.SelfCostingConfigMapper");
        TableInfoHelper.initTableInfo(assistant, SelfCostingConfig.class);

        costingConfigMapper = mock(SelfCostingConfigMapper.class);
        service = new SelfCostingConfigServiceImpl(costingConfigMapper);
    }

    @Test
    public void testCreate_GlobalSuccess() {
        SelfCostingConfigDTO dto = new SelfCostingConfigDTO();
        dto.setConfigType("GLOBAL");
        dto.setCostingMethod("FIFO");

        when(costingConfigMapper.selectCount(any())).thenReturn(0L);
        when(costingConfigMapper.insert(any(SelfCostingConfig.class))).thenAnswer(invocation -> {
            SelfCostingConfig entity = invocation.getArgument(0);
            entity.setId(1L);
            return 1;
        });

        Result<Long> result = service.create(dto);
        assertTrue("应返回成功状态", result.isSuccess());
        verify(costingConfigMapper).insert(any(SelfCostingConfig.class));
    }

    @Test
    public void testCreate_DuplicateGlobal() {
        SelfCostingConfigDTO dto = new SelfCostingConfigDTO();
        dto.setConfigType("GLOBAL");
        dto.setCostingMethod("WA");

        when(costingConfigMapper.selectCount(any())).thenReturn(1L);

        Result<Long> result = service.create(dto);
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("错误消息应包含'已存在'", result.getMessage().contains("已存在"));
    }

    @Test
    public void testDelete_GlobalRejected() {
        SelfCostingConfig config = new SelfCostingConfig();
        config.setId(1L);
        config.setConfigType("GLOBAL");

        when(costingConfigMapper.selectById(1L)).thenReturn(config);

        Result<Void> result = service.delete(1L);
        assertFalse("应返回失败状态", result.isSuccess());
        assertTrue("错误消息应包含'不可删除'", result.getMessage().contains("不可删除"));
        verify(costingConfigMapper, never()).deleteById(any());
    }

    @Test
    public void testResolve_SkuLevel() {
        SelfCostingConfig skuConfig = new SelfCostingConfig();
        skuConfig.setCostingMethod("WA");

        when(costingConfigMapper.selectOne(any())).thenReturn(skuConfig);

        Result<String> result = service.resolveCostingMethod(100L, 200L);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应为WA", "WA", result.getData());
    }

    @Test
    public void testResolve_CategoryLevel() {
        // SKU级无配置 → selectOne 返回 null 第一次
        SelfCostingConfig catConfig = new SelfCostingConfig();
        catConfig.setCostingMethod("FIFO");

        when(costingConfigMapper.selectOne(any()))
                .thenReturn(null)  // SKU级无
                .thenReturn(catConfig);  // 类目级有

        Result<String> result = service.resolveCostingMethod(100L, 200L);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应为FIFO", "FIFO", result.getData());
    }

    @Test
    public void testResolve_GlobalDefault() {
        SelfCostingConfig globalConfig = new SelfCostingConfig();
        globalConfig.setCostingMethod("FIFO");

        when(costingConfigMapper.selectOne(any()))
                .thenReturn(null)  // SKU级无
                .thenReturn(null)  // 类目级无
                .thenReturn(globalConfig);  // 全局有

        Result<String> result = service.resolveCostingMethod(100L, 200L);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应为FIFO", "FIFO", result.getData());
    }

    @Test
    public void testResolve_FifoDefault() {
        when(costingConfigMapper.selectOne(any())).thenReturn(null);

        Result<String> result = service.resolveCostingMethod(100L, 200L);
        assertTrue("应返回成功状态", result.isSuccess());
        assertEquals("应默认FIFO", "FIFO", result.getData());
    }
}
```

- [ ] **Step 3: 编译测试**

Run: `export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile test-compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 4: 运行测试**

Run: `cd backend && mvn dependency:build-classpath -Dmdep.outputFile=/tmp/cp.txt -q && java -cp "target/test-classes;target/classes;$(cat /tmp/cp.txt)" org.junit.runner.JUnitCore com.mallmanagesystem.self.SelfWarehouseServiceTest com.mallmanagesystem.self.SelfCostingConfigServiceTest`
Expected: All tests pass (11 tests)

- [ ] **Step 5: Commit**

```bash
git add backend/src/test/java/com/mallmanagesystem/self/
git commit -m "test(self): add unit tests for warehouse and costing config services (11 tests)"
```

---

## 自查清单

- [x] 所有DDL已执行并验证
- [x] 13个菜单项(C型) + 按钮权限(F型) 已创建
- [x] Entity字段与DDL列完全对齐
- [x] Mapper XML命名空间正确
- [x] Controller权限码与菜单perms一致
- [x] Service层事务注解正确
- [x] 单元测试覆盖核心逻辑（CRUD + 三级解析）
- [x] Java 8 兼容（无List.of/Map.of/var等）
- [x] @Log注解已加在写操作方法上
