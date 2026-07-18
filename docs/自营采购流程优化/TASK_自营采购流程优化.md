# TASK — 自营采购流程优化原子任务

## 任务依赖图

```mermaid
graph TD
    T1[T1:后端-合同商品查询接口] --> T5[T5:前端-useContractSelection]
    T2[T2:后端-批次查询接口] --> T8[T8:前端-退货页面重写]
    T3[T3:后端-DTO校验增强] --> T6[T6:前端-采购订单改造]
    T3 --> T7[T7:前端-入库页面改造]
    T3 --> T8
    T4[T4:后端-退货批次校验] --> T8
    T5 --> T6
    T5 --> T7
    T5 --> T8
    T9[T9:后端-批量导入接口] --> T10[T10:前端-批量导入UI]
    T6 --> T10
    T7 --> T10
    T8 --> T10
```

---

## T1: 后端 — 合同商品查询接口

### 输入契约
- 前置依赖: 无
- 现有文件: `SelfPurchaseContractController`, `SelfPurchaseContractItemMapper`

### 任务内容
1. `SelfPurchaseContractItemMapper.java` 新增 `selectByContractId(Long contractId)`
2. `ISelfPurchaseContractService.java` 新增 `getItemsByContractId(Long contractId)`
3. `SelfPurchaseContractServiceImpl.java` 实现方法
4. `SelfPurchaseContractController.java` 新增端点:
   - `GET /self/purchase-contract/{contractId}/items`

### 输出契约
- 接口返回 `Result<List<SelfPurchaseContractItemVO>>`
- SQL: `SELECT * FROM self_purchase_contract_item WHERE contract_id = #{contractId} ORDER BY sort_order`

### 验收标准
- [ ] 接口可通过 Swagger/CURL 调用
- [ ] 传入合同ID返回该合同下所有商品
- [ ] 传入不存在的合同ID返回空列表

### 交付物
- 修改: SelfPurchaseContractItemMapper.java, ISelfPurchaseContractService.java, SelfPurchaseContractServiceImpl.java, SelfPurchaseContractController.java

---

## T2: 后端 — 可用批次查询接口

### 输入契约
- 前置依赖: 无
- 现有文件: `SelfStockBatchMapper`, `SelfStockBatchServiceImpl`

### 任务内容
1. 新增 `ReturnBatchVO.java`（字段: batchId, batchNo, skuId, skuCode, skuName, specValues, inboundId, inboundNo, inboundDate, remainingQty, unitCost, taxInclusivePrice, taxRate）
2. `SelfStockBatchMapper.java` 新增 `selectAvailableBatchesForReturn`（XML SQL JOIN stock_batch + inbound + inbound_item）
3. `ISelfStockBatchService.java` 新增 `getAvailableBatchesForReturn(Long contractId, List<Long> skuIds)`
4. `SelfStockBatchServiceImpl.java` 实现方法
5. 新增 `SelfStockBatchController.java` 或在 ReturnController 中加端点:
   - `GET /self/stock-batch/available-for-return?contractId=&skuIds=`

### 输出契约
- 返回 `Result<List<ReturnBatchVO>>`
- 只返回 status='ACTIVE' 且 remaining_qty > 0 的批次
- 按 sku_id, inbound_date ASC 排序

### 验收标准
- [ ] 传入合同ID + skuIds 返回可用批次
- [ ] 不传 skuIds 时返回该合同所有可用批次
- [ ] 批次数据包含来源入库单号

### 交付物
- 新增: ReturnBatchVO.java, SelfStockBatchController.java
- 修改: SelfStockBatchMapper.java, ISelfStockBatchService.java, SelfStockBatchServiceImpl.java

---

## T3: 后端 — DTO 校验增强

### 输入契约
- 前置依赖: 无
- 现有文件: 三个 DTO + SelfPurchaseReturnItemDTO

### 任务内容
为以下 DTO 添加 `@NotNull`/`@NotBlank` 校验注解:

**SelfPurchaseOrderDTO**:
- `contractId` → `@NotNull(message = "请选择合同")`
- `contractNo` → `@NotBlank(message = "合同号不能为空")`
- `deptId` → `@NotNull(message = "请选择采购部门")`
- `orderType` → `@NotBlank(message = "请选择订单类型")`

**SelfInboundDTO**:
- `contractId` → `@NotNull(message = "请选择合同")`
- `contractNo` → `@NotBlank(message = "合同号不能为空")`
- `deptId` → `@NotNull(message = "请选择采购部门")`

**SelfPurchaseReturnDTO**:
- `contractId` → `@NotNull(message = "请选择合同")`
- `returnReason` → `@NotBlank(message = "请输入退货原因")`

**SelfPurchaseReturnItemDTO**:
- `batchNo` → `@NotBlank(message = "批次号不能为空")`
- `qty` → `@NotNull(message = "退货数量不能为空")`

### 输出契约
- Controller 已有 `@Valid` 注解的端点自动触发校验
- 缺少必填字段时返回 400 + 具体字段错误信息

### 验收标准
- [ ] 不传合同ID时接口返回明确错误提示
- [ ] 不传采购部门时接口返回明确错误提示
- [ ] 所有校验信息对用户友好

### 交付物
- 修改: SelfPurchaseOrderDTO.java, SelfInboundDTO.java, SelfPurchaseReturnDTO.java, SelfPurchaseReturnItemDTO.java

---

## T4: 后端 — 退货确认增加批次校验

### 输入契约
- 前置依赖: T2（批次查询接口）
- 现有文件: `SelfPurchaseReturnServiceImpl`

### 任务内容
1. `confirmReturn()` 方法中，在 `decreaseStock()` 之前增加批次校验:
   - 查询每个退货行对应的 `SelfStockBatch`
   - 校验批次存在且 `remainingQty >= item.qty`
   - 不满足则抛出 `RuntimeException("批次xxx可退数量不足，可退:xxx，申请:xxx")`
2. `self_purchase_return` 表的 `inbound_id` 字段改为非必填（退货行通过 batchNo 关联多个入库单）

### 输出契约
- 退货数量超过批次剩余量时拒绝确认
- 错误信息包含批次号和具体数量差异

### 验收标准
- [ ] 正常数量退货确认成功
- [ ] 超量退货被拒绝并返回明确错误
- [ ] 批次不存在时被拒绝

### 交付物
- 修改: SelfPurchaseReturnServiceImpl.java

---

## T5: 前端 — useContractSelection 公共逻辑

### 输入契约
- 前置依赖: T1（合同商品查询接口）
- 现有文件: 无（新建）

### 任务内容
创建 `frontend/src/views/self/composables/useContractSelection.js`:

```javascript
export function useContractSelection() {
  // 合同列表 (只加载已生效的合同)
  const contractOptions = ref([])
  const loadContracts = async () => { ... }

  // 合同详情 & 自动带出
  const selectedContract = ref(null)
  const contractItems = ref([])       // 合同商品
  const supplierLocked = ref({})      // { id, name } 锁定
  const deptOptions = ref([])         // 部门下拉(可改)
  const shopOptions = ref([])         // 门店下拉(可改)

  const onContractChange = async (contractId) => {
    // 1. 调 getPurchaseContractDetail(contractId)
    // 2. 设置 supplierLocked = { id, name } (disabled)
    // 3. 解析 deptIds → 调部门API转下拉选项
    // 4. 解析 shopIds → 调门店API转下拉选项
    // 5. 调 getContractItems(contractId) → contractItems
  }

  // 根据门店筛选库位
  const warehouseOptions = ref([])
  const loadWarehousesByShop = (shopId) => { ... }

  return { contractOptions, loadContracts, selectedContract, contractItems,
           supplierLocked, deptOptions, shopOptions, warehouseOptions,
           onContractChange, loadWarehousesByShop }
}
```

### 输出契约
- 导出可复用的 composable 函数
- 合同选择后自动填充供应商/部门/门店/商品
- 供应商字段返回 disabled 状态

### 验收标准
- [ ] 合同列表正确加载（只显示已生效合同）
- [ ] 选合同后供应商自动填充且锁定
- [ ] 多部门/门店正确解析为下拉选项
- [ ] 合同商品列表正确加载

### 交付物
- 新增: composables/useContractSelection.js

---

## T6: 前端 — 采购订单页面改造

### 输入契约
- 前置依赖: T3(DTO校验), T5(useContractSelection)
- 现有文件: `PurchaseOrder.vue`

### 任务内容
1. 引入 `useContractSelection`
2. 表单字段顺序调整: 合同号 → 供应商(disabled) → 采购部门(必填,可改) → 门店 → 库位(可改) → 订单类型(必填)
3. 合同change事件调用 `onContractChange()`
4. `formRules` 增加: contractId, deptId, orderType 必填
5. 商品选择改为从 `contractItems` 中选择（改 ProductSelectDialog 或新增 ContractProductSelectDialog）
6. 列表操作列: CONFIRMED 状态增加"收货"按钮
7. 收货按钮: `router.push({ path: '/self/inbound', query: { orderId: row.id } })`

### 输出契约
- 表单第一字段为合同选择，必填
- 选合同后供应商锁定，部门/门店可改
- 商品只能选合同绑定商品
- CONFIRMED 状态有收货按钮可跳转

### 验收标准
- [ ] 不选合同无法保存
- [ ] 选合同后供应商自动填充且不可改
- [ ] 部门可从合同带出的选项中切换
- [ ] 商品选择只展示合同商品
- [ ] 收货按钮正确跳转到入库页面

### 交付物
- 修改: PurchaseOrder.vue
- 可能修改: ProductSelectDialog.vue 或 新增 ContractProductSelectDialog.vue

---

## T7: 前端 — 入库页面改造

### 输入契约
- 前置依赖: T3(DTO校验), T5(useContractSelection)
- 现有文件: `InboundList.vue`

### 任务内容
1. 引入 `useContractSelection`
2. 合同号字段移到第一位，改为必填
3. 合同change事件调用 `onContractChange()`
4. 表单字段顺序: 合同号 → 供应商(disabled) → 采购部门(必填,可改) → 门店 → 库位(可改) → 订单类型(必填) → 入库日期
5. 路由参数处理: `onMounted` 检查 `route.query.orderId`，有值则自动加载订单详情填充表单
6. 保留"采购订单号"关联字段，选合同后可过滤该合同下的订单
7. 商品选择改为从 `contractItems` 中选择

### 输出契约
- 合同号为第一个必填字段
- 支持三种入口（订单跳转/选订单/直接入库）
- 从订单跳转时自动带入信息

### 验收标准
- [ ] 合同必填校验生效
- [ ] 从订单跳转时自动带入合同、供应商、部门、门店、库位、商品
- [ ] 直接入库时手动选合同后可正常录入商品
- [ ] 选订单关联时自动带出订单信息

### 交付物
- 修改: InboundList.vue

---

## T8: 前端 — 退货页面重写

### 输入契约
- 前置依赖: T2(批次接口), T3(DTO校验), T4(批次校验), T5(useContractSelection)
- 现有文件: `PurchaseReturn.vue`

### 任务内容
1. 引入 `useContractSelection`
2. 移除"关联入库单"字段，改为"合同号"(必填,第一字段)
3. 合同change: 加载合同商品列表，展示为可勾选列表（checkbox表格）
4. 勾选商品后: 调 `getAvailableBatches(contractId, selectedSkuIds)` 获取批次
5. 退货明细表重写为批次维度:
   - 每行: SKU名称 | 批次号 | 来源入库单号 | 可退数量 | 退货数量(输入) | 含税单价 | 税率 | 含税金额
6. 数量校验: `change` 时实时校验 `qty ≤ remainingQty`，超出变红提示
7. 保存时只提交 `qty > 0` 的行

### 输出契约
- 选合同 → 选商品 → 展示批次 → 填数量 → 保存
- 退货数量校验不超过批次剩余量
- 可跨入库单选择批次

### 验收标准
- [ ] 不选合同无法操作商品
- [ ] 选合同后展示该合同绑定商品
- [ ] 勾选商品后正确展示可用批次
- [ ] 超量退货前端即时提示
- [ ] 保存后后端校验也生效

### 交付物
- 修改: PurchaseReturn.vue

---

## T9: 后端 — 批量导入接口

### 输入契约
- 前置依赖: T1(合同商品接口), T3(DTO校验)
- 现有依赖: EasyExcel 已在 pom.xml 中

### 任务内容

1. 新增 `ImportResult.java`（通用导入结果: success, fail, errors[{row, msg}]）
2. 采购订单导入:
   - `POST /self/purchase-order/import` — 参数: contractId + MultipartFile
   - `GET /self/purchase-order/import-template` — 下载模板
   - 新增 `OrderImportListener.java`（EasyExcel ReadListener）
   - 校验: SKU必须在合同商品中，数量>0
3. 入库导入:
   - `POST /self/inbound/import` — 参数: contractId + orderId(可选) + MultipartFile
   - `GET /self/inbound/import-template`
   - 新增 `InboundImportListener.java`
   - 校验: SKU在合同商品中，有订单时数量≤订单数量
4. 退货导入:
   - `POST /self/purchase-return/import` — 参数: contractId + MultipartFile
   - `GET /self/purchase-return/import-template`
   - 新增 `ReturnImportListener.java`
   - 校验: SKU在合同商品中，批次存在且属于该合同，数量≤批次剩余量

### 输出契约
- 上传Excel返回导入结果（成功/失败条数，错误明细）
- 模板下载返回标准Excel文件

### 验收标准
- [ ] 三个模块的导入接口可正常调用
- [ ] 模板下载正确
- [ ] 错误数据被拦截并返回具体行号和原因
- [ ] 合法数据正确入库

### 交付物
- 新增: ImportResult.java, OrderImportListener.java, InboundImportListener.java, ReturnImportListener.java
- 修改: SelfPurchaseOrderController.java, SelfInboundController.java, SelfPurchaseReturnController.java

---

## T10: 前端 — 批量导入 UI

### 输入契约
- 前置依赖: T6(订单改造), T7(入库改造), T8(退货改造), T9(导入接口)
- 参考现有: `frontend/src/views/system/users/components/ImportDialog.vue`

### 任务内容
1. 创建通用导入对话框组件 `ImportExcelDialog.vue`（或复用已有模式）:
   - el-upload 拖拽上传
   - 下载模板按钮
   - 导入结果展示（成功N条/失败N条）
   - 失败明细可下载
2. 三个页面工具栏增加"导入"按钮:
   - PurchaseOrder.vue: 导入前需确认已选合同
   - InboundList.vue: 导入前需确认已选合同
   - PurchaseReturn.vue: 导入前需确认已选合同
3. `api/self/index.js` 增加导入相关 API

### 输出契约
- 每个列表页有导入按钮和上传对话框
- 导入流程: 选合同 → 点导入 → 上传 → 查看结果

### 验收标准
- [ ] 导入按钮可见
- [ ] 上传Excel后正确调用后端接口
- [ ] 导入结果（成功/失败）正确展示
- [ ] 失败明细可查看/下载

### 交付物
- 新增: components/ImportExcelDialog.vue（或复用现有）
- 修改: PurchaseOrder.vue, InboundList.vue, PurchaseReturn.vue, api/self/index.js

---

## 执行顺序建议

```
Phase 1 (后端基础，可并行):
  T1 合同商品查询 + T2 批次查询 + T3 DTO校验

Phase 2 (后端增强):
  T4 退货批次校验

Phase 3 (前端基础):
  T5 useContractSelection

Phase 4 (前端页面，T5完成后可并行):
  T6 采购订单 + T7 入库页面（并行）
  T8 退货页面（依赖T2+T4）

Phase 5 (批量导入):
  T9 后端导入接口
  T10 前端导入UI
```
