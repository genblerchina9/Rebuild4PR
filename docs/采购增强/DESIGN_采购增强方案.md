# 采购增强方案：包装含量 + 赠品 + 批次保质期

## 一、现状分析

### 已有基础设施
| 模块 | 现状 |
|------|------|
| 库存 `self_stock` | 按 `org+warehouse+sku` 汇总，加权平均成本，无单位概念 |
| 批次 `self_stock_batch` | 入库时自动创建，含 `batch_no`、`original_qty`、`remaining_qty`、`unit_cost`，**无保质期字段** |
| 入库 `self_inbound_item` | 有 `batch_no` 字段但仅存一个，**无保质期/赠品标记** |
| 采购订单 `self_purchase_order_item` | 有 `qty`、`tax_inclusive_price`，**无单位/换算率/赠品标记** |
| 商品 SKU `merchant_product_sku` | 有 `cost_price`、`retail_price`，**无包装换算** |

### 需要补齐的能力
1. SKU 上定义包装单位和换算率
2. 采购订单支持按采购单位下单 + 自动换算基本单位数量
3. 采购订单支持赠品行标记
4. 入库环节支持按保质期拆批次
5. 批次表增加生产日期、到期日期、批次类型（正常/赠品）
6. 出库按 FEFO 策略扣减
7. 临期预警定时任务

---

## 二、数据库变更

### 2.1 新增表：`product_uom`（商品包装单位换算）

```sql
CREATE TABLE product_uom (
  id            BIGINT       NOT NULL PRIMARY KEY,
  sku_id        BIGINT       NOT NULL COMMENT 'SKU ID',
  uom_name      VARCHAR(20)  NOT NULL COMMENT '单位名称：箱、瓶、件、盒',
  uom_code      VARCHAR(20)  NULL     COMMENT '单位编码：CARTON、PIECE',
  conversion_rate DECIMAL(10,4) NOT NULL DEFAULT 1 COMMENT '换算率：1此单位 = N基本单位',
  is_base       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否基本单位(最小计量单位)',
  is_purchase   TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认采购单位',
  is_retail     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认零售单位',
  status        TINYINT      NOT NULL DEFAULT 1,
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_sku_id (sku_id)
) COMMENT '商品包装单位换算表';
```

**示例数据**：

| sku_id | uom_name | conversion_rate | is_base | is_purchase |
|--------|----------|----------------|---------|-------------|
| 101 | 瓶 | 1 | 1 | 0 |
| 101 | 箱 | 24 | 0 | 1 |
| 102 | 件 | 1 | 1 | 1 |

### 2.2 修改表：`self_purchase_order_item`（采购订单明细）

新增字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| `purchase_uom` | varchar(20) | 采购单位名称（箱/瓶/件） |
| `conversion_rate` | decimal(10,4) DEFAULT 1 | 换算率 |
| `base_qty` | int DEFAULT 0 | 基本单位数量 = qty × conversion_rate |
| `is_gift` | tinyint DEFAULT 0 | 是否赠品：0-否，1-是 |

### 2.3 修改表：`self_inbound_item`（入库明细）

新增字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| `is_gift` | tinyint DEFAULT 0 | 是否赠品 |
| `production_date` | date | 生产日期 |
| `expiry_date` | date | 到期日期 |

### 2.4 修改表：`self_stock_batch`（库存批次）

新增字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| `batch_type` | varchar(10) DEFAULT 'NORMAL' | 批次类型：NORMAL-正常，GIFT-赠品 |
| `production_date` | date | 生产日期 |
| `expiry_date` | date | 到期日期 |
| `supplier_id` | bigint | 供应商ID（便于追溯） |

---

## 三、业务流程设计

### 3.1 包装含量流程

```
商品主数据 → SKU管理 → 维护包装单位(product_uom)
                              ↓
采购订单录入 → 选择SKU → 自动带出采购单位+换算率
                              ↓
               录入数量(采购单位) → 自动计算 base_qty
               例如: 10箱 × 24 = 240瓶
                              ↓
入库 → 以 base_qty(基本单位) 为准入库
```

**关键规则**：
- 每个SKU必须有一个基本单位（is_base=1, conversion_rate=1）
- 采购订单明细的金额计算按采购单位（10箱 × 单价/箱）
- 入库数量按基本单位（240瓶）
- 库存始终以基本单位计量

### 3.2 赠品流程

```
采购订单录入
  ├─ 行1: 可乐 100箱 单价50 is_gift=N  → 金额5000
  └─ 行2: 可乐 10箱  单价0  is_gift=Y  → 金额0
                ↓
     总金额 = 5000（不含赠品）
     总数量 = 110箱 = 2640瓶（含赠品用于库存）
                ↓
入库时:
  ├─ 正常批次: 2400瓶, unit_cost = 5000/2640 = 1.8939（摊薄）
  └─ 赠品批次: 240瓶,  unit_cost = 0, batch_type=GIFT
                ↓
库存汇总: 2640瓶, avg_cost = 5000/2640 = 1.8939
```

**关键规则**：
- 赠品行金额为0，不参与订单总金额
- 入库时赠品创建独立批次（batch_type=GIFT），成本为0
- 加权平均成本自动摊薄（总成本/总数量）
- 赠品数量参与库存数量

### 3.3 批次保质期流程

```
采购订单: 100件化妆品
         ↓
入库验收（关键环节）
  ┌─────────────────────────────────────────────┐
  │ 入库明细: SKU=化妆品, 总数量=100件          │
  │                                             │
  │ 拆批次（可动态增行）:                        │
  │ ├─ 批次1: 30件, 生产日期2026-01, 到期2028-01│
  │ ├─ 批次2: 40件, 生产日期2026-03, 到期2028-03│
  │ └─ 批次3: 30件, 生产日期2026-05, 到期2028-05│
  └─────────────────────────────────────────────┘
         ↓
self_stock_batch 表（3条记录）
  ├─ batch_no=INB202605110001, qty=30, expiry=2028-01, status=ACTIVE
  ├─ batch_no=INB202605110002, qty=40, expiry=2028-03, status=ACTIVE
  └─ batch_no=INB202605110003, qty=30, expiry=2028-05, status=ACTIVE
         ↓
self_stock 汇总: 100件, avg_cost=加权平均
```

**关键规则**：
- 入库时如果不需要批次管理（如服装），可以不填生产日期/到期日期，整批一条
- 需要保质期管理的商品（食品、化妆品），入库时必须按批次拆行
- 出库按 FEFO（First Expire First Out）策略自动匹配批次
- 临期预警：距到期 < N 天的批次标记为"临期"

---

## 四、入库页面UI改造

当前入库明细是一行一条SKU。改造后支持**批次拆行**：

```
┌─────────────────────────────────────────────────────────────────┐
│ 入库明细                                                        │
│ ┌──────┬──────────┬────┬──────┬──────────┬──────────┬────────┐ │
│ │SKU   │ 名称     │数量│含税  │生产日期   │到期日期   │批次号  │ │
│ ├──────┼──────────┼────┼──────┼──────────┼──────────┼────────┤ │
│ │30001 │ 化妆品A  │ 30 │45.00 │2026-01-15│2028-01-15│自动生成 │ │
│ │30001 │ 化妆品A  │ 40 │45.00 │2026-03-01│2028-03-01│自动生成 │ │
│ │30001 │ 化妆品A  │ 30 │45.00 │2026-05-01│2028-05-01│自动生成 │ │
│ └──────┴──────────┴────┴──────┴──────────┴──────────┴────────┘ │
│  [+ 拆批次]  [+ 添加商品]  共 100 件                             │
└─────────────────────────────────────────────────────────────────┘
```

操作方式：
1. 选择商品后默认一行（总数量），点击"拆批次"按钮可拆为多行
2. 每行填写该批次的数量、生产日期、到期日期
3. 批次号在确认入库时自动生成
4. 赠品行从采购订单带入，is_gift=Y，自动标记

---

## 五、出库FEFO策略

```
decreaseStock(skuId, qty)
    ↓
查询该SKU在当前仓库的所有 ACTIVE 批次，按 expiry_date ASC 排序
    ↓
while (need_qty > 0):
    取最早到期的批次
      ├─ batch.remaining_qty >= need_qty → 直接扣减该批次
      └─ batch.remaining_qty < need_qty  → 扣完该批次，need_qty 减去已扣量，继续下一批次
    ↓
更新 self_stock 汇总数量和成本
```

---

## 六、定时任务

### 6.1 临期预警（每日）

```
检查 self_stock_batch:
  - status = ACTIVE
  - expiry_date 不为空
  - DATEDIFF(expiry_date, CURDATE()) <= 预警天数（如30天）
  → 标记 batch.status = 'NEAR_EXPIRY'
  → 发送通知给相关人员
```

### 6.2 过期冻结（每日）

```
检查 self_stock_batch:
  - status IN ('ACTIVE', 'NEAR_EXPIRY')
  - expiry_date < CURDATE()
  → 更新 batch.status = 'EXPIRED'
  → 冻结库存（remaining_qty 不再参与可用库存计算）
```

---

## 七、实施拆分（按优先级）

### Phase 1：批次保质期（核心，影响库存准确性）
1. `self_stock_batch` 增加 `production_date`、`expiry_date`、`batch_type`、`supplier_id`
2. `self_inbound_item` 增加 `is_gift`、`production_date`、`expiry_date`
3. 入库页面支持批次拆行 + 保质期录入
4. 入库确认时创建带保质期的批次记录
5. 出库 FEFO 策略
6. 临期预警 + 过期冻结定时任务

### Phase 2：包装含量
1. 新建 `product_uom` 表
2. 商品SKU管理页面增加包装单位维护
3. 采购订单明细增加 `purchase_uom`、`conversion_rate`、`base_qty`
4. 入库时以 `base_qty` 为准入库

### Phase 3：赠品
1. 采购订单明细增加 `is_gift`
2. 赠品行金额为0，不参与订单总额
3. 入库时赠品行创建 `batch_type=GIFT` 批次
4. 成本摊薄计算

---

## 八、待确认问题

1. **包装含量是否全部商品都需要？** 如果当前只有饮料/食品等品类需要，可以做成可选功能——有换算率的SKU按换算，没有的默认换算率=1。

2. **赠品成本摊薄方式？** 方案中是"总成本/总数量（含赠品）"得出摊薄均价。另一种做法是赠品批次独立不计入成本（avg_cost只按正常批次算）。需要确认财务要求。

3. **保质期预警天数？** 建议做成可配置项（如30/60/90天），不同品类可能要求不同。

4. **批次号规则？** 当前是 `INB+日期+序号`。如果拆批次，建议改为 `INB+日期+序号-子序号`（如 INB20260511-0001-01）。

5. **过期商品处理流程？** 过期后是直接报损，还是走审批流程后报损？需要确认。
