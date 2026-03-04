# TASK - 商品管理 任务拆分（v2）

## 任务依赖图

```mermaid
graph LR
    T1[T1: 建表SQL+菜单] --> T2[T2: 实体+Mapper]
    T2 --> T3[T3: Service层]
    T3 --> T4[T4: Controller层]
    T3 --> T5[T5: 合同生效自动建档]
    T3 --> T6[T6: 销售上报后端改造]
    T4 --> T7[T7: 前端API+i18n]
    T7 --> T8[T8: 独立商品管理页]
    T7 --> T9[T9: BasicInfo收款方式嵌入商品+3列布局]
    T5 --> T10[T10: 编译验证]
    T6 --> T10
    T8 --> T10
    T9 --> T10
```

---

## T1: 建表SQL + 菜单权限

**输出**: `backend/sql/40_merchant_product.sql`

内容：
- 建表 `merchant_product`（含全部字段、索引、UNIQUE）
- ALTER `merchant_sales_report` ADD `product_id`
- INSERT 菜单记录（招商管理 → 商品管理）
- INSERT 权限记录（list/add/edit/remove）

---

## T2: 后端实体 + Mapper

**输出**:
- `entity/MerchantProduct.java`（@TableName, IdType.ASSIGN_ID, Lombok）
- `mapper/MerchantProductMapper.java`（extends BaseMapper）
- `resources/mapper/MerchantProductMapper.xml`
  - 分页查询（LEFT JOIN merchant_info, merchant_contract 获取商户名和合同编号）
  - selectByContractId
  - selectDefaultByContractId
  - countByProductId（校验销售关联）

---

## T3: Service层

**输出**:
- `service/IMerchantProductService.java`
- `service/impl/MerchantProductServiceImpl.java`

核心方法：
- `generateDefaultProduct(MerchantContract contract)` — 自动建档（幂等）
  - 扣点合同：继承 commissionRate
  - 固租合同：commissionRate = 0
- `generateProductCode(String contractNo, Long contractId)` — 编码生成（PRD-xxx-001, 002...）
- `getDefaultByContractId(Long contractId)` — 获取合同默认商品
- `pageList(params)` — 分页查询
- `listByContractId(Long contractId)` — 合同商品列表
- `addProduct(MerchantProduct)` — 手动新增（编码自增）
- `updateProduct(MerchantProduct)` — 编辑
- `removeProducts(List<Long> ids)` — 删除（校验默认+销售关联）

---

## T4: Controller层

**输出**: `controller/MerchantProductController.java`

6个 REST 接口 + 权限注解

---

## T5: 合同生效自动建档

**修改文件**:
- `workflow/handler/ContractWorkflowCallback.java` — onApproved() 注入调用
- `service/impl/ContractApprovalServiceImpl.java` — approve() 降级路径同步

---

## T6: 销售上报后端改造

**修改文件**:
- `entity/MerchantSalesReport.java` — 新增 productId 字段
- `service/impl/SalesReportServiceImpl.java` — submitReport() 中自动填充 product_id
- `resources/mapper/MerchantSalesReportMapper.xml` — 查询关联 merchant_product 获取商品名称

**前端不改动**

---

## T7: 前端API封装 + i18n

**输出**:
- `frontend/src/api/merchant/product.js`（CRUD + page + listByContract）
- 修改 `locales/zh-CN/merchant.js` — 新增 `product.*` 命名空间
- 修改 `locales/en-US/merchant.js` — 同步英文

---

## T8: 独立商品管理页

**输出**: `frontend/src/views/merchant/product/index.vue`

页面结构：
- 搜索栏：编码、名称、商户、合同、状态
- el-table：编码、名称、商户名、合同编号、扣率(%)、类型、默认、状态、操作
- 新增/编辑弹窗（el-dialog）：名称、商户选择、合同选择（联动）、扣率、备注
- 删除保护：默认商品灰化删除按钮

路由：由菜单动态路由加载，不需要手动添加静态路由

---

## T9: BasicInfo收款方式嵌入商品信息 + 3列布局

**修改文件**: `frontend/src/views/merchant/contract/components/BasicInfo.vue`

内容：
- 将整体布局从 `el-col :span="12"`（2列）调整为 `el-col :span="8"`（3列）
- 多选区域（品牌、铺位、签约公司）保持 span=24
- 在「收款方式」区块中新增商品信息展示：商品编码、商品名称、扣率（只读）
- 合同未生效时显示"待生效自动生成"
- 合同已生效时通过 `getDefaultProductByContractId` API 获取并展示

---

## T10: 编译验证

- 后端 `mvn compile -q`
- 前端 `npx vite build --mode development`
