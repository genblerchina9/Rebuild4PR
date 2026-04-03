# 联营合同工作流审批 + 商品自动建档 设计方案

> 日期：2026-03-31
> 状态：待审批

## 1. 背景与目标

联营合同（`joint_contract`）当前仅有简单的状态切换（`DRAFT → PENDING`），未接入工作流引擎，审批通过时也无商品自动建档逻辑。

**目标**：
1. 联营合同接入独立工作流审批（businessType=`JOINT_CONTRACT`），与租赁合同完全解耦
2. 审批通过时，按合同扣率设置自动批量创建商品（`productType=JOINT`）

## 2. 方案选型

**选定方案A**：新建独立 `JointContractWorkflowCallback` + 商品服务新增 `generateProductsForJoint()` 方法。

**原因**：联营合同（`JointContract`）与租赁合同（`MerchantContract`）实体结构完全不同，扣率体系也不同（`JointCommissionRate` vs `ContractPeriod`），独立回调职责清晰、维护简单。

## 3. 工作流接入设计

### 3.1 新建 `JointContractWorkflowCallback`

**位置**：`workflow/handler/JointContractWorkflowCallback.java`

**实现 `WorkflowBusinessCallback` 接口**：

| 方法 | 逻辑 |
|------|------|
| `getBusinessType()` | 返回 `"JOINT_CONTRACT"` |
| `onProcessStart(businessId, processInstanceId)` | 合同状态 `DRAFT → PENDING`，保存 `workflowInstanceId` |
| `onApproved(businessId, comment, variables)` | 合同状态 `PENDING → EFFECTIVE`，调用商品自动建档，发送通知 |
| `onRejected(businessId, comment, variables)` | 合同状态退回 `DRAFT`，发送驳回通知 |

**依赖注入**：
- `IJointContractService`
- `IMerchantProductService`
- `NotificationHelper`
- `WfProcessInstanceMapper`

### 3.2 修改 `JointContractServiceImpl.submitForApproval()`

从当前的简单状态切换改为调用工作流引擎：

```
submitForApproval(id):
  1. 校验合同状态 = DRAFT
  2. 调用 workflowService.startProcess("JOINT_CONTRACT", contractId, ...)
  3. 降级：工作流不可用时直接改状态为 PENDING
```

### 3.3 数据库配置

在 `wf_business_process` 表新增：
```sql
INSERT INTO wf_business_process (business_type, business_type_name, auto_start, callback_class, status)
VALUES ('JOINT_CONTRACT', '联营合同审批', 0, 'jointContractWorkflowCallback', 1);
```

工作流流程定义：默认复制租赁合同的节点配置，管理员可在后台可视化编辑。

### 3.4 前端变更

- 列表页/详情页已有"提交审批"按钮，无需新增
- 接入 `ApprovalForm` 工作流审批弹窗组件（与租赁合同共用）
- 审批状态标签已存在

## 4. 商品自动创建设计

### 4.1 新增服务方法

**接口**：`IMerchantProductService`
```java
List<MerchantProduct> generateProductsForJoint(JointContract contract);
```

**实现**：`MerchantProductServiceImpl.generateProductsForJoint()`

### 4.2 创建规则

1. **幂等检查**：通过 `MerchantProductContract` 绑定表查是否已有该合同的绑定记录
   - 已有 → 跳过，返回已有商品列表

2. **默认商品**：
   - `productName` = "{merchantName} - 默认商品"
   - `productType` = "JOINT"
   - `commissionRate` = `contract.defaultCommissionRate`
   - `isDefault` = 1

3. **扣率商品**：
   - 按 `JointCommissionRate` 的 `rateGroup` 去重
   - 同一 `rateGroup` 内有多个阶梯（`tierIndex > 1`），取 `tierIndex=1` 的扣率
   - `productName` = "{merchantName} - {rateName}"
   - `productType` = "JOINT"
   - `commissionRate` = 该组第一档扣率
   - `isDefault` = 0

4. **每个商品**：
   - 创建 `MerchantProduct`（`productCode` 自动生成 `PRD-XXXXXX`，`brandId` = `contract.mainBrandId`）
   - 创建 `MerchantProductContract` 绑定记录（`settlementMethod` = "COMMISSION"）

### 4.3 创建示例

合同默认扣率 15%，扣率设置：
| rateGroup | rateName | tierIndex | commissionRate |
|-----------|----------|-----------|----------------|
| 2 | 扣率1-主品牌 | 1 | 10% |
| 2 | 扣率1-主品牌 | 2 | 15% |
| 2 | 扣率1-主品牌 | 3 | 20% |
| 3 | 扣率2-副品牌 | 1 | 12% |
| 4 | 扣率3-促销品 | 1 | 8% |

自动创建 4 个商品：
| 商品名 | 扣率 | 是否默认 |
|--------|------|---------|
| 商户名 - 默认商品 | 15% | 是 |
| 商户名 - 扣率1-主品牌 | 10% | 否 |
| 商户名 - 扣率2-副品牌 | 12% | 否 |
| 商户名 - 扣率3-促销品 | 8% | 否 |

## 5. 改动文件清单

### 后端（新建）
| 文件 | 说明 |
|------|------|
| `workflow/handler/JointContractWorkflowCallback.java` | 联营合同工作流回调 |

### 后端（修改）
| 文件 | 说明 |
|------|------|
| `IMerchantProductService.java` | 新增 `generateProductsForJoint()` 方法 |
| `MerchantProductServiceImpl.java` | 实现 `generateProductsForJoint()` |
| `JointContractServiceImpl.java` | 修改 `submitForApproval()` 接入工作流 |

### 前端（修改）
| 文件 | 说明 |
|------|------|
| `views/joint/contract/index.vue` | 接入审批工作流组件 |

### 数据库
| 操作 | 说明 |
|------|------|
| `wf_business_process` INSERT | 新增联营合同审批业务类型 |
| 流程定义复制 | 默认复制租赁合同流程定义 |

## 6. 非目标（不做）

- 不修改租赁合同的工作流逻辑
- 不新增通知模板（复用或新增简单通知即可）
- 不在前端新增商品管理页面（商品管理页面已存在）
- 不处理续签/变更合同的商品创建（仅新签合同触发）
