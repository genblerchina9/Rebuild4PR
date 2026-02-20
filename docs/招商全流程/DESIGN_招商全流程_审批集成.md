# 补充设计 - 招商全流程审批集成方案

## 一、现有工作流底座能力

### 1.1 核心机制

系统已有一套完整的轻量工作流引擎（基于LogicFlow），采用**"配置驱动"**模式：

```
配置审批流程（可视化设计器） → 绑定业务类型 → 业务操作自动检测 → 有配置走审批/无配置直接执行
```

### 1.2 关键组件

| 组件 | 作用 | 位置 |
|------|------|------|
| `submitWithWorkflow()` | 前端智能提交：自动判断是否走审批 | `frontend/src/utils/workflowIntegration.js` |
| `WorkflowBusinessCallback` | 后端回调接口：处理审批通过/驳回 | `backend/.../workflow/handler/` |
| `wf_business_process` | 配置表：业务类型↔流程定义映射 | 数据库 |
| `BusinessCallbackHandler` | 回调路由：按businessType分发事件 | `backend/.../workflow/handler/` |

### 1.3 已注册业务类型

| 业务类型 | 中文 | 回调类 | 状态 |
|----------|------|--------|------|
| INTENTION_CONVERT | 意向签约转化 | IntentionConvertCallback | ✅ 已实现 |
| MERCHANT_ENTRY | 商户进场 | MerchantEntryCallback | ✅ 已实现 |
| MERCHANT_EXIT | 商户退场 | MerchantExitCallback | ✅ 已实现 |

---

## 二、招商全流程审批节点设计

### 2.1 需要预留审批接入的节点

对照PRD全流程，识别出以下需要审批能力的关键操作节点：

```mermaid
graph LR
    A[业态规划提交] -->|BUSINESS_PLAN_APPROVE| B[规划生效]
    C[合同提交] -->|CONTRACT_APPROVE| D[合同生效]
    E[装修许可] -->|RENOVATION_PERMIT| F[允许进场]
    G[竣工验收] -->|RENOVATION_ACCEPT| H[验收通过]
    I[意向签约转化] -->|INTENTION_CONVERT ✅已有| J[合同签约]
    K[商户进场] -->|MERCHANT_ENTRY ✅已有| L[进场确认]
    M[商户退场] -->|MERCHANT_EXIT ✅已有| N[退场确认]

    style I fill:#67C23A,color:white
    style K fill:#67C23A,color:white
    style M fill:#67C23A,color:white
    style A fill:#E6A23C,color:white
    style C fill:#E6A23C,color:white
    style E fill:#E6A23C,color:white
    style G fill:#E6A23C,color:white
```

### 2.2 新增业务类型定义

| 业务类型（businessType） | 中文名 | 触发场景 | 审批通过后的业务动作 | 审批驳回后的业务动作 |
|--------------------------|--------|----------|---------------------|---------------------|
| `BUSINESS_PLAN_APPROVE` | 业态规划审批 | 业态规划页面点击"提交审批" | 规划状态→APPROVED，数据生效可用于落位 | 规划状态→REJECTED，需修改后重提 |
| `CONTRACT_APPROVE` | 合同审批 | 合同管理页面点击"提交审批" | 合同状态→EFFECTIVE，铺位状态联动 | 合同状态→REJECTED，需修改重提 |
| `RENOVATION_PERMIT` | 装修许可审批 | 装修管理页面点击"审核许可" | 装修状态→PERMITTED，允许进场 | 装修状态保持APPLIED |
| `RENOVATION_ACCEPT` | 竣工验收审批 | 装修管理页面点击"竣工验收" | 装修状态→ACCEPTED | 装修状态→REJECTED，需整改 |

---

## 三、实现方案

### 3.1 设计原则

1. **零配置可用** - 不配置审批流程时，所有操作直接执行（与现有3个类型行为一致）
2. **配置即生效** - 在工作流设计器中创建流程定义并绑定业务类型后，对应操作自动走审批
3. **回调解耦** - 每个业务类型的审批回调独立注册，互不影响
4. **无侵入集成** - 前端统一使用 `submitWithWorkflow()`，后端统一实现 `WorkflowBusinessCallback`

### 3.2 后端实现

#### 新增4个回调类

```java
// 1. 业态规划审批回调
@Component
public class BusinessPlanApproveCallback implements WorkflowBusinessCallback {
    @Override
    public String getBusinessType() { return "BUSINESS_PLAN_APPROVE"; }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // businessId = org_business_ratio或floor_business_ratio的批次ID
        // 将规划状态更新为 APPROVED
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 将规划状态更新为 REJECTED
    }
}

// 2. 合同审批回调
@Component
public class ContractApproveCallback implements WorkflowBusinessCallback {
    @Override
    public String getBusinessType() { return "CONTRACT_APPROVE"; }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // businessId = contract.id
        // 合同状态 → EFFECTIVE
        // 铺位状态联动（如需要）
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 合同状态 → REJECTED
    }
}

// 3. 装修许可审批回调
@Component
public class RenovationPermitCallback implements WorkflowBusinessCallback {
    @Override
    public String getBusinessType() { return "RENOVATION_PERMIT"; }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // businessId = renovation.id
        // 装修状态 → PERMITTED
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 装修状态保持 APPLIED
    }
}

// 4. 竣工验收审批回调
@Component
public class RenovationAcceptCallback implements WorkflowBusinessCallback {
    @Override
    public String getBusinessType() { return "RENOVATION_ACCEPT"; }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // businessId = renovation.id
        // 装修状态 → ACCEPTED
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 装修状态 → REJECTED
    }
}
```

#### 业务类型注册SQL

在 `wf_business_process` 表中预注册业务类型（不绑定流程定义，仅声明类型）：

```sql
INSERT INTO wf_business_process (business_type, business_type_name, auto_start, callback_class, status)
VALUES
('BUSINESS_PLAN_APPROVE', '业态规划审批', 0, 'businessPlanApproveCallback', 1),
('CONTRACT_APPROVE', '合同审批', 0, 'contractApproveCallback', 1),
('RENOVATION_PERMIT', '装修许可审批', 0, 'renovationPermitCallback', 1),
('RENOVATION_ACCEPT', '竣工验收审批', 0, 'renovationAcceptCallback', 1);
```

> 注意：`process_definition_id` 为空，表示暂未绑定流程定义。管理员在工作流设计器中创建并发布流程后，通过配置绑定即可启用审批。

### 3.3 前端集成

#### 各页面审批操作的接入模式

所有需要审批预留的操作按照以下统一模式接入：

```javascript
import { submitWithWorkflow } from '@/utils/workflowIntegration'

// 示例：合同提交审批
async function handleSubmitContract(contractId) {
  try {
    const result = await submitWithWorkflow({
      businessType: 'CONTRACT_APPROVE',
      businessId: contractId,
      businessTitle: `合同审批 - ${contractData.contractNo}`,
      businessUrl: `/merchant/contract`,
      // 无审批时的直接执行函数
      directAction: async () => {
        await updateContractStatus(contractId, 'EFFECTIVE')
      },
      // 提交前的数据校验
      beforeSubmit: async () => {
        // 校验合同数据完整性
        return true
      }
    })

    if (result.needApproval) {
      ElMessage.success('已提交审批，请等待审批结果')
    } else {
      ElMessage.success('操作成功')
    }
  } catch (error) {
    ElMessage.error('操作失败：' + error.message)
  }
}
```

#### 各页面的具体接入点

| 页面 | 操作按钮 | businessType | 说明 |
|------|----------|-------------|------|
| 业态规划 | "提交审批" | BUSINESS_PLAN_APPROVE | 规划配置完成后提交 |
| 合同管理 | "提交审批" | CONTRACT_APPROVE | 合同信息填写完成后提交 |
| 装修管理 | "审核许可" | RENOVATION_PERMIT | 装修申请审核 |
| 装修管理 | "竣工验收" | RENOVATION_ACCEPT | 竣工验收审批 |
| 意向管理 | "签约转化" | INTENTION_CONVERT | 已实现 |
| 工作台 | "商户进场" | MERCHANT_ENTRY | 已实现 |
| 工作台 | "商户退场" | MERCHANT_EXIT | 已实现 |

### 3.4 审批状态在页面中的展示

各列表页面增加审批状态展示：

```vue
<!-- 审批状态Tag -->
<el-tag v-if="row.approvalStatus === 'PENDING'" type="warning">审批中</el-tag>
<el-tag v-else-if="row.approvalStatus === 'APPROVED'" type="success">已通过</el-tag>
<el-tag v-else-if="row.approvalStatus === 'REJECTED'" type="danger">已驳回</el-tag>

<!-- 审批中的记录禁止编辑/删除 -->
<el-button :disabled="row.approvalStatus === 'PENDING'" @click="handleEdit(row)">编辑</el-button>
```

---

## 四、配置使用流程

管理员启用某个审批节点的操作步骤：

```
1. 进入「工作流 → 流程定义」页面
2. 点击「新建流程」
3. 使用可视化设计器拖拽审批节点（如：招商经理→运营总监→总经理）
4. 保存并发布流程定义
5. 在「业务流程配置」中将流程绑定到对应业务类型（如 CONTRACT_APPROVE）
6. 完成：合同管理页面的"提交审批"按钮自动变为走审批流程
```

不启用时：
```
不配置流程定义 → 合同管理页面"提交审批"按钮直接执行业务操作 → 无需审批
```

---

## 五、数据模型补充

### 5.1 业务实体增加审批状态字段

需要审批预留的实体增加通用审批状态字段：

```sql
-- 合同表增加审批状态
ALTER TABLE merchant_contract ADD COLUMN approval_status VARCHAR(20) DEFAULT NULL
    COMMENT '审批状态：PENDING/APPROVED/REJECTED，NULL=未提交审批';
ALTER TABLE merchant_contract ADD COLUMN approval_instance_id BIGINT DEFAULT NULL
    COMMENT '关联的审批流程实例ID';

-- 装修表已设计审批相关字段（status本身含审批语义）

-- 业态规划表增加审批状态（如需独立版本审批）
ALTER TABLE org_business_ratio ADD COLUMN approval_status VARCHAR(20) DEFAULT NULL
    COMMENT '审批状态';
ALTER TABLE floor_business_ratio ADD COLUMN approval_status VARCHAR(20) DEFAULT NULL
    COMMENT '审批状态';
```

### 5.2 审批状态与业务状态的关系

| 实体 | 业务状态字段 | 审批状态字段 | 审批通过后业务状态 | 审批驳回后业务状态 |
|------|-------------|-------------|-------------------|-------------------|
| 合同 | contractStatus | approvalStatus | EFFECTIVE | REJECTED(保持DRAFT) |
| 装修 | status | 内含于status | PERMITTED/ACCEPTED | 保持前一状态 |
| 业态规划 | - | approvalStatus | 数据生效可用 | 需修改重提 |
