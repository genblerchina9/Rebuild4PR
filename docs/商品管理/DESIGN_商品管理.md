# DESIGN - 商品管理（v2）

## 一、整体架构

```mermaid
graph TB
    subgraph 自动建档
        A[合同审批通过] -->|ContractWorkflowCallback| B[商品自动建档]
    end

    subgraph 数据层
        B --> C[merchant_product 独立商品资料表]
        C --> D[merchant_sales_report.product_id]
    end

    subgraph 展示层
        E[独立商品管理页] --> C
        F[合同详情 - 合同商品Tab] --> C
    end

    subgraph 销售层
        G[销售上报提交] -->|后端自动填充product_id| D
    end
```

## 二、数据模型

### 2.1 新建表：`merchant_product`（商品资料表 - 独立）

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint PK | 主键（雪花ID） |
| product_code | varchar(64) NOT NULL | 商品编码（`PRD-{contractNo}-001`） |
| product_name | varchar(200) NOT NULL | 商品名称 |
| merchant_id | bigint NOT NULL | 关联商户ID |
| contract_id | bigint | 关联合同ID（可NULL，预留自营场景） |
| commission_rate | decimal(10,4) DEFAULT 0 | 扣点比例（扣点合同继承扣率；固租合同=0） |
| brand_id | bigint | 关联品牌ID（预留多品牌扩展） |
| product_type | varchar(32) DEFAULT 'LEASE' | 商品类型（LEASE=租赁, 预留 JOINT=联营, SELF=自营） |
| is_default | tinyint DEFAULT 1 | 是否合同默认商品（1=是, 0=否） |
| status | tinyint DEFAULT 1 | 状态（1=启用, 0=停用） |
| remark | varchar(500) | 备注 |
| create_by | varchar(64) | 创建者 |
| create_time | datetime | 创建时间 |
| update_by | varchar(64) | 更新者 |
| update_time | datetime | 更新时间 |
| deleted | tinyint DEFAULT 0 | 删除标志 |

索引：
- `idx_contract_id` (contract_id)
- `idx_merchant_id` (merchant_id)
- `uk_product_code` (product_code) UNIQUE

### 2.2 修改表：`merchant_sales_report`

| 字段 | 类型 | 说明 |
|------|------|------|
| product_id | bigint | 关联商品ID（允许NULL，兼容历史数据） |

## 三、后端设计

### 3.1 MerchantProductController（商品管理）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/merchant-product/page` | 分页查询商品列表（支持按商户/合同/状态筛选） |
| GET | `/merchant-product/{id}` | 获取商品详情 |
| GET | `/merchant-product/list?contractId=xxx` | 查询合同下的商品列表（Tab用） |
| POST | `/merchant-product/add` | 手动新增商品 |
| PUT | `/merchant-product/edit` | 编辑商品 |
| DELETE | `/merchant-product/remove/{ids}` | 删除商品 |

### 3.2 商品自动建档逻辑

在 `ContractWorkflowCallback.onApproved()` 中注入：

```
合同审批通过
  ↓ contractStatus → ACTIVE
  ↓ 意向状态 → CONVERTED
  ↓ 生成首期账单
  ↓ 【新增】自动建档默认商品
  ↓ 发送通知
```

`MerchantProductService.generateDefaultProduct(MerchantContract contract)`：
1. 幂等检查：该合同是否已有默认商品
2. 生成编码：`PRD-{contract.contractNo}-001`
3. 名称：`{商户名称} - 默认商品`
4. 扣率规则：
   - **扣点合同**：`commissionRate = contract.commissionRate`
   - **固租合同**：`commissionRate = 0`（commissionRate 为 null 或 0 时）
5. `is_default = 1`，`product_type = 'LEASE'`

### 3.3 销售上报改造（后端自动填充，前端无感）

修改 `SalesReportServiceImpl.submitReport()`：
```java
// 提交销售上报时，自动填充 product_id
if (report.getProductId() == null && report.getContractId() != null) {
    MerchantProduct defaultProduct = merchantProductService
        .getDefaultByContractId(report.getContractId());
    if (defaultProduct != null) {
        report.setProductId(defaultProduct.getId());
    }
}
```

**前端销售上报表单不做任何改动**，`product_id` 由后端自动填充。

## 四、前端设计

### 4.1 独立商品管理页（需新增菜单）

路径：`/merchant/product`（招商管理 → 商品管理）

页面结构（列表页，参照现有合同列表模式）：
- **搜索栏**：商品编码、商品名称、商户名称、合同编号、状态
- **表格列**：商品编码、商品名称、商户名称、合同编号、扣率、类型、是否默认、状态、操作
- **操作**：新增、编辑、删除
- 新增/编辑弹窗：商品名称、关联商户（搜索选择）、关联合同（联动选择）、扣率、备注
- 使用 `el-table`

### 4.2 合同详情 - BasicInfo收款方式区块内嵌商品信息

不单独新建合同商品Tab（默认仅1个商品，Tab过重）。在BasicInfo.vue的「收款方式」区块中展示默认商品信息：
- 商品编码（只读）、商品名称（只读）、扣率（只读）
- 合同生效前显示"待生效自动生成"
- 合同已生效时通过API获取默认商品并展示

同时将BasicInfo整体布局从2列（span=12）调整为3列（span=8），提高信息密度。
多选区域（品牌、铺位、签约公司）保持span=24不变。

### 4.3 销售上报页

**无改动**。商品列表查询中增加展示 `productName` 列即可（可选）。

## 五、数据流

```mermaid
sequenceDiagram
    participant U as 用户
    participant WF as 工作流
    participant CS as ContractService
    participant PS as MerchantProductService
    participant SS as SalesReportService
    participant DB as 数据库

    Note over U,DB: 合同生效 → 自动建档
    U->>WF: 审批通过
    WF->>CS: onApproved(contractId)
    CS->>PS: generateDefaultProduct(contract)
    PS->>PS: 编码=PRD-xxx-001, 扣率=继承或0
    PS->>DB: INSERT merchant_product

    Note over U,DB: 独立商品管理
    U->>PS: 手动新增商品
    PS->>PS: 编码=PRD-xxx-002
    PS->>DB: INSERT merchant_product

    Note over U,DB: 销售上报（自动关联）
    U->>SS: 提交销售上报(contractId, salesAmount)
    SS->>PS: getDefaultByContractId(contractId)
    PS-->>SS: defaultProduct
    SS->>DB: INSERT sales_report (product_id=自动填充)
```

## 六、异常处理

| 场景 | 处理 |
|------|------|
| 合同重复生效 | 幂等检查，已有默认商品不重复创建 |
| 删除默认商品 | 禁止删除，前端灰化 + 后端校验 |
| 删除已关联销售的商品 | 校验关联记录，有则拒绝删除 |
| 合同无默认商品时上报销售 | product_id 允许NULL，不阻断上报流程 |
| 历史销售数据 | product_id=NULL，前端展示为"-" |
| 商品编码冲突 | UNIQUE约束 + 编码自增逻辑避免冲突 |

## 七、菜单与权限

- 新增菜单：招商管理 → 商品管理（`/merchant/product`）
- 权限标识：`merchant:product:list`、`merchant:product:add`、`merchant:product:edit`、`merchant:product:remove`
- 菜单SQL需同步添加
