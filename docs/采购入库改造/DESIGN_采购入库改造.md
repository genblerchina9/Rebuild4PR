# DESIGN — 采购入库单据改造

> 阶段: Architect (架构) | 创建: 2026-05-06 | 状态: 待确认

---

## 1. 整体架构

### 1.1 架构图

```mermaid
graph TB
    subgraph Frontend["前端 (Vue 3 + Element Plus)"]
        IL[InboundList.vue<br/>列表+搜索+工具栏]
        IF[InboundFormDialog.vue<br/>编辑弹窗]
        PS[ProductSelectDialog.vue<br/>商品选择弹窗]
    end

    subgraph Backend["后端 (Spring Boot)"]
        IC[SelfInboundController<br/>REST API]
        IS[SelfInboundServiceImpl<br/>业务逻辑]
        IM[SelfInboundMapper<br/>数据访问]
        SS[ISelfStockService<br/>库存服务]
        BS[IBillService<br/>账单服务]
    end

    subgraph Database["数据库 (MySQL)"]
        SI[self_inbound<br/>入库主表]
        SII[self_inbound_item<br/>入库明细]
        SPO[self_purchase_order<br/>采购订单]
        SPC[self_purchase_contract<br/>采购合同]
        SST[self_stock<br/>库存]
        SSB[self_stock_batch<br/>库存批次]
        MI[merchant_info<br/>供应商]
        MP[merchant_product<br/>商品/SKU]
    end

    IL --> IC
    IF --> IC
    PS --> IC

    IC --> IS
    IS --> IM
    IS --> SS
    IS --> BS

    IM --> SI
    IM --> SII
    IM --> SPO
    IM --> SPC
    IM --> MI
    IM --> MP
    SS --> SST
    SS --> SSB
```

### 1.2 数据流向

```mermaid
flowchart LR
    A[用户新增入库单] --> B[填写表头信息]
    B --> C[选择商品/关联订单]
    C --> D[填写收货数量和价格]
    D --> E[保存草稿 DRAFT]
    E --> F[提交审核 APPROVED]
    F --> G[确认收货 CONFIRMED]
    G --> H[更新库存]
    G --> I[生成应付]
    G --> J[推送凭证]
```

---

## 2. 数据库变更设计

### 2.1 self_inbound DDL 变更

```sql
-- 新增字段
ALTER TABLE self_inbound ADD COLUMN order_type VARCHAR(20) DEFAULT 'NORMAL' COMMENT '订单类型: NORMAL/URGENT/RETURN';
ALTER TABLE self_inbound ADD COLUMN contract_no VARCHAR(64) DEFAULT NULL COMMENT '合同号';
ALTER TABLE self_inbound ADD COLUMN store_id BIGINT DEFAULT NULL COMMENT '门店ID';
ALTER TABLE self_inbound ADD COLUMN store_name VARCHAR(100) DEFAULT NULL COMMENT '门店名称';
ALTER TABLE self_inbound ADD COLUMN biz_mode VARCHAR(20) DEFAULT 'PURCHASE' COMMENT '经营方式: PURCHASE/CONSIGNMENT';
ALTER TABLE self_inbound ADD COLUMN original_no VARCHAR(64) DEFAULT NULL COMMENT '原始单号(供应商送货单号)';
ALTER TABLE self_inbound ADD COLUMN valid_date_start DATE DEFAULT NULL COMMENT '有效期起';
ALTER TABLE self_inbound ADD COLUMN valid_date_end DATE DEFAULT NULL COMMENT '有效期止';
ALTER TABLE self_inbound ADD COLUMN buyer_id BIGINT DEFAULT NULL COMMENT '买手/采购员ID';
ALTER TABLE self_inbound ADD COLUMN buyer_name VARCHAR(50) DEFAULT NULL COMMENT '买手名称';
ALTER TABLE self_inbound ADD COLUMN total_retail_amount DECIMAL(14,2) DEFAULT 0 COMMENT '零售合计';
ALTER TABLE self_inbound ADD COLUMN total_tax_amount DECIMAL(14,2) DEFAULT 0 COMMENT '税额合计';
ALTER TABLE self_inbound ADD COLUMN total_net_amount DECIMAL(14,2) DEFAULT 0 COMMENT '不含税合计';
ALTER TABLE self_inbound ADD COLUMN dept_name VARCHAR(100) DEFAULT NULL COMMENT '部门名称';

-- 更新状态字段: DRAFT/APPROVED/CONFIRMED/CANCELLED
-- status 字段已为 varchar，无需变更类型
```

### 2.2 self_inbound_item DDL 变更

```sql
-- 新增字段
ALTER TABLE self_inbound_item ADD COLUMN sku_barcode VARCHAR(64) DEFAULT NULL COMMENT 'SKU条码';
ALTER TABLE self_inbound_item ADD COLUMN order_qty INT DEFAULT 0 COMMENT '订货件数';
ALTER TABLE self_inbound_item ADD COLUMN order_sub_qty INT DEFAULT 0 COMMENT '订货细数';
ALTER TABLE self_inbound_item ADD COLUMN received_sub_qty INT DEFAULT 0 COMMENT '收货细数';
ALTER TABLE self_inbound_item ADD COLUMN tax_inclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '含税进价';
ALTER TABLE self_inbound_item ADD COLUMN tax_exclusive_price DECIMAL(14,4) DEFAULT 0 COMMENT '不含税进价';
ALTER TABLE self_inbound_item ADD COLUMN retail_price DECIMAL(14,4) DEFAULT 0 COMMENT '零售价';
```

### 2.3 实体关系图

```mermaid
erDiagram
    SELF_INBOUND ||--o{ SELF_INBOUND_ITEM : "1:N"
    SELF_INBOUND }o--|| MERCHANT_INFO : "supplier_id"
    SELF_INBOUND }o--o| SELF_PURCHASE_ORDER : "order_id"
    SELF_INBOUND }o--o| SELF_PURCHASE_CONTRACT : "contract_id"
    SELF_INBOUND }o--|| SELF_WAREHOUSE : "warehouse_id"
    SELF_INBOUND_ITEM }o--|| MERCHANT_PRODUCT : "sku_id"

    SELF_INBOUND {
        bigint id PK
        varchar inbound_no UK
        varchar order_type
        varchar biz_mode
        bigint supplier_id FK
        varchar supplier_name
        bigint order_id FK
        varchar order_no
        bigint contract_id FK
        varchar contract_no
        bigint store_id
        varchar store_name
        bigint warehouse_id FK
        date inbound_date
        date valid_date_start
        date valid_date_end
        varchar original_no
        bigint buyer_id
        varchar buyer_name
        int total_qty
        decimal total_amount
        decimal total_retail_amount
        decimal total_tax_amount
        decimal total_net_amount
        varchar status
    }

    SELF_INBOUND_ITEM {
        bigint id PK
        bigint inbound_id FK
        bigint sku_id FK
        varchar sku_code
        varchar sku_barcode
        varchar sku_name
        int order_qty
        int order_sub_qty
        int qty
        int received_sub_qty
        decimal tax_inclusive_price
        decimal tax_exclusive_price
        decimal retail_price
        decimal tax_rate
        decimal gross_amount
        decimal tax_amount
        decimal net_amount
    }
```

---

## 3. 后端设计

### 3.1 实体变更

**SelfInbound.java** 新增字段:
```java
private String orderType;        // NORMAL/URGENT/RETURN
private String contractNo;
private Long storeId;
private String storeName;
private String bizMode;          // PURCHASE/CONSIGNMENT
private String originalNo;
private LocalDate validDateStart;
private LocalDate validDateEnd;
private Long buyerId;
private String buyerName;
private BigDecimal totalRetailAmount;
private BigDecimal totalTaxAmount;
private BigDecimal totalNetAmount;
private String deptName;
```

**SelfInboundItem.java** 新增字段:
```java
private String skuBarcode;
private Integer orderQty;
private Integer orderSubQty;
private Integer receivedSubQty;
private BigDecimal taxInclusivePrice;
private BigDecimal taxExclusivePrice;
private BigDecimal retailPrice;
```

### 3.2 DTO/VO 变更

**SelfInboundDTO** 新增对应字段 + items 列表。
**SelfInboundItemDTO** 新增对应字段。
**SelfInboundQueryDTO** 新增: orderType, storeId, startDate, endDate。
**SelfInboundVO / SelfInboundItemVO** 新增对应展示字段。

### 3.3 Service 变更

**SelfInboundServiceImpl** 修改:

| 方法 | 变更内容 |
|------|---------|
| create() | 接收并保存新字段，自动计算零售合计/税额合计/不含税合计 |
| update() | 同上 |
| page() | 支持 orderType、storeId、日期范围筛选 |
| submit() | **新增**: DRAFT → APPROVED |
| confirm() | 修改: APPROVED → CONFIRMED（原为 DRAFT → CONFIRMED） |
| cancel() | **新增**: APPROVED → CANCELLED |

**计算逻辑**:
```
不含税进价 = 含税进价 / (1 + 税率/100)
税额 = 含税进价 - 不含税进价
明细价税合计 = 含税进价 × 收货件数

主表汇总:
totalAmount = SUM(明细价税合计)        -- 价税合计
totalNetAmount = SUM(不含税进价 × 收货件数)  -- 不含税合计
totalTaxAmount = totalAmount - totalNetAmount  -- 税额合计
totalRetailAmount = SUM(零售价 × 收货件数)   -- 零售合计
```

### 3.4 Controller 变更

**SelfInboundController** 新增端点:

```java
@PostMapping("/{id}/submit")   // 提交审核
@PostMapping("/{id}/cancel")   // 取消
```

更新权限注解:
```java
@PreAuthorize("hasAuthority('self:inbound:edit')")   // submit
@PreAuthorize("hasAuthority('self:inbound:edit')")   // cancel
```

### 3.5 商品查询接口

复用现有 `MerchantProductMapper`，新增入库商品搜索接口:

```java
// SelfInboundController 或 MerchantProductController
@GetMapping("/self/inbound/products")
// 参数: keyword(SKU代码/条码/名称), supplierId, pageNum, pageSize
// 返回: skuId, skuCode, skuBarcode, skuName, retailPrice, specValues
```

---

## 4. 前端设计

### 4.1 组件结构

```
views/self/purchase/
├── InboundList.vue              # 列表页（完全重写）
├── InboundFormDialog.vue        # 编辑弹窗（新建）
└── ProductSelectDialog.vue      # 商品选择弹窗（新建）
```

### 4.2 InboundList.vue 设计

**搜索区**: 7个筛选项
**工具栏**: 新增、删除、导出
**表格**: 11列 + 操作列
**分页**: 标准 Element Plus 分页

### 4.3 InboundFormDialog.vue 设计

**Props**: visible, mode(list/create/edit/view), inboundId
**Emits**: update:visible, success

**3个表单分组 + 汇总栏 + 可编辑明细表**

### 4.4 ProductSelectDialog.vue 设计

**功能**: 搜索SKU（代码/条码/名称），展示商品列表，勾选后确认
**Props**: visible, supplierId（可选过滤）
**Emits**: update:visible, select(items)

---

## 5. 异常处理策略

| 场景 | 处理方式 |
|------|---------|
| 非DRAFT状态编辑 | 前端禁用+后端校验拒绝 |
| 非APPROVED状态确认收货 | 同上 |
| 确认收货时库存更新失败 | 事务回滚，返回错误信息 |
| 供应商不存在 | 前端校验+后端校验 |
| 明细为空提交 | 前端校验至少1条明细 |

---

## 6. 文件变更清单

### 6.1 新增文件

| 文件 | 说明 |
|------|------|
| database/sql/210_self_inbound_enhance_ddl.sql | DDL变更脚本 |
| frontend/src/views/self/purchase/InboundFormDialog.vue | 编辑弹窗组件 |
| frontend/src/views/self/purchase/ProductSelectDialog.vue | 商品选择弹窗 |

### 6.2 修改文件

| 文件 | 变更说明 |
|------|---------|
| SelfInbound.java | 新增14个字段 |
| SelfInboundItem.java | 新增7个字段 |
| SelfInboundDTO.java | 新增对应字段 |
| SelfInboundItemDTO.java | 新增对应字段 |
| SelfInboundQueryDTO.java | 新增4个筛选字段 |
| SelfInboundVO.java | 新增展示字段 |
| SelfInboundItemVO.java | 新增展示字段 |
| SelfInboundServiceImpl.java | 新增submit/cancel方法，修改create/update/confirm |
| SelfInboundController.java | 新增submit/cancel端点，增加商品搜索端点 |
| InboundList.vue | 完全重写 |
| frontend/src/api/self/index.js | 新增API方法 |
