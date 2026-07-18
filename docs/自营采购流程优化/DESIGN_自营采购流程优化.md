# DESIGN — 自营采购流程优化

## 1. 整体架构

### 1.1 业务流转图

```mermaid
graph LR
    subgraph 合同驱动
        CT[采购合同] --> PO[采购订单]
        CT --> IB[采购入库]
        CT --> RT[采购退货]
    end

    subgraph 入库双入口
        PO -->|收货按钮跳转| IB
        DIRECT[直接入库] --> IB
    end

    subgraph 退货批次
        CT -->|合同商品| RT
        BATCH[库存批次] -->|可退数量| RT
    end

    IB -->|生成批次| BATCH
```

### 1.2 合同选择 → 信息带出流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant FE as 前端页面
    participant API as 后端API

    U->>FE: 选择合同
    FE->>API: GET /self/purchase-contract/{id}
    API-->>FE: 合同详情(含supplierId, deptIds, shopIds, items)
    FE->>FE: 供应商 = contract.supplierId (锁定disabled)
    FE->>FE: 采购部门 = contract.deptIds 解析为下拉选项(可改)
    FE->>FE: 门店 = contract.shopIds 解析为下拉选项(可改)
    FE->>FE: 库位 = 按选中门店筛选(可改)
    FE->>FE: 商品列表 = contract.items (供选择)
```

### 1.3 退货批次选择流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant FE as 前端页面
    participant API as 后端API

    U->>FE: 选择合同
    FE->>API: GET /self/purchase-contract/{id}
    API-->>FE: 合同商品列表
    FE->>FE: 展示可选商品(checkbox)

    U->>FE: 勾选商品
    FE->>API: GET /self/stock-batch/by-contract?contractId=&skuIds=
    API-->>FE: 批次列表(含batchNo, remainingQty, inboundNo)
    FE->>FE: 按SKU分组，每个批次一行，显示可退数量

    U->>FE: 填写每批次退货数量
    FE->>FE: 校验 qty ≤ remainingQty
```

## 2. 后端改动清单

### 2.1 新增接口

#### 2.1.1 根据合同ID查询合同商品列表

```
GET /self/purchase-contract/{contractId}/items
```

| 项目 | 说明 |
|------|------|
| Controller | SelfPurchaseContractController |
| Service | ISelfPurchaseContractService.getItemsByContractId(Long contractId) |
| Mapper | SelfPurchaseContractItemMapper.selectByContractId(Long contractId) |
| 返回 | Result<List<SelfPurchaseContractItemVO>> |
| VO字段 | id, productId, productCode, skuCode, productName, specification, unit, taxInclusivePrice, taxExclusivePrice, retailPrice, taxRate |
| SQL | SELECT * FROM self_purchase_contract_item WHERE contract_id = #{contractId} ORDER BY sort_order |

#### 2.1.2 根据合同+SKU查询可用批次

```
GET /self/stock-batch/available-for-return
```

| 项目 | 说明 |
|------|------|
| Controller | SelfStockBatchController (新增) 或 SelfPurchaseReturnController |
| 参数 | contractId(必填), skuIds(可选，逗号分隔) |
| Service | ISelfStockBatchService.getAvailableBatchesForReturn(Long contractId, List<Long> skuIds) |
| 返回 | Result<List<ReturnBatchVO>> |
| SQL逻辑 | 查 self_stock_batch 关联 self_inbound_item → self_inbound → contract_id，筛选 status='ACTIVE' 且 remaining_qty > 0 |

**ReturnBatchVO** (新增VO):

| 字段 | 类型 | 说明 |
|------|------|------|
| batchId | Long | 批次记录ID |
| batchNo | String | 批次号 |
| skuId | Long | SKU ID |
| skuCode | String | SKU编码 |
| skuName | String | SKU名称 |
| specValues | String | 规格 |
| inboundId | Long | 来源入库单ID |
| inboundNo | String | 来源入库单号 |
| inboundDate | String | 入库日期 |
| remainingQty | Integer | 剩余可退数量 |
| unitCost | BigDecimal | 单位成本 |
| taxInclusivePrice | BigDecimal | 含税单价 |
| taxRate | BigDecimal | 税率 |

**SQL实现方案**:

```sql
SELECT
    b.id AS batchId,
    b.batch_no AS batchNo,
    b.sku_id AS skuId,
    b.sku_code,      -- 需从inbound_item关联
    b.sku_name,      -- 需从inbound_item关联
    b.inbound_id AS inboundId,
    ib.inbound_no AS inboundNo,
    b.inbound_date AS inboundDate,
    b.remaining_qty AS remainingQty,
    b.unit_cost AS unitCost,
    ii.tax_inclusive_price AS taxInclusivePrice,
    ii.tax_rate AS taxRate
FROM self_stock_batch b
INNER JOIN self_inbound ib ON b.inbound_id = ib.id
INNER JOIN self_inbound_item ii ON b.inbound_item_id = ii.id
WHERE ib.contract_id = #{contractId}
  AND b.status = 'ACTIVE'
  AND b.remaining_qty > 0
  <if test="skuIds != null and skuIds.size() > 0">
    AND b.sku_id IN (...)
  </if>
ORDER BY b.sku_id, b.inbound_date ASC
```

**问题**: `self_stock_batch` 表目前没有 `sku_code`、`sku_name` 字段，需要从 `self_inbound_item` 关联获取。需要确认 stock_batch 表是否需要加 sku_code/sku_name 冗余字段。

**方案A（推荐）**: SQL JOIN inbound_item 获取 sku 信息，不改表结构
**方案B**: stock_batch 表加 sku_code、sku_name 冗余字段，入库时写入

### 2.2 修改接口

#### 2.2.1 DTO 校验增强

**SelfPurchaseOrderDTO**:

| 字段 | 当前 | 改为 |
|------|------|------|
| contractId | 无校验 | `@NotNull(message = "请选择合同")` |
| contractNo | 无校验 | `@NotBlank(message = "合同号不能为空")` |
| deptId | 无校验 | `@NotNull(message = "请选择采购部门")` |
| orderType | 无校验 | `@NotBlank(message = "请选择订单类型")` |
| supplierId | 有校验 | 保持不变 |

**SelfInboundDTO**:

| 字段 | 当前 | 改为 |
|------|------|------|
| contractId | 无校验 | `@NotNull(message = "请选择合同")` |
| contractNo | 无校验 | `@NotBlank(message = "合同号不能为空")` |
| deptId | 无校验 | `@NotNull(message = "请选择采购部门")` |
| orderType | 有校验 | 保持不变 |

**SelfPurchaseReturnDTO**:

| 字段 | 当前 | 改为 |
|------|------|------|
| contractId | 无校验 | `@NotNull(message = "请选择合同")` |
| returnReason | 无校验 | `@NotBlank(message = "请输入退货原因")` |

**SelfPurchaseReturnItemDTO**:

| 字段 | 当前 | 改为 |
|------|------|------|
| batchNo | 无校验 | `@NotBlank(message = "批次号不能为空")` |
| qty | 无校验 | `@NotNull` + 后端校验 ≤ 批次剩余量 |

#### 2.2.2 退货确认增加批次校验

**SelfPurchaseReturnServiceImpl.confirmReturn()** 需增加:

```java
// 校验每个退货行的批次剩余量
for (SelfPurchaseReturnItem item : returnItems) {
    SelfStockBatch batch = stockBatchMapper.selectOne(
        new LambdaQueryWrapper<SelfStockBatch>()
            .eq(SelfStockBatch::getBatchNo, item.getBatchNo())
            .eq(SelfStockBatch::getSkuId, item.getSkuId())
    );
    if (batch == null || batch.getRemainingQty() < item.getQty()) {
        throw new RuntimeException("批次" + item.getBatchNo() + "可退数量不足");
    }
}
```

### 2.3 改动文件清单

| 类型 | 文件 | 改动 |
|------|------|------|
| 新增 | SelfStockBatchController.java | 批次查询接口 |
| 新增 | ReturnBatchVO.java | 退货批次VO |
| 修改 | SelfPurchaseContractController.java | 加 getItemsByContractId 端点 |
| 修改 | ISelfPurchaseContractService.java | 加 getItemsByContractId 方法 |
| 修改 | SelfPurchaseContractServiceImpl.java | 实现方法 |
| 修改 | SelfPurchaseContractItemMapper.java | 加 selectByContractId |
| 修改 | ISelfStockBatchService.java | 加 getAvailableBatchesForReturn |
| 修改 | SelfStockBatchServiceImpl.java | 实现方法 |
| 修改 | SelfStockBatchMapper.java | 加查询方法 |
| 修改 | SelfPurchaseOrderDTO.java | 加校验注解 |
| 修改 | SelfInboundDTO.java | 加校验注解 |
| 修改 | SelfPurchaseReturnDTO.java | 加校验注解 |
| 修改 | SelfPurchaseReturnItemDTO.java | 加校验注解 |
| 修改 | SelfPurchaseReturnServiceImpl.java | confirmReturn 加批次校验 |

## 3. 前端改动清单

### 3.1 公共逻辑提取

三个页面都需要"选合同→带出信息"的逻辑，提取为可复用的 **composable**：

```
frontend/src/views/self/composables/useContractSelection.js
```

**功能**:
- `loadContracts()` — 加载合同下拉选项（只加载已生效的合同）
- `onContractChange(contractId)` — 选合同后自动加载合同详情，解析并返回:
  - supplierId, supplierName (锁定)
  - deptOptions (从 deptIds 解析为部门对象数组)
  - shopOptions (从 shopIds 解析为门店对象数组)
  - contractItems (合同商品列表)
- `loadWarehousesByShop(shopId)` — 根据门店筛选库位

### 3.2 PurchaseOrder.vue 改动

| 区域 | 改动 |
|------|------|
| 表单字段顺序 | 合同号(第一行,必填) → 供应商(锁定) → 采购部门(必填,可改) → 门店→库位(可改) → 订单类型(必填) |
| formRules | 增加 contractId, deptId, orderType 必填校验 |
| defaultFormData | 增加 contractId, contractNo 字段 |
| 合同change事件 | 调用 useContractSelection.onContractChange()，设置 supplierId(disabled), deptId, shopId |
| ProductSelectDialog | 传入 contractItems 替代 supplierId 过滤 |
| 列表操作列 | CONFIRMED 状态增加"收货"按钮 |
| 收货按钮逻辑 | `router.push({ path: '/self/inbound', query: { orderId: row.id } })` |

### 3.3 InboundList.vue 改动

| 区域 | 改动 |
|------|------|
| 表单字段顺序 | 合同号(第一行,必填) → 供应商(锁定) → 采购部门(必填,可改) → 门店→库位(可改) → 订单类型(必填) |
| 合同号字段 | 从可选改为必填，位置从后面移到第一位 |
| 合同change事件 | 同 PurchaseOrder 逻辑 |
| 订单关联 | 保留"采购订单号"字段，选合同后可过滤该合同下的订单 |
| 路由参数处理 | onMounted 检查 `route.query.orderId`，有值则自动加载订单信息填充表单 |
| ProductSelectDialog | 传入 contractItems |

**订单跳转入库的参数传递**:

```
路由: /self/inbound?orderId=xxx
页面 onMounted:
  if (route.query.orderId) {
    loadOrderDetail(orderId) → 填充 contractId, supplierId, deptId, shopId, warehouseId, items
  }
```

### 3.4 PurchaseReturn.vue 改动（重写退货明细逻辑）

| 区域 | 改动 |
|------|------|
| 第一步 | 选合同(必填) |
| 合同change | 加载合同商品列表，展示为可勾选列表 |
| 第二步 | 勾选商品后，调 batch API 获取这些商品的可用批次 |
| 退货明细表 | 按批次展示，每行: SKU名称、批次号、来源入库单号、可退数量、退货数量(输入框)、单价、金额 |
| 数量校验 | 退货数量 change 时实时校验 ≤ remainingQty |
| 移除 | 不再需要"关联入库单"字段（批次自动关联入库单） |

**退货明细表格结构**:

```
列: [x] | SKU名称 | 批次号 | 来源入库单 | 可退数量 | 退货数量 | 含税单价 | 税率 | 含税金额
```

### 3.5 前端文件清单

| 类型 | 文件 | 说明 |
|------|------|------|
| 新增 | composables/useContractSelection.js | 合同选择公共逻辑 |
| 修改 | purchase/PurchaseOrder.vue | 合同驱动 + 收货按钮 |
| 修改 | purchase/InboundList.vue | 合同驱动 + 订单跳转接收 |
| 修改 | purchase/PurchaseReturn.vue | 合同→商品→批次退货 |
| 修改 | api/self/index.js | 新增 API 方法 |

### 3.6 新增前端 API

```javascript
// api/self/index.js 新增

// 根据合同ID获取合同商品
export function getContractItems(contractId) {
  return request({ url: `/self/purchase-contract/${contractId}/items`, method: 'get' })
}

// 根据合同获取可用退货批次
export function getAvailableBatches(contractId, skuIds) {
  return request({
    url: '/self/stock-batch/available-for-return',
    method: 'get',
    params: { contractId, skuIds: skuIds?.join(',') }
  })
}
```

## 4. 数据流图

### 4.1 采购订单 → 入库

```mermaid
graph TD
    PO[采购订单 CONFIRMED] -->|收货按钮| ROUTER[router.push /self/inbound?orderId=xxx]
    ROUTER --> IB[入库页面 onMounted]
    IB -->|route.query.orderId| API[GET /self/purchase-order/{id}]
    API -->|订单详情| FILL[填充表单]
    FILL --> FORM[contractId/supplierId/deptId/shopId/warehouseId/items]
    FORM --> SAVE[创建入库单]
    SAVE --> BACK[POST /self/inbound/create orderId=xxx]
```

### 4.2 退货批次查询链路

```mermaid
graph TD
    CT[选择合同] --> ITEMS[合同商品列表]
    ITEMS --> SELECT[勾选商品]
    SELECT --> BATCH_API[GET /self/stock-batch/available-for-return]
    BATCH_API --> SQL["stock_batch JOIN inbound JOIN inbound_item"]
    SQL --> RESULT[批次列表: batchNo, remainingQty, inboundNo, price]
    RESULT --> TABLE[退货明细表格]
```

## 5. 异常处理策略

| 场景 | 处理 |
|------|------|
| 合同未选择时尝试操作商品 | 前端禁用商品选择区域 |
| 退货数量超过批次剩余量 | 前端即时提示 + 后端 confirm 时二次校验拒绝 |
| 合同无绑定商品 | 前端提示"该合同暂无绑定商品" |
| 批次查询无结果 | 提示"该商品无可退批次" |
| 订单跳转入库时订单不存在 | 提示错误并回退到入库列表 |
| 合同已过期/已终止 | 合同下拉列表中不展示(后端过滤 status) |

## 6. 风险与注意事项

1. **self_stock_batch 表无 sku_code/sku_name**: 批次查询需 JOIN inbound_item，性能需关注。如果批次量大可考虑冗余字段。
2. **合同 deptIds/shopIds 是逗号分隔字符串**: 前端需 split 解析，再调部门/门店 API 转换为下拉选项。
3. **退货跨入库单**: 原退货逻辑只关联一个 inboundId，新逻辑一张退货单可能涉及多个入库单的批次。需确认退货表 `self_purchase_return` 的 `inbound_id` 字段是否还需要保留（建议改为非必填，退货行通过 batchNo 关联批次）。
4. **前后端校验一致**: 必填字段(合同号、采购部门、订单类型)的前端 formRules 和后端 @NotNull/@NotBlank 必须同步。

## 7. 批量导入功能

### 7.1 概述

采购订单、采购入库、采购退货三个模块均需支持 Excel 批量导入。

### 7.2 通用导入架构

```mermaid
graph LR
    UPLOAD[上传Excel] --> PARSE[EasyExcel解析]
    PARSE --> VALIDATE[数据校验]
    VALIDATE -->|校验通过| SAVE[批量保存]
    VALIDATE -->|校验失败| DOWNLOAD[下载错误报告]
```

### 7.3 导入接口设计

#### 采购订单导入

```
POST /self/purchase-order/import
```

| 项目 | 说明 |
|------|------|
| 参数 | contractId(必填，先选合同再导入), MultipartFile |
| 模板列 | SKU代码(必填), 数量(必填), 含税单价, 税率 |
| 校验 | SKU代码必须在合同商品列表中；数量>0 |
| 返回 | Result: { success: N, fail: N, errors: [{row, msg}] } |

#### 采购入库导入

```
POST /self/inbound/import
```

| 项目 | 说明 |
|------|------|
| 参数 | contractId(必填), orderId(可选), MultipartFile |
| 模板列 | SKU代码(必填), 收货数量(必填), 含税单价, 零售价, 税率 |
| 校验 | SKU代码必须在合同商品列表中；有订单时数量≤订单数量 |
| 返回 | Result: { success: N, fail: N, errors: [{row, msg}] } |

#### 采购退货导入

```
POST /self/purchase-return/import
```

| 项目 | 说明 |
|------|------|
| 参数 | contractId(必填), MultipartFile |
| 模板列 | SKU代码(必填), 批次号(必填), 退货数量(必填) |
| 校验 | SKU代码必须在合同商品列表中；批次号必须存在且属于该合同；退货数量≤批次剩余量 |
| 返回 | Result: { success: N, fail: N, errors: [{row, msg}] } |

### 7.4 导入模板下载

```
GET /self/purchase-order/import-template
GET /self/inbound/import-template
GET /self/purchase-return/import-template
```

返回对应模块的 Excel 模板文件。

### 7.5 前端交互

- 每个列表页工具栏增加"导入"按钮
- 点击弹出 el-upload 对话框，先确认已选合同（或表单中已选合同）
- 上传后显示导入结果（成功N条，失败N条，可下载错误明细）
- 参考现有系统中的导入组件模式

### 7.6 后端实现方案

使用 EasyExcel（项目中已有依赖）解析：

```java
// 通用导入结果
public class ImportResult {
    private int success;
    private int fail;
    private List<ImportError> errors;

    public static class ImportError {
        private int row;      // 行号
        private String msg;   // 错误信息
    }
}
```

每个模块一个 ImportListener 处理逐行解析和校验，最后批量插入。

### 7.7 改动文件清单

| 类型 | 文件 | 说明 |
|------|------|------|
| 新增 | SelfPurchaseOrderController | 加 importOrder + importTemplate 端点 |
| 新增 | SelfInboundController | 加 importInbound + importTemplate 端点 |
| 新增 | SelfPurchaseReturnController | 加 importReturn + importTemplate 端点 |
| 新增 | import/OrderImportListener.java | 订单导入监听器 |
| 新增 | import/InboundImportListener.java | 入库导入监听器 |
| 新增 | import/ReturnImportListener.java | 退货导入监听器 |
| 新增 | ImportResult.java | 通用导入结果VO |
| 修改 | PurchaseOrder.vue | 加导入按钮和上传对话框 |
| 修改 | InboundList.vue | 加导入按钮和上传对话框 |
| 修改 | PurchaseReturn.vue | 加导入按钮和上传对话框 |
| 修改 | api/self/index.js | 加导入相关 API |
