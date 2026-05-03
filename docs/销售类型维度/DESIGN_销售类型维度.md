# 销售类型维度 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为销售上报增加销售类型维度（堂食/外卖/团购等），统一小程序和后台简易录入体验，补齐小程序缺失的功能项。

**Architecture:** 在 `merchant_sales_item` 表加 `sales_type` 字段，拆除 `merchant_sales_report` 的日期唯一约束。简易模式和详细模式都通过 item 行携带 `salesType`，后端统一处理。前端简易模式改为按行录入（销售类型+数量+金额），详细模式商品行加销售类型列。小程序补齐终端号、支付方式、小票上传。

**Tech Stack:** Java 8 + Spring Boot + MyBatis-Plus | Vue 3 + Element Plus | uni-app (Vue 3)

---

## File Structure

### 数据库变更
- Create: `backend/sql/31_sales_type_dimension.sql` — DDL: 加字段、拆约束、加字典

### 后端 - Entity / DTO
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java:22-95` — 加 `salesType` 字段
- Modify: `backend/src/main/java/com/mallmanagesystem/dto/SalesItemDTO.java` — 加 `salesType` 字段

### 后端 - Service
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/SalesReportServiceImpl.java`
  - submitReportV2() (lines 809-1051): 简易模式按行生成 item（携带 salesType）；移除重复校验
  - updateReportV2() (lines 1055-1195): 同上
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/MobileSalesReportController.java` (lines 85-153)
  - 移除按日重复校验
  - 支持 items + payments + attachments
  - 自动生成 transactionNo 和 terminalNo

### 后端 - Mapper XML
- Modify: `backend/src/main/resources/mapper/MerchantSalesReportMapper.xml` — 查询结果映射增加 sales_type

### 前端 - 后台管理
- Modify: `frontend/src/views/operation/sales/index.vue`
  - 简易模式：总额输入 → 按行录入（销售类型+数量+金额）
  - 详细模式：商品明细表增加销售类型列
  - 列表：增加销售类型筛选

### 小程序
- Modify: `miniprogram/src/pagesOperation/sales/form.vue` — 完整重写：按行录入+终端号+支付方式+小票上传
- Modify: `miniprogram/src/pagesOperation/api/salesReport.js` — 接口字段对齐

---

### Task 1: 数据库 DDL

**Files:**
- Create: `backend/sql/31_sales_type_dimension.sql`

- [ ] **Step 1: 编写 SQL 脚本**

```sql
-- 1. merchant_sales_item 加销售类型
ALTER TABLE merchant_sales_item
  ADD COLUMN sales_type VARCHAR(20) NOT NULL DEFAULT 'OTHER' COMMENT '销售类型: DINE_IN/TAKEOUT/GROUP_BUY/DELIVERY/ONLINE/OFFLINE/OTHER';

-- 2. 拆除旧唯一约束
ALTER TABLE merchant_sales_report DROP INDEX uk_merchant_period;

-- 3. 新增字典类型
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_time)
VALUES ('销售类型', 'sales_type', 1, NOW());

-- 4. 新增字典数据
INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, dict_sort, status, create_time) VALUES
('sales_type', '堂食', 'DINE_IN', 1, 1, NOW()),
('sales_type', '外卖', 'TAKEOUT', 2, 1, NOW()),
('sales_type', '团购', 'GROUP_BUY', 3, 1, NOW()),
('sales_type', '配送', 'DELIVERY', 4, 1, NOW()),
('sales_type', '线上电商', 'ONLINE', 5, 1, NOW()),
('sales_type', '线下门店', 'OFFLINE', 6, 1, NOW()),
('sales_type', '其他', 'OTHER', 7, 1, NOW());
```

- [ ] **Step 2: 执行 SQL**

使用 mysql-query skill 执行上述 SQL。

- [ ] **Step 3: Commit**

```bash
git add backend/sql/31_sales_type_dimension.sql
git commit -m "feat: add sales_type dimension - DDL and dict data"
```

---

### Task 2: 后端 Entity + DTO 加 salesType

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/dto/SalesItemDTO.java`

- [ ] **Step 1: MerchantSalesItem 加字段**

在 `MerchantSalesItem.java` 的 `rowNo` 字段之后、`createBy` 之前插入：

```java
/** 销售类型: DINE_IN/TAKEOUT/GROUP_BUY/DELIVERY/ONLINE/OFFLINE/OTHER */
@TableField("sales_type")
private String salesType;
```

- [ ] **Step 2: SalesItemDTO 加字段**

在 `SalesItemDTO.java` 中添加：

```java
/** 销售类型 */
private String salesType;
```

- [ ] **Step 3: 编译验证**

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q
```

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/entity/MerchantSalesItem.java backend/src/main/java/com/mallmanagesystem/dto/SalesItemDTO.java
git commit -m "feat: add salesType field to MerchantSalesItem entity and SalesItemDTO"
```

---

### Task 3: 后端 Service 层 - 移除重复校验 + 简易模式按行生成 item

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/SalesReportServiceImpl.java`

- [ ] **Step 1: 移除 submitReport() 中的按月重复校验**

找到 lines 116-124 的重复校验代码：

```java
// 校验同一商户同一月份不能有 PENDING 或 APPROVED 状态的记录
long existCount = this.count(new LambdaQueryWrapper<MerchantSalesReport>()
        .eq(MerchantSalesReport::getMerchantId, report.getMerchantId())
        .eq(MerchantSalesReport::getReportMonth, report.getReportMonth())
        .in(MerchantSalesReport::getStatus, "PENDING", "APPROVED")
        .eq(MerchantSalesReport::getDeleted, 0));
if (existCount > 0) {
    throw BusinessException.badRequest("该商户本月已存在待审核或已通过的上报记录");
}
```

**整段删除。** 理由：允许同商户同日/同月多次提报。

- [ ] **Step 2: 修改 submitReportV2() 简易模式 — 按行生成 item**

在 submitReportV2() 中，找到简易模式保存 item 的部分（约 lines 918-951），将原来的"自动生成1行item"逻辑改为：

**判断标准变更：** `simpleMode` 不再是 `dto.getItems() == null || dto.getItems().isEmpty()`，而是检查 DTO 中的 items 是否携带了 `salesType`。但为兼容性，保留 simpleMode 判断逻辑不变，**改为前端简易模式也传 items 数组**（每行含 salesType + quantity + unitPrice）。

因此 submitReportV2() 的核心变更是：

1. 简易模式的 item 生成循环中，从 `SalesItemDTO` 读取 `salesType` 写入 `MerchantSalesItem.salesType`
2. 详细模式的 item 保存循环中，同样从 `SalesItemDTO` 读取 `salesType`

在 item 保存的位置，每个 item 设置 `setSalesType(itemDto.getSalesType() != null ? itemDto.getSalesType() : "OTHER")`：

```java
// 在构建 MerchantSalesItem 的地方，加入 salesType
MerchantSalesItem salesItem = new MerchantSalesItem();
salesItem.setReportId(reportId);
salesItem.setSalesType(itemDto.getSalesType() != null ? itemDto.getSalesType() : "OTHER");
// ... 其余字段不变
```

需要在两处修改：
- submitReportV2() 中简易模式生成 item 处
- submitReportV2() 中详细模式保存 items 循环处

- [ ] **Step 3: 修改 updateReportV2() 同理**

在 updateReportV2() 的 item 重插逻辑中，同样加入 `salesType` 的设置。

- [ ] **Step 4: 编译验证**

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q
```

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/impl/SalesReportServiceImpl.java
git commit -m "feat: service layer - remove duplicate check, pass salesType through items"
```

---

### Task 4: 后端 MobileSalesReportController 改造

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/controller/MobileSalesReportController.java`

- [ ] **Step 1: 移除按日重复校验**

删除 lines 106-113 的重复校验：

```java
// 删除这段
long existCount = salesReportService.count(new LambdaQueryWrapper<MerchantSalesReport>()
        .eq(MerchantSalesReport::getMerchantId, merchantId)
        .eq(MerchantSalesReport::getReportDate, reportDate)
        .in(MerchantSalesReport::getStatus, Arrays.asList("PENDING", "APPROVED"))
        .eq(MerchantSalesReport::getDeleted, 0));
if (existCount > 0) {
    return Result.error("该日期已提交销售数据");
}
```

- [ ] **Step 2: 改造 submit 方法支持 items + payments + attachments**

将当前的 `Map<String, Object> body` 直接构建 report 的简单逻辑，改为构建 `SalesReportSubmitDTO` 然后调用 `submitReportV2()`：

```java
@PostMapping("/submit")
public Result<Void> submit(@RequestBody Map<String, Object> body) {
    try {
        Long userId = SecurityUtils.getCurrentUserId();
        Long merchantId = merchantAccountService.getMerchantIdByUserId(userId);
        if (merchantId == null) {
            return Result.error("未关联商户，无法提交销售数据");
        }

        String reportDate = (String) body.get("reportDate");
        if (reportDate == null || reportDate.isEmpty()) {
            return Result.error("上报日期不能为空");
        }

        // 查找商户的活跃合同
        List<MerchantContract> contracts = merchantContractService.getActiveContractsByMerchantId(merchantId);
        if (contracts.isEmpty()) {
            return Result.error("未找到生效中的合同");
        }
        // 支持合同选择
        Long selectedContractId = body.get("contractId") != null ?
                new Long(body.get("contractId").toString()) : null;
        MerchantContract contract = null;
        if (selectedContractId != null) {
            for (MerchantContract c : contracts) {
              if (c.getId().equals(selectedContractId)) { contract = c; break; }
            }
        }
        if (contract == null) {
            contract = contracts.get(0);
        }

        // 构建 DTO
        SalesReportSubmitDTO dto = new SalesReportSubmitDTO();
        dto.setContractId(contract.getId());
        dto.setMerchantId(merchantId);
        dto.setShopId(contract.getAssetId());
        dto.setBusinessType("RENTAL");
        dto.setSource("MANUAL");
        dto.setPeriodType("DAILY");
        dto.setReportDate(reportDate);
        dto.setReportMonth(reportDate.substring(0, 7));
        dto.setReportType("MERCHANT_SELF");

        // 终端号自动生成
        String terminalNo = "999" + String.valueOf(System.currentTimeMillis()).substring(7);
        dto.setTerminalNo(terminalNo);

        // 解析 items
        List<Map<String, Object>> itemsRaw = (List<Map<String, Object>>) body.get("items");
        if (itemsRaw != null && !itemsRaw.isEmpty()) {
            List<SalesItemDTO> items = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            int totalQty = 0;
            for (int i = 0; i < itemsRaw.size(); i++) {
                Map<String, Object> itemMap = itemsRaw.get(i);
                SalesItemDTO item = new SalesItemDTO();
                item.setSalesType((String) itemMap.get("salesType"));
                Object qtyObj = itemMap.get("quantity");
                int qty = (qtyObj != null) ? new BigDecimal(qtyObj.toString()).intValue() : 1;
                item.setQuantity(qty);
                Object amountObj = itemMap.get("amount");
                BigDecimal amount = (amountObj != null) ? new BigDecimal(amountObj.toString()) : BigDecimal.ZERO;
                item.setUnitPrice(qty > 0 ? amount.divide(BigDecimal.valueOf(qty), 2, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO);
                item.setDiscountRate(BigDecimal.valueOf(100));
                item.setDiscountAmount(BigDecimal.ZERO);
                item.setProductName(buildProductName(item.getSalesType()));
                totalAmount = totalAmount.add(amount);
                totalQty += qty;
                items.add(item);
            }
            dto.setItems(items);
            dto.setTotalAmount(totalAmount);
        } else {
            // 兼容：如果没有 items，降级为旧的总额模式
            Object salesAmountObj = body.get("salesAmount");
            BigDecimal salesAmount = (salesAmountObj != null) ? new BigDecimal(salesAmountObj.toString()) : BigDecimal.ZERO;
            dto.setTotalAmount(salesAmount);
        }

        // 解析 payments
        List<Map<String, Object>> paymentsRaw = (List<Map<String, Object>>) body.get("payments");
        if (paymentsRaw != null && !paymentsRaw.isEmpty()) {
            List<SalesPaymentDTO> payments = new ArrayList<>();
            for (Map<String, Object> pMap : paymentsRaw) {
                SalesPaymentDTO p = new SalesPaymentDTO();
                p.setPaymentMethodCode((String) pMap.get("paymentMethodCode"));
                Object amtObj = pMap.get("amount");
                p.setAmount(amtObj != null ? new BigDecimal(amtObj.toString()) : BigDecimal.ZERO);
                payments.add(p);
            }
            dto.setPayments(payments);
        }

        // 可选字段
        dto.setRemark((String) body.get("remark"));
        Object attachments = body.get("attachments");
        if (attachments != null) {
            dto.setAttachments(attachments.toString());
        }

        salesReportService.submitReportV2(dto, SecurityUtils.getCurrentUsername());
        return Result.success();
    } catch (BusinessException e) {
        return Result.error(e.getMessage());
    } catch (Exception e) {
        log.error("提交销售数据失败", e);
        return Result.error(e.getMessage());
    }
}

/** 根据销售类型生成商品名 */
private String buildProductName(String salesType) {
    if (salesType == null) return "当日销售";
    switch (salesType) {
        case "DINE_IN": return "堂食销售";
        case "TAKEOUT": return "外卖销售";
        case "GROUP_BUY": return "团购销售";
        case "DELIVERY": return "配送销售";
        case "ONLINE": return "线上销售";
        case "OFFLINE": return "线下销售";
        default: return "其他销售";
    }
}
```

**注意：** 需要在文件头部补充 import：
```java
import com.mallmanagesystem.dto.SalesReportSubmitDTO;
import com.mallmanagesystem.dto.SalesItemDTO;
import com.mallmanagesystem.dto.SalesPaymentDTO;
import java.util.ArrayList;
```

- [ ] **Step 3: 编译验证**

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && mvn compile -q
```

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/controller/MobileSalesReportController.java
git commit -m "feat: mobile submit supports items/payments/attachments, remove daily duplicate check"
```

---

### Task 5: Mapper XML 更新

**Files:**
- Modify: `backend/src/main/resources/mapper/MerchantSalesReportMapper.xml`

- [ ] **Step 1: 在查询结果中映射 sales_type**

在 `MerchantSalesReportMapper.xml` 的 `selectReportDetail` 查询中，找到 item 子查询部分，确保 `sales_type` 被选出。由于使用 `SELECT *`，字段会自动映射，但需要确认 `MerchantSalesItem` 实体中的 `salesType` 字段能正确映射到 `sales_type` 列（MyBatis-Plus 的驼峰转下划线自动处理）。

验证：当前 XML 中 item 查询是 `SELECT * FROM merchant_sales_item WHERE report_id = #{reportId}`，`SELECT *` 会包含新加的 `sales_type`，MyBatis 驼峰映射自动处理，**无需修改 XML**。

- [ ] **Step 2: 验证无需改动，直接继续**

---

### Task 6: 后台管理端 - 简易模式按行录入

**Files:**
- Modify: `frontend/src/views/operation/sales/index.vue`

- [ ] **Step 1: 修改 initFormData 和 createEmptyItem**

在 `createEmptyItem` 函数中增加 `salesType` 字段：

```javascript
function createEmptyItem(rowNo) {
  return {
    productId: null, skuId: null, productName: '', skuCode: '',
    salesType: null,  // 新增
    unitPrice: 0, quantity: 1, discountRate: 100,
    discountAmount: 0, subtotal: 0, rowNo: rowNo || 1
  }
}
```

- [ ] **Step 2: 简易模式模板改造**

将简易模式中的单个金额输入（lines 243-245）替换为按行录入表格：

```vue
<!-- 简易模式：按行录入（销售类型+数量+金额） -->
<template v-if="formMode === 'simple'">
  <el-divider content-position="left">销售明细</el-divider>
  <el-table :data="form.items" border size="small" style="margin-bottom: 12px;">
    <el-table-column label="销售类型" min-width="140">
      <template #default="{ row }">
        <el-select v-model="row.salesType" placeholder="请选择" style="width: 100%;">
          <el-option v-for="d in salesTypeOptions" :key="d.value" :label="d.label" :value="d.value"
            :disabled="form.items.some(r => r !== row && r.salesType === d.value)" />
        </el-select>
      </template>
    </el-table-column>
    <el-table-column label="数量" width="120">
      <template #default="{ row }">
        <el-input-number v-model="row.quantity" :min="1" size="small" controls-position="right" style="width: 100%;"
          @change="calcSimpleItemSubtotal(row)" />
      </template>
    </el-table-column>
    <el-table-column label="金额" min-width="160">
      <template #default="{ row }">
        <el-input-number v-model="row.subtotal" :precision="2" :min="0" size="small" style="width: 100%;"
          controls-position="right" @change="calcSimpleItemSubtotal(row)" />
      </template>
    </el-table-column>
    <el-table-column label="单价" width="100" align="right">
      <template #default="{ row }">
        <span>{{ formatAmount(row.quantity > 0 ? row.subtotal / row.quantity : 0) }}</span>
      </template>
    </el-table-column>
    <el-table-column width="50" align="center">
      <template #default="{ $index }">
        <el-button link type="danger" size="small" @click="removeItemRow($index)" :disabled="form.items.length <= 1">
          <Icon name="Trash2" :size="14" />
        </el-button>
      </template>
    </el-table-column>
  </el-table>
  <div class="item-summary">
    <el-button type="primary" plain size="small" @click="addSimpleItemRow">
      <Plus :size="14" style="margin-right: 4px;" />添加一行
    </el-button>
    <span class="item-summary-amounts">
      合计: <b>{{ formatAmount(simpleItemsTotal) }}</b>
    </span>
  </div>
</template>
```

- [ ] **Step 3: 添加 computed 和方法**

```javascript
// 销售类型选项（从字典加载或硬编码）
const salesTypeOptions = ref([
  { label: '堂食', value: 'DINE_IN' },
  { label: '外卖', value: 'TAKEOUT' },
  { label: '团购', value: 'GROUP_BUY' },
  { label: '配送', value: 'DELIVERY' },
  { label: '线上电商', value: 'ONLINE' },
  { label: '线下门店', value: 'OFFLINE' },
  { label: '其他', value: 'OTHER' }
])

// 简易模式合计
const simpleItemsTotal = computed(() => {
  return (form.value.items || []).reduce((sum, row) => sum + (row.subtotal || 0), 0)
})

// 简易模式行金额变化时自动计算单价
function calcSimpleItemSubtotal(row) {
  if (row.quantity > 0 && row.subtotal > 0) {
    row.unitPrice = Math.round(row.subtotal / row.quantity * 100) / 100
  }
}

// 简易模式添加行
function addSimpleItemRow() {
  form.value.items.push(createEmptyItem(form.value.items.length + 1))
}
```

- [ ] **Step 4: 修改 submitForm 简易模式的提交数据构建**

将简易模式提交时的 `totalAmount: form.value.salesAmount` 改为从 items 行汇总：

```javascript
if (formMode.value === 'simple') {
  // 从 items 行构建提交数据
  submitData.totalAmount = simpleItemsTotal.value
  submitData.reportMonth = form.value.periodType === 'DAILY' && form.value.reportDate ? form.value.reportDate.substring(0, 7) : form.value.reportDate
  submitData.reportDate = form.value.periodType === 'DAILY' ? form.value.reportDate : null

  // 构建 items（每行含 salesType、quantity、unitPrice）
  submitData.items = form.value.items.filter(r => r.salesType && r.subtotal > 0).map((row, i) => ({
    salesType: row.salesType,
    productName: getSalesTypeName(row.salesType),
    unitPrice: row.quantity > 0 ? Math.round(row.subtotal / row.quantity * 100) / 100 : 0,
    quantity: row.quantity,
    discountRate: 100,
    discountAmount: 0,
    subtotal: row.subtotal,
    rowNo: i + 1
  }))
  // ... payments 逻辑不变
}
```

增加辅助方法：

```javascript
function getSalesTypeName(code) {
  const opt = salesTypeOptions.value.find(d => d.value === code)
  return opt ? opt.label : '其他'
}
```

- [ ] **Step 5: 列表页增加销售类型筛选**

在搜索条件区域增加销售类型下拉（可选）。

- [ ] **Step 6: 验证**

启动前端 dev server，在浏览器中测试简易模式按行录入流程。

- [ ] **Step 7: Commit**

```bash
git add frontend/src/views/operation/sales/index.vue
git commit -m "feat: frontend simple mode - row-based entry with sales type"
```

---

### Task 7: 后台管理端 - 详细模式加销售类型列

**Files:**
- Modify: `frontend/src/views/operation/sales/index.vue`

- [ ] **Step 1: 在详细模式商品明细表中增加销售类型列**

在商品名列之前插入销售类型列：

```vue
<el-table-column label="销售类型" width="140">
  <template #default="{ row }">
    <el-select v-model="row.salesType" placeholder="请选择" size="small" style="width: 100%;">
      <el-option v-for="d in salesTypeOptions" :key="d.value" :label="d.label" :value="d.value" />
    </el-select>
  </template>
</el-table-column>
```

- [ ] **Step 2: 提交时传递 salesType**

详细模式的 submitData.items 构建中增加 `salesType`：

```javascript
submitData.items = form.value.items.map((row, i) => ({
  salesType: row.salesType || 'OTHER',  // 新增
  productId: row.productId, skuId: row.skuId,
  // ... 其余不变
}))
```

- [ ] **Step 3: 查看模式增加销售类型展示**

在查看模式的 item 表格中增加销售类型列：

```vue
<el-table-column label="销售类型" width="100" align="center">
  <template #default="{ row }">
    <el-tag size="small">{{ getSalesTypeName(row.salesType) }}</el-tag>
  </template>
</el-table-column>
```

- [ ] **Step 4: 编辑回填时恢复 salesType**

在 `handleEdit` 方法中，items 的映射增加 `salesType`：

```javascript
items: hasItems ? resData.items.map((item, i) => ({ ...item, salesType: item.salesType || 'OTHER', rowNo: i + 1 })) : [createEmptyItem(1)],
```

- [ ] **Step 5: 验证并 Commit**

```bash
git add frontend/src/views/operation/sales/index.vue
git commit -m "feat: frontend detail mode - add sales type column to item table"
```

---

### Task 8: 小程序 - 销售录入页完整改造

**Files:**
- Modify: `miniprogram/src/pagesOperation/sales/form.vue`
- Modify: `miniprogram/src/pagesOperation/api/salesReport.js`

- [ ] **Step 1: API 层补充接口字段**

确认 `miniprogram/src/pagesOperation/api/salesReport.js` 的 `submitSalesReport` 方法能传递 items/payments/attachments 字段（当前只有 reportDate/salesAmount/remark/merchantId/contractId）。

需要扩展提交接口，增加 `items`、`payments`、`attachments` 字段支持。

- [ ] **Step 2: 重写 form.vue 模板**

完整重写小程序提报页，包含以下区域：

```
┌──────────────────────────────────────┐
│  商户（自动/下拉）                     │
│  合同（自动/下拉）                     │
│  日期                                 │
├──────────────────────────────────────┤
│  销售明细（按行）                      │
│  ┌──────┬──────┬──────┬────────┐     │
│  │ 类型  │ 数量  │ 金额  │        │     │
│  ├──────┼──────┼──────┼────────┤     │
│  │ 堂食  │  50  │10000 │  删除  │     │
│  └──────┴──────┴──────┴────────┘     │
│  ＋ 添加一行                           │
│  合计：10,000                         │
├──────────────────────────────────────┤
│  支付方式                              │
│  微信支付: [____]                      │
│  支付宝:   [____]                      │
│  现金:     [____]                      │
├──────────────────────────────────────┤
│  小票上传                              │
│  [+] [img] [img]  最多5张             │
├──────────────────────────────────────┤
│  备注：（选填）                        │
│                  [ 提 交 ]            │
└──────────────────────────────────────┘
```

核心实现要点：

1. **销售类型选项**：使用 `uni.showActionSheet` 选择，已选类型不可重复
2. **按行数据**：`items` 数组，每行 `{ salesType, quantity, amount }`
3. **支付方式**：从后端 `GET /operation/sales-report/payment-methods` 加载，每行一个金额输入
4. **小票上传**：使用 `uni.chooseImage` + `uni.uploadFile` 上传到 `/api/file/upload`
5. **终端号**：自动生成，界面上可修改
6. **合同选择**：保留现有逻辑（单合同自动，多合同 ActionSheet 选择）

- [ ] **Step 3: 修改提交数据结构**

```javascript
var submitData = {
  reportDate: form.reportDate,
  terminalNo: form.terminalNo,
  remark: form.remark,
  contractId: form.contractId || undefined,
  merchantId: form.merchantId || undefined,
  items: form.items.filter(function(r) { return r.salesType && r.amount > 0 }).map(function(r) {
    return {
      salesType: r.salesType,
      quantity: r.quantity,
      amount: r.amount
    }
  }),
  payments: form.payments.filter(function(p) { return p.amount > 0 }).map(function(p) {
    return {
      paymentMethodCode: p.code,
      amount: p.amount
    }
  }),
  attachments: form.attachments.length > 0 ? JSON.stringify(form.attachments) : undefined
}
```

- [ ] **Step 4: 验证并 Commit**

```bash
git add miniprogram/src/pagesOperation/sales/form.vue miniprogram/src/pagesOperation/api/salesReport.js
git commit -m "feat: miniprogram sales form - row-based entry, payment, receipt upload"
```

---

### Task 9: 后端编译 + 服务启动验证

**Files:** 无新增

- [ ] **Step 1: 全量编译**

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && cd backend && rm -rf target && mvn compile -q
```

- [ ] **Step 2: 启动服务**

```bash
cd backend && nohup mvn spring-boot:run -q > logs/startup.log 2>&1 &
```

- [ ] **Step 3: 验证后端接口**

```bash
# 测试获取销售类型字典
curl -s http://localhost:9092/api/system/dict/data/type/sales_type | head -200

# 测试提交（需要token）
```

---

### Task 10: 端到端验证

- [ ] **Step 1: 后台管理端测试**

打开 http://localhost:5001/operation/sales，测试：
1. 简易模式：按行录入（选类型+填数量+填金额）→ 提交 → 列表查看
2. 详细模式：选商品+选销售类型 → 提交 → 列表查看
3. 同商户同日提交两次 → 应该都成功
4. 查看详情 → 确认每行带销售类型

- [ ] **Step 2: 小程序端测试**

编译小程序 `cd miniprogram && npx uni build -p mp-weixin`，在微信开发者工具中测试：
1. 按行录入（选类型+填数量+填金额）
2. 支付方式填写
3. 小票上传
4. 提交 → 查看历史记录

- [ ] **Step 3: 数据验证**

使用 mysql-query 查询：
```sql
SELECT si.sales_type, si.product_name, si.quantity, si.subtotal
FROM merchant_sales_item si
ORDER BY si.create_time DESC LIMIT 20;
```

确认 `sales_type` 字段正确写入。

---

## Self-Review

**1. Spec coverage check:**
- `merchant_sales_item` 加 `sales_type` → Task 1 + Task 2 ✓
- 拆除唯一约束 → Task 1 ✓
- 简易模式按行录入（后台+小程序） → Task 6 + Task 8 ✓
- 详细模式加销售类型列 → Task 7 ✓
- 小程序补齐终端号 → Task 8 ✓
- 小程序补齐支付方式 → Task 8 ✓
- 小程序补齐小票上传 → Task 8 ✓
- 移除重复校验 → Task 3 + Task 4 ✓
- 字典数据 → Task 1 ✓

**2. Placeholder scan:** 无 TBD/TODO/placeholder。

**3. Type consistency:** `salesType` 在 Entity/DTO/前端/小程序中命名一致。
