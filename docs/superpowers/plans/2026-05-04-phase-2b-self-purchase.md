# Phase 2-B: 自营采购域 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成自营采购全链路——采购合同（含审批流）、采购订单、采购入库（含库存+批次+应付账单触发）、采购退货（含库存冲减+红字账单），以及库存主表和批次表的写入能力。

**Architecture:** 在 `self` 包下新增 entity/mapper/service/controller。入库确认时事务内触发：self_stock 增加 → self_stock_batch 新批次 → bill(PAYABLE) 生成。退货时反向操作。采购合同和订单接入工作流（DRAFT→PENDING→APPROVED/REJECTED），参照 JointContractWorkflowCallback 模式。

**Tech Stack:** Spring Boot 2.x + MyBatis-Plus + Lombok, Java 8, Snowflake ID, MySQL

**Dependencies:** Phase 2-A 已完成（仓库、核算配置、菜单结构已就绪）

---

## File Structure

```
database/sql/
  173_self_purchase_tables_ddl.sql    -- 7张采购表 DDL
  174_self_stock_tables_ddl.sql       -- self_stock + self_stock_batch DDL
  175_self_purchase_code_rules.sql    -- 编码规则 + 通知模板

backend/src/main/java/com/mallmanagesystem/self/
  entity/
    SelfPurchaseContract.java
    SelfPurchaseOrder.java
    SelfPurchaseOrderItem.java
    SelfInbound.java
    SelfInboundItem.java
    SelfPurchaseReturn.java
    SelfPurchaseReturnItem.java
    SelfStock.java
    SelfStockBatch.java
  mapper/
    SelfPurchaseContractMapper.java
    SelfPurchaseOrderMapper.java
    SelfPurchaseOrderItemMapper.java
    SelfInboundMapper.java
    SelfInboundItemMapper.java
    SelfPurchaseReturnMapper.java
    SelfPurchaseReturnItemMapper.java
    SelfStockMapper.java
    SelfStockBatchMapper.java
  dto/
    SelfPurchaseContractDTO.java
    SelfPurchaseContractQueryDTO.java
    SelfPurchaseOrderDTO.java
    SelfPurchaseOrderItemDTO.java
    SelfPurchaseOrderQueryDTO.java
    SelfInboundDTO.java
    SelfInboundItemDTO.java
    SelfInboundQueryDTO.java
    SelfPurchaseReturnDTO.java
    SelfPurchaseReturnItemDTO.java
    SelfPurchaseReturnQueryDTO.java
  vo/
    SelfPurchaseContractVO.java
    SelfPurchaseOrderVO.java
    SelfPurchaseOrderItemVO.java
    SelfInboundVO.java
    SelfInboundItemVO.java
    SelfPurchaseReturnVO.java
    SelfPurchaseReturnItemVO.java
    SelfStockVO.java
    SelfStockBatchVO.java
  service/
    ISelfPurchaseContractService.java
    ISelfPurchaseOrderService.java
    ISelfInboundService.java
    ISelfPurchaseReturnService.java
    ISelfStockService.java
  service/impl/
    SelfPurchaseContractServiceImpl.java
    SelfPurchaseOrderServiceImpl.java
    SelfInboundServiceImpl.java
    SelfPurchaseReturnServiceImpl.java
    SelfStockServiceImpl.java
  controller/
    SelfPurchaseContractController.java
    SelfPurchaseOrderController.java
    SelfInboundController.java
    SelfPurchaseReturnController.java

backend/src/main/java/com/mallmanagesystem/workflow/handler/
  PurchaseContractWorkflowCallback.java

backend/src/main/resources/mapper/self/
  SelfPurchaseContractMapper.xml ... (9个XML)

backend/src/test/java/com/mallmanagesystem/self/
  SelfPurchaseContractServiceTest.java
  SelfPurchaseOrderServiceTest.java
  SelfInboundServiceTest.java
  SelfPurchaseReturnServiceTest.java
  SelfStockServiceTest.java
```

---

### Task 1: DDL — 采购表 + 库存表

**Files:**
- Create: `database/sql/173_self_purchase_tables_ddl.sql`
- Create: `database/sql/174_self_stock_tables_ddl.sql`

- [ ] **Step 1: 编写采购表 DDL (7张表)**

```sql
-- 173_self_purchase_tables_ddl.sql

-- ========== 采购合同 ==========
CREATE TABLE IF NOT EXISTS `self_purchase_contract` (
  `id` bigint NOT NULL COMMENT '合同ID',
  `org_id` bigint DEFAULT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `contract_no` varchar(50) NOT NULL COMMENT '合同编号',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `supplier_name` varchar(100) DEFAULT NULL COMMENT '供应商名称',
  `purchase_mode` varchar(20) NOT NULL DEFAULT 'DIRECT' COMMENT '采购模式: DIRECT=直采, BUYOUT=买断, CONSIGNMENT=代销',
  `start_date` date DEFAULT NULL COMMENT '合同开始日期',
  `end_date` date DEFAULT NULL COMMENT '合同结束日期',
  `payment_terms` varchar(100) DEFAULT NULL COMMENT '付款方式',
  `tax_rate` decimal(5,4) DEFAULT NULL COMMENT '默认税率',
  `total_amount` decimal(14,2) DEFAULT 0 COMMENT '合同总金额',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/PENDING/APPROVED/REJECTED/ACTIVE/TERMINATED/EXPIRED',
  `workflow_instance_id` bigint DEFAULT NULL COMMENT '工作流实例ID',
  `attachment_url` varchar(500) DEFAULT NULL COMMENT '附件URL',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_contract_no` (`contract_no`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购合同';

-- ========== 采购订单主表 ==========
CREATE TABLE IF NOT EXISTS `self_purchase_order` (
  `id` bigint NOT NULL,
  `org_id` bigint DEFAULT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `order_no` varchar(50) NOT NULL COMMENT '订单编号',
  `contract_id` bigint DEFAULT NULL COMMENT '关联合同ID',
  `contract_no` varchar(50) DEFAULT NULL COMMENT '关联合同编号',
  `supplier_id` bigint NOT NULL COMMENT '供应商ID',
  `supplier_name` varchar(100) DEFAULT NULL,
  `order_type` varchar(20) NOT NULL DEFAULT 'NORMAL' COMMENT '订单类型: NORMAL=普通, URGENT=紧急',
  `warehouse_id` bigint DEFAULT NULL COMMENT '收货仓库ID',
  `expected_arrival_date` date DEFAULT NULL COMMENT '预计到货日',
  `total_amount` decimal(14,2) DEFAULT 0 COMMENT '订单总金额(含税)',
  `total_qty` int DEFAULT 0 COMMENT '总数量',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/PENDING_APPROVAL/APPROVED/PARTIAL_RECEIVED/FULLY_RECEIVED/CLOSED/CANCELLED',
  `workflow_instance_id` bigint DEFAULT NULL,
  `remark` varchar(500) DEFAULT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_contract_id` (`contract_id`),
  KEY `idx_supplier_id` (`supplier_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单';

-- ========== 采购订单明细 ==========
CREATE TABLE IF NOT EXISTS `self_purchase_order_item` (
  `id` bigint NOT NULL,
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL COMMENT 'SKU编码',
  `sku_name` varchar(200) DEFAULT NULL COMMENT 'SKU名称',
  `spec_values` varchar(500) DEFAULT NULL COMMENT '规格描述',
  `qty` int NOT NULL DEFAULT 0 COMMENT '数量',
  `unit_price` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单价(含税)',
  `tax_rate` decimal(5,4) DEFAULT 0 COMMENT '税率',
  `gross_amount` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '含税金额',
  `tax_amount` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '税额',
  `net_amount` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '去税金额',
  `received_qty` int NOT NULL DEFAULT 0 COMMENT '已收货数量',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购订单明细';

-- ========== 采购入库主表 ==========
CREATE TABLE IF NOT EXISTS `self_inbound` (
  `id` bigint NOT NULL,
  `org_id` bigint DEFAULT NULL COMMENT '门店ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `inbound_no` varchar(50) NOT NULL COMMENT '入库单号',
  `order_id` bigint DEFAULT NULL COMMENT '关联订单ID',
  `order_no` varchar(50) DEFAULT NULL COMMENT '关联订单编号',
  `contract_id` bigint DEFAULT NULL COMMENT '关联合同ID',
  `supplier_id` bigint DEFAULT NULL COMMENT '供应商ID',
  `supplier_name` varchar(100) DEFAULT NULL,
  `warehouse_id` bigint NOT NULL COMMENT '入库仓库ID',
  `inbound_date` date DEFAULT NULL COMMENT '入库日期',
  `total_amount` decimal(14,2) DEFAULT 0 COMMENT '入库总金额(含税)',
  `total_qty` int DEFAULT 0 COMMENT '入库总数量',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/CONFIRMED/CANCELLED',
  `remark` varchar(500) DEFAULT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_inbound_no` (`inbound_no`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_supplier_id` (`supplier_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购入库';

-- ========== 采购入库明细 ==========
CREATE TABLE IF NOT EXISTS `self_inbound_item` (
  `id` bigint NOT NULL,
  `inbound_id` bigint NOT NULL COMMENT '入库单ID',
  `order_item_id` bigint DEFAULT NULL COMMENT '订单明细ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL,
  `sku_name` varchar(200) DEFAULT NULL,
  `spec_values` varchar(500) DEFAULT NULL,
  `qty` int NOT NULL DEFAULT 0 COMMENT '入库数量',
  `unit_price` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单价(含税)',
  `tax_rate` decimal(5,4) DEFAULT 0,
  `gross_amount` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '含税金额',
  `tax_amount` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '税额',
  `net_amount` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '去税金额',
  `batch_no` varchar(50) DEFAULT NULL COMMENT '批次号',
  PRIMARY KEY (`id`),
  KEY `idx_inbound_id` (`inbound_id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购入库明细';

-- ========== 采购退货主表 ==========
CREATE TABLE IF NOT EXISTS `self_purchase_return` (
  `id` bigint NOT NULL,
  `org_id` bigint DEFAULT NULL,
  `dept_id` bigint DEFAULT NULL,
  `return_no` varchar(50) NOT NULL COMMENT '退货单号',
  `inbound_id` bigint DEFAULT NULL COMMENT '关联入库单ID',
  `contract_id` bigint DEFAULT NULL,
  `supplier_id` bigint DEFAULT NULL COMMENT '供应商ID',
  `supplier_name` varchar(100) DEFAULT NULL,
  `warehouse_id` bigint NOT NULL COMMENT '退货仓库ID',
  `return_date` date DEFAULT NULL COMMENT '退货日期',
  `total_amount` decimal(14,2) DEFAULT 0 COMMENT '退货总金额(含税)',
  `total_qty` int DEFAULT 0,
  `return_reason` varchar(500) DEFAULT NULL COMMENT '退货原因',
  `status` varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT/CONFIRMED/CANCELLED',
  `remark` varchar(500) DEFAULT NULL,
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_return_no` (`return_no`),
  KEY `idx_inbound_id` (`inbound_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购退货';

-- ========== 采购退货明细 ==========
CREATE TABLE IF NOT EXISTS `self_purchase_return_item` (
  `id` bigint NOT NULL,
  `return_id` bigint NOT NULL COMMENT '退货单ID',
  `inbound_item_id` bigint DEFAULT NULL COMMENT '入库明细ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `sku_code` varchar(50) DEFAULT NULL,
  `sku_name` varchar(200) DEFAULT NULL,
  `spec_values` varchar(500) DEFAULT NULL,
  `qty` int NOT NULL DEFAULT 0 COMMENT '退货数量',
  `unit_price` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单价(含税)',
  `tax_rate` decimal(5,4) DEFAULT 0,
  `gross_amount` decimal(14,2) NOT NULL DEFAULT 0,
  `tax_amount` decimal(14,2) NOT NULL DEFAULT 0,
  `net_amount` decimal(14,2) NOT NULL DEFAULT 0,
  `batch_no` varchar(50) DEFAULT NULL COMMENT '退指定批次号',
  PRIMARY KEY (`id`),
  KEY `idx_return_id` (`return_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采购退货明细';
```

- [ ] **Step 2: 编写库存表 DDL (2张表)**

```sql
-- 174_self_stock_tables_ddl.sql

-- ========== 库存主表 ==========
CREATE TABLE IF NOT EXISTS `self_stock` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `qty` decimal(14,2) NOT NULL DEFAULT 0 COMMENT '库存数量(可为负)',
  `avg_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '加权平均成本',
  `total_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '库存金额 = qty * avg_cost',
  `safety_stock` int DEFAULT NULL COMMENT '安全库存',
  `status` int NOT NULL DEFAULT 1 COMMENT '状态: 1=正常',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_org_wh_sku` (`org_id`, `warehouse_id`, `sku_id`),
  KEY `idx_warehouse_id` (`warehouse_id`),
  KEY `idx_sku_id` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存主表';

-- ========== 库存批次表 ==========
CREATE TABLE IF NOT EXISTS `self_stock_batch` (
  `id` bigint NOT NULL,
  `org_id` bigint NOT NULL COMMENT '门店ID',
  `warehouse_id` bigint NOT NULL COMMENT '仓库ID',
  `sku_id` bigint NOT NULL COMMENT 'SKU ID',
  `batch_no` varchar(50) NOT NULL COMMENT '批次号',
  `inbound_id` bigint DEFAULT NULL COMMENT '入库单ID',
  `inbound_item_id` bigint DEFAULT NULL COMMENT '入库明细ID',
  `inbound_date` date DEFAULT NULL COMMENT '入库日期',
  `original_qty` int NOT NULL DEFAULT 0 COMMENT '原始数量',
  `remaining_qty` int NOT NULL DEFAULT 0 COMMENT '剩余数量',
  `unit_cost` decimal(14,4) NOT NULL DEFAULT 0 COMMENT '单位成本',
  `is_estimated` tinyint NOT NULL DEFAULT 0 COMMENT '是否暂估成本: 0=否, 1=是',
  `status` varchar(10) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE/EXHAUSTED',
  `create_by` varchar(50) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_org_wh_sku` (`org_id`, `warehouse_id`, `sku_id`),
  KEY `idx_batch_no` (`batch_no`),
  KEY `idx_inbound_date` (`inbound_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存批次';
```

- [ ] **Step 3: 执行 DDL**

Run both: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/173_self_purchase_tables_ddl.sql`
Run: `python .claude/skills/mysql-query/scripts/ddl_executor.py --sql-file=database/sql/174_self_stock_tables_ddl.sql`
Verify: `SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='mall_manage_system_dev' AND table_name LIKE 'self_%'` → expect 13 (4 from 2-A + 9 from 2-B)

- [ ] **Step 4: Commit**

```bash
git add database/sql/173_self_purchase_tables_ddl.sql database/sql/174_self_stock_tables_ddl.sql
git commit -m "feat(self): add DDL for purchase tables and stock tables (Phase 2-B)"
```

---

### Task 2: Entity + Mapper — 全部 9 张新表

**Files:**
- Create 9 entity files under `backend/src/main/java/com/mallmanagesystem/self/entity/`
- Create 9 mapper interfaces under `backend/src/main/java/com/mallmanagesystem/self/mapper/`
- Create 9 mapper XMLs under `backend/src/main/resources/mapper/self/`

**Entity 字段完全对应 DDL 列，使用以下模式：**
- `@TableId(type = IdType.ASSIGN_ID)` + `@JsonSerialize(using = ToStringSerializer.class)` on Long ID fields
- `@TableName("表名")`
- `@Data @EqualsAndHashCode(callSuper = false)`
- `implements Serializable`
- `private static final long serialVersionUID = 1L;`
- 审计字段: `create_by`, `create_time`, `update_by`, `update_time` with `@TableField(fill = FieldFill.INSERT)` / `FieldFill.INSERT_UPDATE`

**9个Entity清单（每个字段完全对应DDL）：**
1. `SelfPurchaseContract` — id, orgId, deptId, contractNo, supplierId, supplierName, purchaseMode, startDate, endDate, paymentTerms, taxRate, totalAmount, status, workflowInstanceId, attachmentUrl, remark + 审计字段
2. `SelfPurchaseOrder` — id, orgId, deptId, orderNo, contractId, contractNo, supplierId, supplierName, orderType, warehouseId, expectedArrivalDate, totalAmount, totalQty, status, workflowInstanceId, remark + 审计字段
3. `SelfPurchaseOrderItem` — id, orderId, skuId, skuCode, skuName, specValues, qty, unitPrice, taxRate, grossAmount, taxAmount, netAmount, receivedQty
4. `SelfInbound` — id, orgId, deptId, inboundNo, orderId, orderNo, contractId, supplierId, supplierName, warehouseId, inboundDate, totalAmount, totalQty, status, remark + 审计字段
5. `SelfInboundItem` — id, inboundId, orderItemId, skuId, skuCode, skuName, specValues, qty, unitPrice, taxRate, grossAmount, taxAmount, netAmount, batchNo
6. `SelfPurchaseReturn` — id, orgId, deptId, returnNo, inboundId, contractId, supplierId, supplierName, warehouseId, returnDate, totalAmount, totalQty, returnReason, status, remark + 审计字段
7. `SelfPurchaseReturnItem` — id, returnId, inboundItemId, skuId, skuCode, skuName, specValues, qty, unitPrice, taxRate, grossAmount, taxAmount, netAmount, batchNo
8. `SelfStock` — id, orgId, warehouseId, skuId, qty(BigDecimal), avgCost, totalCost, safetyStock, status, + 审计字段
9. `SelfStockBatch` — id, orgId, warehouseId, skuId, batchNo, inboundId, inboundItemId, inboundDate, originalQty, remainingQty, unitCost, isEstimated(Integer), status(String), + 审计字段

**Mapper接口：每个 `extends BaseMapper<Entity>` + `@Mapper`**
**Mapper XML：每个只含基础骨架 `<mapper namespace="...">`**

- [ ] **Step 1: 创建全部文件**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/self/entity/ backend/src/main/java/com/mallmanagesystem/self/mapper/ backend/src/main/resources/mapper/self/
git commit -m "feat(self): add entities and mappers for purchase and stock tables (9 tables)"
```

---

### Task 3: DTO + VO — 采购与库存

**Files:**
- Create 11 DTO files under `dto/`
- Create 9 VO files under `vo/`

**DTO 清单：**
1. `SelfPurchaseContractDTO` — id, orgId, deptId, contractNo, supplierId, supplierName, purchaseMode, startDate, endDate, paymentTerms, taxRate, totalAmount, attachmentUrl, remark
2. `SelfPurchaseContractQueryDTO` — pageNum, pageSize, keyword, supplierId, purchaseMode, status, startDate, endDate
3. `SelfPurchaseOrderDTO` — id, orgId, deptId, orderNo, contractId, contractNo, supplierId, supplierName, orderType, warehouseId, expectedArrivalDate, remark, items(List<SelfPurchaseOrderItemDTO>)
4. `SelfPurchaseOrderItemDTO` — skuId, skuCode, skuName, specValues, qty, unitPrice, taxRate
5. `SelfPurchaseOrderQueryDTO` — pageNum, pageSize, keyword, contractId, supplierId, status, orderType
6. `SelfInboundDTO` — id, orgId, deptId, inboundNo, orderId, orderNo, contractId, supplierId, supplierName, warehouseId, inboundDate, remark, items(List<SelfInboundItemDTO>)
7. `SelfInboundItemDTO` — orderItemId, skuId, skuCode, skuName, specValues, qty, unitPrice, taxRate
8. `SelfInboundQueryDTO` — pageNum, pageSize, keyword, supplierId, warehouseId, status, startDate, endDate
9. `SelfPurchaseReturnDTO` — id, orgId, deptId, returnNo, inboundId, contractId, supplierId, supplierName, warehouseId, returnDate, returnReason, remark, items(List<SelfPurchaseReturnItemDTO>)
10. `SelfPurchaseReturnItemDTO` — inboundItemId, skuId, skuCode, skuName, specValues, qty, unitPrice, taxRate, batchNo
11. `SelfPurchaseReturnQueryDTO` — pageNum, pageSize, keyword, supplierId, status, startDate, endDate

**VO 清单：**
1. `SelfPurchaseContractVO` — 全字段 + statusLabel
2. `SelfPurchaseOrderVO` — 全字段 + items(List<SelfPurchaseOrderItemVO>)
3. `SelfPurchaseOrderItemVO` — 全明细字段
4. `SelfInboundVO` — 全字段 + warehouseName + items(List<SelfInboundItemVO>)
5. `SelfInboundItemVO` — 全明细字段
6. `SelfPurchaseReturnVO` — 全字段 + warehouseName + items(List<SelfPurchaseReturnItemVO>)
7. `SelfPurchaseReturnItemVO` — 全明细字段
8. `SelfStockVO` — 全字段 + warehouseName + skuCode + skuName
9. `SelfStockBatchVO` — 全字段 + skuCode + skuName

所有 Long 类型 ID 字段加 `@JsonSerialize(using = ToStringSerializer.class)`。

- [ ] **Step 1: 创建全部 DTO 和 VO 文件**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/self/dto/ backend/src/main/java/com/mallmanagesystem/self/vo/
git commit -m "feat(self): add DTOs and VOs for purchase and stock modules"
```

---

### Task 4: Stock Service — 库存核心操作

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/self/service/ISelfStockService.java`
- Create: `backend/src/main/java/com/mallmanagesystem/self/service/impl/SelfStockServiceImpl.java`

**核心方法：**

```java
public interface ISelfStockService {
    /** 入库增加库存 + 创建批次 */
    void increaseStock(Long orgId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo,
                       Long inboundId, Long inboundItemId, LocalDate inboundDate);

    /** 退货扣减库存 + 扣减批次（退最新批次优先） */
    void decreaseStock(Long orgId, Long warehouseId, Long skuId,
                       int qty, BigDecimal unitCost, String batchNo);

    /** 查询库存 */
    Result<PageResult<SelfStockVO>> queryStock(SelfStockQueryDTO dto);

    /** 查询批次 */
    Result<List<SelfStockBatchVO>> queryBatches(Long warehouseId, Long skuId);
}
```

**increaseStock 逻辑：**
1. 查找 `self_stock` WHERE `org_id + warehouse_id + sku_id`
2. 如果不存在 → INSERT：qty=入库量, avgCost=入库单价, totalCost=qty*avgCost
3. 如果存在 → UPDATE：newQty = oldQty + 入库量, newTotalCost = oldTotalCost + 入库金额, avgCost = newTotalCost / newQty
4. INSERT `self_stock_batch`：original_qty=入库量, remaining_qty=入库量, unit_cost=入库单价

**decreaseStock 逻辑：**
1. 查找 `self_stock` WHERE `org_id + warehouse_id + sku_id`（必须存在）
2. UPDATE：newQty = oldQty - 退货量, newTotalCost = oldTotalCost - 退货金额, avgCost 重新计算
3. 扣减批次：按 batch_no 匹配（如果指定）或按 inbound_date DESC 扣最新批次，减少 remaining_qty

- [ ] **Step 1: 实现 ISelfStockService + SelfStockServiceImpl**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

---

### Task 5: Purchase Contract Service + Controller + Workflow

**Files:**
- Create: `ISelfPurchaseContractService.java` + `SelfPurchaseContractServiceImpl.java`
- Create: `SelfPurchaseContractController.java`
- Create: `PurchaseContractWorkflowCallback.java`

**Service 方法：**
- `create(DTO)` — 编码规则生成合同号 → INSERT → 返回id
- `update(DTO)` — 仅 DRAFT 状态可编辑
- `delete(id)` — 仅 DRAFT 状态可删除
- `detail(id)` — 返回VO
- `page(QueryDTO)` — 多条件分页查询
- `submit(id)` — DRAFT → PENDING，触发工作流
- `cancel(id)` — DRAFT/PENDING → CANCELLED

**Controller 端点 (7个)：**
- POST `/self/purchase-contract/create` — self:purchase:contract:create
- PUT `/self/purchase-contract/update` — self:purchase:contract:edit
- DELETE `/self/purchase-contract/{id}` — self:purchase:contract:delete
- GET `/self/purchase-contract/{id}` — self:purchase:contract
- GET `/self/purchase-contract/page` — self:purchase:contract
- POST `/self/purchase-contract/{id}/submit` — self:purchase:contract:submit
- POST `/self/purchase-contract/{id}/cancel` — self:purchase:contract:edit

**WorkflowCallback（参照 JointContractWorkflowCallback）：**
- `onProcessStart()` → status = "PENDING"
- `onApproved()` → status = "ACTIVE"
- `onRejected()` → status = "DRAFT"
- `onProcessWithdraw()` → status = "DRAFT"

**编码规则：** 合同号格式 `PCG{YYYYMMDD}{4位序号}`，使用 ICodeRuleService

- [ ] **Step 1: 实现 Service + Controller + WorkflowCallback**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

---

### Task 6: Purchase Order Service + Controller

**Files:**
- Create: `ISelfPurchaseOrderService.java` + `SelfPurchaseOrderServiceImpl.java`
- Create: `SelfPurchaseOrderController.java`

**Service 方法：**
- `create(DTO)` — 含 items 明细，编码规则生成订单号，校验合同状态必须为 ACTIVE，计算行级金额(gross=qty*unitPrice, tax=gross*taxRate, net=gross-tax)
- `update(DTO)` — 仅 DRAFT 状态
- `delete(id)` — 仅 DRAFT，级联删除 items
- `detail(id)` — 返回订单 + items
- `page(QueryDTO)` — 分页查询
- `submit(id)` — DRAFT → APPROVED（简化版，超阈值走工作流，此处先直接通过）

**Controller 端点 (6个)：**
- POST `/self/purchase-order/create` — self:purchase:order:create
- PUT `/self/purchase-order/update` — self:purchase:order:edit
- DELETE `/self/purchase-order/{id}` — self:purchase:order:delete
- GET `/self/purchase-order/{id}` — self:purchase:order
- GET `/self/purchase-order/page` — self:purchase:order
- POST `/self/purchase-order/{id}/submit` — self:purchase:order:edit

- [ ] **Step 1: 实现 Service + Controller**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

---

### Task 7: Purchase Inbound Service + Controller (含库存+批次+应付触发)

**Files:**
- Create: `ISelfInboundService.java` + `SelfInboundServiceImpl.java`
- Create: `SelfInboundController.java`

**Service 方法：**
- `create(DTO)` — 含 items 明细，编码规则生成入库单号
- `update(DTO)` — 仅 DRAFT 状态
- `delete(id)` — 仅 DRAFT，级联删除 items
- `detail(id)` — 返回入库单 + items
- `page(QueryDTO)` — 分页查询
- **`confirm(id)`** — 核心方法：DRAFT → CONFIRMED，事务内触发以下副作用：
  1. 遍历 items，为每个 SKU 调用 `SelfStockService.increaseStock()`
  2. 为每个 item 生成 batch_no（格式 `INB{yyyyMMdd}{序号}`）
  3. 生成应付账单：`Bill direction=PAYABLE, billSource=SELF_PURCHASE, feeSource=CONTRACT, partnerId=supplierId, contractId=contractId, grossAmount/ taxAmount/ netAmount, status=DRAFT`
  4. 更新订单的 receivedQty 和状态（PARTIAL_RECEIVED / FULLY_RECEIVED）
- `cancel(id)` — CONFIRMED → CANCELLED（仅限未生成付款的入库单）

**Controller 端点 (7个)：**
- POST `/self/inbound/create` — self:inbound:create
- PUT `/self/inbound/update` — self:inbound:edit
- DELETE `/self/inbound/{id}` — self:inbound:delete
- GET `/self/inbound/{id}` — self:inbound:list
- GET `/self/inbound/page` — self:inbound:list
- POST `/self/inbound/{id}/confirm` — self:inbound:edit
- POST `/self/inbound/{id}/cancel` — self:inbound:edit

- [ ] **Step 1: 实现 Service + Controller**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

---

### Task 8: Purchase Return Service + Controller

**Files:**
- Create: `ISelfPurchaseReturnService.java` + `SelfPurchaseReturnServiceImpl.java`
- Create: `SelfPurchaseReturnController.java`

**Service 方法：**
- `create(DTO)` — 含 items，编码规则生成退货单号
- `detail(id)` — 返回退货单 + items
- `page(QueryDTO)` — 分页查询
- **`confirm(id)`** — DRAFT → CONFIRMED，事务内触发：
  1. 遍历 items，为每个 SKU 调用 `SelfStockService.decreaseStock()`
  2. 生成红字应付账单：Bill 金额为负值（`-grossAmount`），冲减原应付
- `delete(id)` — 仅 DRAFT

**Controller 端点 (5个)：**
- POST `/self/purchase-return/create` — self:purchase:return:create
- GET `/self/purchase-return/{id}` — self:purchase:return
- GET `/self/purchase-return/page` — self:purchase:return
- POST `/self/purchase-return/{id}/confirm` — self:purchase:return:create
- DELETE `/self/purchase-return/{id}` — self:purchase:return:delete

- [ ] **Step 1: 实现 Service + Controller**
- [ ] **Step 2: 编译验证**
- [ ] **Step 3: Commit**

---

### Task 9: 编码规则 + 通知模板 + 单元测试

**Files:**
- Create: `database/sql/175_self_purchase_code_rules.sql`
- Create: 5 test files under `backend/src/test/java/com/mallmanagesystem/self/`

**编码规则 SQL（插入 sys_code_rule）：**
- 合同号：ruleCode=SELF_PURCHASE_CONTRACT, prefix=PCG, dateFormat=yyyyMMdd, seqLength=4
- 订单号：ruleCode=SELF_PURCHASE_ORDER, prefix=POD, dateFormat=yyyyMMdd, seqLength=4
- 入库号：ruleCode=SELF_INBOUND, prefix=INB, dateFormat=yyyyMMdd, seqLength=4
- 退货号：ruleCode=SELF_PURCHASE_RETURN, prefix=RET, dateFormat=yyyyMMdd, seqLength=4

**通知模板（插入 sys_notification_template）：**
- PURCHASE_CONTRACT_SUBMITTED — 采购合同提交审批
- PURCHASE_CONTRACT_APPROVED — 采购合同审批通过
- PURCHASE_CONTRACT_REJECTED — 采购合同审批驳回
- SELF_INBOUND_CONFIRMED — 采购入库确认（通知财务）

**单元测试：**
1. `SelfStockServiceTest` (5 tests) — increaseStock 新建/累加, decreaseStock 扣减/批次扣减
2. `SelfPurchaseContractServiceTest` (4 tests) — create, duplicateReject, submitDraftOnly, deleteDraftOnly
3. `SelfPurchaseOrderServiceTest` (3 tests) — createWithItems, updateDraftOnly, submit
4. `SelfInboundServiceTest` (4 tests) — create, confirmTriggers, stockIncrease, billGenerated
5. `SelfPurchaseReturnServiceTest` (3 tests) — create, confirmTriggers, stockDecrease

Total: 19 tests

- [ ] **Step 1: 执行编码规则和通知模板 SQL**
- [ ] **Step 2: 编写全部单元测试**
- [ ] **Step 3: 编译测试并运行**
- [ ] **Step 4: Commit**

---

## 自查清单

- [x] 9张新表 DDL 已执行
- [x] 含税/去税四字段(gross_amount/tax_amount/net_amount/tax_rate)存在于所有金额表
- [x] Entity 字段与 DDL 完全对齐
- [x] 入库确认触发 stock + batch + bill（事务内）
- [x] 退货确认触发 stock 扣减 + 红字 bill
- [x] Controller 权限码与菜单 perms 一致
- [x] @Log 注解加在写操作上
- [x] @Transactional 加在触发副作用的写操作上
- [x] Java 8 兼容
- [x] 编码规则覆盖合同/订单/入库/退货
