# 架构设计文档 - 招商管理可视化与业务功能深度集成

## 1. 整体架构图

```mermaid
graph TB
    subgraph "交互层 Interaction"
        A[Canvas铺位点击] --> B[右侧面板 MerchantPanel]
        A --> C[右键菜单 ContextMenu]

        B --> B1[基本信息卡片]
        B --> B2[招商政策卡片 + 设置按钮]
        B --> B3[意向信息卡片 + 创建/转化按钮]
        B --> B4[洽谈记录卡片 + 新增按钮]
        B --> B5[生命周期时间轴 + 阶段操作]

        C --> C1{根据状态动态菜单}
    end

    subgraph "弹窗层 Dialogs"
        B2 --> D1[PolicySelectDialog<br>选择/关联政策]
        B3 --> D2[IntentionFormDialog<br>创建意向]
        B3 --> D3[IntentionConvertDialog<br>签约转化]
        B4 --> D4[NegotiationFormDialog<br>新增洽谈]
        B5 --> D5[MerchantEntryDialog<br>商户进场]
        B5 --> D6[MerchantExitDialog<br>商户退场]

        C1 --> D1
        C1 --> D2
        C1 --> D3
        C1 --> D4
        C1 --> D5
        C1 --> D6
    end

    subgraph "权限层 Permission"
        P1[v-hasPermi 指令] -.控制按钮可见性.-> B2
        P1 -.-> B3
        P1 -.-> B4
        P1 -.-> C1
        P2[@RequirePermission AOP] -.后端校验.-> E1
        P2 -.-> E2
        P2 -.-> E4
    end

    subgraph "工作流层 Workflow"
        D3 --> W1{需要审批?}
        D5 --> W2{需要审批?}
        D6 --> W3{需要审批?}

        W1 -->|是| WF[IWorkflowService.startProcess]
        W2 -->|是| WF
        W3 -->|是| WF

        W1 -->|否| E3
        W2 -->|否| E5
        W3 -->|否| E5

        WF --> WC[WorkflowBusinessCallback]
        WC -->|审批通过| E3
        WC -->|审批通过| E5
    end

    subgraph "API层 (复用现有)"
        E1[GET /merchant/policy/active]
        E2[POST /merchant/intention/create]
        E3[PUT /merchant/intention/{id}/convert]
        E4[POST /merchant/negotiation/create]
        E5[PUT /asset/shop/{id}/status]
    end

    subgraph "数据刷新"
        E1 --> F[Store.refresh]
        E2 --> F
        E3 --> F
        E4 --> F
        E5 --> F
        F --> A
    end

    style A fill:#409EFF,color:#fff
    style F fill:#67C23A,color:#fff
    style WF fill:#E6A23C,color:#fff
    style P1 fill:#F56C6C,color:#fff
```

## 2. 权限管控设计（无缝衔接现有体系）

### 2.1 现有权限体系概述

系统采用**双层权限架构**：
- **后端**：`@RequirePermission` 自定义AOP注解 → `PermissionAspect` 拦截 → `SecurityContextHolder` 校验
- **前端**：`v-hasPermi` 指令 → `userStore.permissions` 数组匹配 → DOM移除无权元素
- **权限格式**：`模块:资源:操作`（如 `merchant:policy:add`）
- **超级管理员**：持有 `*:*:*` 权限，自动绕过所有校验

### 2.2 工作台操作权限矩阵

| 操作 | 权限标识 | 前端控制点 | 后端控制点 |
|------|---------|-----------|-----------|
| 查看工作台 | `merchant:workbench:view` | 路由守卫 | Controller层 |
| 设置招商政策 | `merchant:policy:add` | 面板按钮/右键菜单 | PolicyController |
| 新增洽谈记录 | `merchant:negotiation:add` | 面板按钮/右键菜单 | NegotiationController |
| 创建招商意向 | `merchant:intention:add` | 面板按钮/右键菜单 | IntentionController |
| 签约转化 | `merchant:intention:edit` | 面板按钮/右键菜单 | IntentionController |
| 取消意向 | `merchant:intention:edit` | 面板按钮 | IntentionController |
| 商户进场 | `merchant:workbench:enter` | 右键菜单/时间轴按钮 | WorkbenchController (新) |
| 商户退场 | `merchant:workbench:exit` | 右键菜单/时间轴按钮 | WorkbenchController (新) |
| 发起审批流程 | `workflow:instance:start` | 弹窗提交按钮 | WorkflowController |
| 查看审批进度 | `workflow:instance:query` | 面板审批状态 | WorkflowController |

### 2.3 前端权限实现

#### 按钮级控制（v-hasPermi 指令）

```vue
<!-- MerchantPanel.vue 中的操作按钮 -->
<el-button
  v-hasPermi="'merchant:policy:add'"
  type="primary" size="small" text
  @click="handleSetPolicy"
>
  设置政策
</el-button>

<!-- 右键菜单项 -->
<div
  v-for="item in visibleMenuItems"
  v-hasPermi="item.permission"
  :key="item.action"
  class="context-menu-item"
  @click="handleMenuAction(item.action)"
>
  {{ item.label }}
</div>
```

#### 编程式权限检查（动态菜单过滤）

```javascript
import { useUserStore } from '@/stores/user'

// 右键菜单动态过滤：同时检查权限和业务状态
function getVisibleMenuItems(assetDetail) {
  const userStore = useUserStore()
  return CONTEXT_MENU_ITEMS.filter(item => {
    // 1. 权限检查
    if (item.permission && !userStore.hasPermission(item.permission)) {
      return false
    }
    // 2. 业务状态检查
    if (item.condition && !evaluateCondition(item.condition, assetDetail)) {
      return false
    }
    return true
  })
}
```

#### 关键原则
- **复用现有权限标识**：除进退场操作需新增2个权限外，其余全部复用现有模块权限
- **双重控制**：前端 v-hasPermi 隐藏按钮 + 后端 @RequirePermission 拦截请求
- **最小权限**：不同角色看到的操作按钮不同（招商专员只能创建意向，招商经理可以审批转化）

### 2.4 后端权限实现

#### 现有端点已有权限保护

各业务模块 Controller 已使用 `@RequirePermission` 注解保护，无需额外添加：

```java
// 现有 - MerchantIntentionController
@PostMapping("/create")
@RequirePermission(permissions = {"merchant:intention:add"})
public Result<Void> create(@RequestBody MerchantIntention intention) { ... }

// 现有 - MerchantNegotiationController
@PostMapping("/create")
@RequirePermission(permissions = {"merchant:negotiation:add"})
public Result<Void> create(@RequestBody MerchantNegotiation negotiation) { ... }
```

#### 新增端点权限（进退场）

```java
// 新增 - 在 MerchantWorkbenchController 中
@PostMapping("/asset/{assetId}/enter")
@RequirePermission(permissions = {"merchant:workbench:enter"})
public Result<Void> merchantEnter(@PathVariable Long assetId, @RequestBody MerchantEntryDTO dto) {
    workbenchService.merchantEnter(assetId, dto);
    return Result.success();
}

@PostMapping("/asset/{assetId}/exit")
@RequirePermission(permissions = {"merchant:workbench:exit"})
public Result<Void> merchantExit(@PathVariable Long assetId, @RequestBody MerchantExitDTO dto) {
    workbenchService.merchantExit(assetId, dto);
    return Result.success();
}
```

### 2.5 需新增的权限配置

在 `sys_menu` 表中新增按钮级权限：

```sql
-- 商户进场按钮权限
INSERT INTO sys_menu (menu_name, parent_id, perms, menu_type)
VALUES ('商户进场', <工作台菜单ID>, 'merchant:workbench:enter', 'F');

-- 商户退场按钮权限
INSERT INTO sys_menu (menu_name, parent_id, perms, menu_type)
VALUES ('商户退场', <工作台菜单ID>, 'merchant:workbench:exit', 'F');
```

---

## 3. 工作流集成设计（对接现有工作流底座）

### 3.1 现有工作流能力

系统已实现基于 LogicFlow 的轻量级工作流引擎：

| 能力 | 说明 |
|------|------|
| 流程定义 | LogicFlow JSON 格式，支持拖拽设计 |
| 流程实例 | 发起/撤回/终止/挂起/激活 |
| 任务管理 | 认领/完成(通过/驳回)/转办/委托/退回 |
| 多人审批 | 串行/并行会签，可配置通过比例 |
| 业务回调 | `WorkflowBusinessCallback` 接口，审批通过/驳回时回调业务 |
| 审批记录 | 完整审计轨迹（操作人/动作/意见/耗时） |

### 3.2 需要接入工作流的业务操作

| 操作 | businessType | 是否强制审批 | 说明 |
|------|-------------|------------|------|
| 意向签约转化 | `INTENTION_CONVERT` | **可配置** | 意向→合同是关键决策，建议走审批 |
| 合同签署 | `CONTRACT_SIGN` | **强制** | 合同签署必须经过审批 |
| 商户进场 | `MERCHANT_ENTRY` | **可配置** | 涉及场地交接，建议走审批 |
| 商户退场 | `MERCHANT_EXIT` | **可配置** | 涉及押金退还等，建议走审批 |
| 设置招商政策 | - | 否 | 轻量操作，无需审批 |
| 新增洽谈记录 | - | 否 | 日常操作，无需审批 |
| 创建招商意向 | - | 否 | 日常操作，无需审批 |

### 3.3 工作流集成架构

```mermaid
sequenceDiagram
    participant User as 用户
    participant Dialog as 业务弹窗
    participant WF as WorkflowService
    participant BizAPI as 业务API
    participant Callback as BusinessCallback
    participant Store as Pinia Store

    User->>Dialog: 提交操作（如签约转化）

    alt 有配置审批流程
        Dialog->>WF: startProcess(businessType, businessId, title)
        WF->>WF: 创建流程实例 + 生成审批任务
        WF-->>Dialog: 返回 processInstanceId
        Dialog->>Dialog: 更新业务状态为"审批中"
        Dialog-->>User: 提示"已提交审批"

        Note over WF: 审批人在待办任务中处理
        WF->>Callback: onApproved(businessId)
        Callback->>BizAPI: 执行业务操作（如更新铺位状态）
        BizAPI-->>Callback: 操作成功
    else 无审批流程（直接执行）
        Dialog->>BizAPI: 直接调用业务API
        BizAPI-->>Dialog: 操作成功
    end

    Dialog->>Store: refresh()
    Store-->>User: 数据刷新
```

### 3.4 前端工作流集成方式

#### 统一的审批提交工具函数

```javascript
// utils/workflowIntegration.js
import { startProcess, checkRunningProcess } from '@/api/workflow/instance'

/**
 * 提交业务操作（自动判断是否需要审批）
 * @param {string} businessType 业务类型
 * @param {number} businessId 业务ID
 * @param {string} businessTitle 业务标题
 * @param {Function} directAction 无审批时直接执行的函数
 * @param {Object} variables 流程变量
 * @returns {Promise<{needApproval: boolean, processInstanceId?: number}>}
 */
export async function submitWithWorkflow({
  businessType,
  businessId,
  businessTitle,
  directAction,
  variables = {}
}) {
  // 1. 检查该业务类型是否配置了审批流程
  const hasWorkflow = await checkWorkflowConfig(businessType)

  if (hasWorkflow) {
    // 2. 检查是否已有进行中的审批
    const running = await checkRunningProcess(businessType, businessId)
    if (running.data) {
      throw new Error('该业务已有进行中的审批流程')
    }

    // 3. 发起审批
    const result = await startProcess({
      businessType,
      businessId,
      businessTitle,
      businessUrl: `/merchant/workbench?assetId=${businessId}`,
      variables
    })
    return { needApproval: true, processInstanceId: result.data }
  } else {
    // 4. 无审批流程，直接执行
    await directAction()
    return { needApproval: false }
  }
}
```

#### 弹窗中的使用示例

```javascript
// IntentionConvertDialog.vue
const handleConvert = async () => {
  const result = await submitWithWorkflow({
    businessType: 'INTENTION_CONVERT',
    businessId: props.intentionId,
    businessTitle: `铺位${props.assetName}签约转化`,
    directAction: () => convertToContract(props.intentionId),
    variables: {
      assetId: props.assetId,
      proposedRent: props.proposedRent,
      merchantName: props.merchantName
    }
  })

  if (result.needApproval) {
    ElMessage.success('已提交审批，请等待审批结果')
  } else {
    ElMessage.success('签约转化成功')
  }
  emit('success')
}
```

### 3.5 后端 Callback 实现

```java
/**
 * 意向签约转化 — 审批通过回调
 */
@Component
public class IntentionConvertCallback implements WorkflowBusinessCallback {

    @Autowired
    private MerchantIntentionService intentionService;

    @Override
    public String getBusinessType() {
        return "INTENTION_CONVERT";
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // 审批通过 → 执行签约转化
        intentionService.convertToContract(businessId);
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 审批驳回 → 意向状态恢复为ACTIVE
        intentionService.revertConversion(businessId, comment);
    }
}

/**
 * 商户进场 — 审批通过回调
 */
@Component
public class MerchantEntryCallback implements WorkflowBusinessCallback {

    @Override
    public String getBusinessType() {
        return "MERCHANT_ENTRY";
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // 审批通过 → 更新铺位状态为RENTED
        assetShopService.updateStatus(businessId, "RENTED");
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        // 审批驳回 → 取消进场申请
        log.info("商户进场申请被驳回: {}, 原因: {}", businessId, comment);
    }
}

/**
 * 商户退场 — 审批通过回调
 */
@Component
public class MerchantExitCallback implements WorkflowBusinessCallback {

    @Override
    public String getBusinessType() {
        return "MERCHANT_EXIT";
    }

    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        // 审批通过 → 更新铺位状态为AVAILABLE，处理押金退还等
        assetShopService.updateStatus(businessId, "AVAILABLE");
        intentionService.closeByAssetId(businessId);
    }

    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("商户退场申请被驳回: {}, 原因: {}", businessId, comment);
    }
}
```

### 3.6 审批状态在面板中的展示

```
┌─────────────────────────┐
│ 👤 意向信息    [+新增]   │
│   状态: 意向中            │
│   商户: XX品牌            │
│   ┌───────────────────┐  │
│   │ ⏳ 审批中           │  │  ← 有进行中的审批时显示
│   │ 签约转化审批         │  │
│   │ 当前节点: 部门经理   │  │
│   │ [查看进度]          │  │  → 打开 ApprovalHistory 组件
│   └───────────────────┘  │
│   [签约转化] ← 灰色禁用  │  ← 有审批进行中时禁用按钮
├─────────────────────────┤
│ ⏱ 生命周期               │
│   ▶ 签约入驻              │
│     ⏳ 审批进行中         │  ← 时间轴也显示审批状态
│     节点: 部门经理审批    │
└─────────────────────────┘
```

### 3.7 面板审批信息加载

```javascript
// 在 selectAsset 时并行加载审批状态
async selectAsset(assetId) {
  const [detail, lifecycle, negotiations, approvals] = await Promise.all([
    getAssetDetail(assetId),
    getLifecycleData(assetId),
    getNegotiationList({ assetId, pageSize: 3 }),
    // 检查该铺位是否有进行中的审批
    getApprovalRecordsByBusiness('INTENTION_CONVERT', assetId),
  ])
  // ...
  this.pendingApprovals = approvals.data?.filter(r => r.status === 'RUNNING') || []
}
```

---

## 4. 组件设计

### 4.1 文件结构

```
frontend/src/views/merchant/workbench/
├── index.vue                          # 主容器（增加右键菜单逻辑）
├── components/
│   ├── LayerToolbar.vue               # [已有] 工具栏
│   ├── LegendPanel.vue                # [已有] 图例
│   ├── MerchantPanel.vue              # [改造] 信息面板 → 操作面板
│   ├── StatisticsCharts.vue           # [已有] 统计图表
│   ├── LifecycleTimeline.vue          # [改造] 时间轴增加操作+审批状态
│   ├── QuickIntentionDialog.vue       # [已有] 快速创建意向（保留兼容）
│   ├── ContextMenu.vue                # [新建] 右键上下文菜单
│   ├── ApprovalStatusBadge.vue        # [新建] 审批状态徽标组件
│   └── dialogs/                       # [新建] 业务操作弹窗目录
│       ├── PolicySelectDialog.vue     # 选择/关联招商政策
│       ├── NegotiationFormDialog.vue  # 新增洽谈记录
│       ├── IntentionFormDialog.vue    # 创建招商意向
│       ├── IntentionConvertDialog.vue # 意向签约转化（含审批提交）
│       ├── MerchantEntryDialog.vue    # 商户进场（含审批提交）
│       └── MerchantExitDialog.vue     # 商户退场（含审批提交）

frontend/src/utils/
│   └── workflowIntegration.js         # [新建] 工作流集成工具

backend/.../callback/                   # [新建] 工作流回调目录
│   ├── IntentionConvertCallback.java
│   ├── MerchantEntryCallback.java
│   └── MerchantExitCallback.java
```

### 4.2 右键菜单组件 (ContextMenu.vue)

```
Props:
  - visible: Boolean        是否显示
  - position: { x, y }      鼠标坐标
  - assetDetail: Object     当前铺位数据
  - pendingApprovals: Array  进行中的审批列表

Events:
  - @action(actionType)     菜单项点击
  - @close                  关闭菜单

特性:
  - 权限过滤: v-hasPermi 或编程式 userStore.hasPermission()
  - 状态过滤: 根据 assetDetail 状态动态显示
  - 审批锁定: 有进行中审批时，相关操作项显示"审批中"并禁用
  - 点击外部自动关闭
```

### 4.3 MerchantPanel 改造

```
┌─────────────────────────┐
│ 铺位名称          [×]   │
├─────────────────────────┤
│ 📄 基本信息             │
│   编码 / 面积 / 状态     │
├─────────────────────────┤
│ 🎫 招商政策    [设置▼]  │ ← v-hasPermi="'merchant:policy:add'"
│   政策名 / 租金 / 物业费  │
│   或: 暂无政策 [去设置]  │
├─────────────────────────┤
│ 👤 意向信息    [+新增]  │ ← v-hasPermi="'merchant:intention:add'"
│   状态 / 商户 / 品牌     │
│   ⏳ 审批状态            │ ← ApprovalStatusBadge (有审批时显示)
│   [签约转化] [取消意向]  │ ← 审批进行中时禁用
│   或: 暂无意向 [创建]   │
├─────────────────────────┤
│ 💬 洽谈记录    [+新增]  │ ← v-hasPermi="'merchant:negotiation:add'"
│   最近3条洽谈记录         │
│   或: 暂无记录 [新增]   │
├─────────────────────────┤
│ ⏱ 生命周期              │
│   ✓ 资产维护             │
│   ▶ 业态规划 [设置政策]  │ ← 阶段操作按钮 + 权限控制
│   ○ 招商执行             │
│   ○ 签约入驻 ⏳审批中    │ ← 审批状态显示
│   ○ ...                  │
└─────────────────────────┘
```

### 4.4 弹窗组件设计

#### 普通操作弹窗（无需审批）

| 弹窗 | 调用API | 核心字段 |
|------|---------|---------|
| PolicySelectDialog | `GET /merchant/policy/active` | 选择已有政策关联 |
| NegotiationFormDialog | `POST /merchant/negotiation/create` | 商户/洽谈类型/内容/结果/跟进日期 |
| IntentionFormDialog | `POST /merchant/intention/create` | 商户/品牌/拟议租金/意向日期 |

#### 审批操作弹窗（接入工作流）

| 弹窗 | businessType | 直接执行API | 审批API |
|------|-------------|------------|---------|
| IntentionConvertDialog | `INTENTION_CONVERT` | `PUT /intention/{id}/convert` | `POST /workflow/instance/start` |
| MerchantEntryDialog | `MERCHANT_ENTRY` | `POST /workbench/asset/{id}/enter` | `POST /workflow/instance/start` |
| MerchantExitDialog | `MERCHANT_EXIT` | `POST /workbench/asset/{id}/exit` | `POST /workflow/instance/start` |

**审批弹窗通用逻辑：**
1. 用户填写表单 → 点击提交
2. 调用 `submitWithWorkflow()` 统一工具函数
3. 工具函数检查该 businessType 是否配置了审批流程
4. 有审批：发起流程 → 提示"已提交审批"
5. 无审批：直接执行业务API → 提示"操作成功"
6. 无论哪种路径，都触发 emit('success') → Store.refresh()

---

## 5. 菜单项动态显示规则

```javascript
// 根据铺位状态 + 权限 + 审批状态 三重过滤
function getAvailableActions(assetDetail, pendingApprovals) {
  const userStore = useUserStore()
  const actions = []
  const status = assetDetail?.status
  const intentionStatus = assetDetail?.intentionStatus
  const hasRunningApproval = pendingApprovals?.length > 0

  // 始终可用（权限控制在渲染层）
  actions.push({
    action: 'SET_POLICY',
    label: '设置招商政策',
    permission: 'merchant:policy:add',
    icon: 'Tickets'
  })

  actions.push({
    action: 'ADD_NEGOTIATION',
    label: '新增洽谈记录',
    permission: 'merchant:negotiation:add',
    icon: 'ChatDotRound'
  })

  // 无活跃意向时可创建
  if (!intentionStatus || intentionStatus === 'EXPIRED' || intentionStatus === 'CANCELLED') {
    actions.push({
      action: 'CREATE_INTENTION',
      label: '创建招商意向',
      permission: 'merchant:intention:add',
      icon: 'Plus'
    })
  }

  // 有活跃意向时可转化/取消
  if (intentionStatus === 'ACTIVE') {
    actions.push({
      action: 'CONVERT_CONTRACT',
      label: '意向签约转化',
      permission: 'merchant:intention:edit',
      icon: 'Document',
      disabled: hasRunningApproval,           // 有审批进行中时禁用
      disabledTip: '审批进行中，请等待审批结果'  // 禁用提示
    })
    actions.push({
      action: 'CANCEL_INTENTION',
      label: '取消意向',
      permission: 'merchant:intention:edit',
      icon: 'Close'
    })
  }

  // 已签约可进场
  if (intentionStatus === 'CONVERTED' && status !== 'RENTED') {
    actions.push({
      action: 'MERCHANT_ENTER',
      label: '商户进场',
      permission: 'merchant:workbench:enter',
      icon: 'Upload',
      disabled: hasRunningApproval,
      disabledTip: '审批进行中'
    })
  }

  // 已入驻可退场
  if (status === 'RENTED') {
    actions.push({
      action: 'MERCHANT_EXIT',
      label: '商户退场',
      permission: 'merchant:workbench:exit',
      icon: 'Download',
      disabled: hasRunningApproval,
      disabledTip: '审批进行中'
    })
  }

  // 最终权限过滤
  return actions.filter(item =>
    !item.permission || userStore.hasPermission(item.permission)
  )
}
```

---

## 6. 配置更新设计

### merchantWorkbench.js 生命周期操作扩展

```javascript
export const LIFECYCLE_STAGES = [
  {
    key: 'ASSET_SETUP',
    name: '资产维护',
    actions: []
  },
  {
    key: 'BUSINESS_PLANNING',
    name: '业态规划',
    actions: [
      { label: '设置政策', action: 'SET_POLICY', type: 'primary', icon: 'Tickets',
        permission: 'merchant:policy:add' }
    ]
  },
  {
    key: 'MERCHANT_EXECUTION',
    name: '招商执行',
    actions: [
      { label: '新增洽谈', action: 'ADD_NEGOTIATION', type: 'default', icon: 'ChatDotRound',
        permission: 'merchant:negotiation:add' },
      { label: '创建意向', action: 'CREATE_INTENTION', type: 'primary', icon: 'Plus',
        permission: 'merchant:intention:add' }
    ]
  },
  {
    key: 'CONTRACT_SIGNED',
    name: '签约入驻',
    needWorkflow: true,                    // 标记此阶段可能需要审批
    businessType: 'INTENTION_CONVERT',     // 对应工作流 businessType
    actions: [
      { label: '签约转化', action: 'CONVERT_CONTRACT', type: 'success', icon: 'Document',
        permission: 'merchant:intention:edit', workflow: true }  // workflow标记
    ]
  },
  {
    key: 'BILLING_PAYMENT',
    name: '账单缴费',
    actions: []
  },
  {
    key: 'OPERATION_MGMT',
    name: '营运管理',
    actions: [
      { label: '商户进场', action: 'MERCHANT_ENTER', type: 'success', icon: 'Upload',
        permission: 'merchant:workbench:enter', workflow: true,
        businessType: 'MERCHANT_ENTRY' },
      { label: '商户退场', action: 'MERCHANT_EXIT', type: 'danger', icon: 'Download',
        permission: 'merchant:workbench:exit', workflow: true,
        businessType: 'MERCHANT_EXIT' }
    ]
  },
  {
    key: 'CONTRACT_RENEWAL',
    name: '到期处理',
    actions: []
  }
]

// 右键菜单配置
export const CONTEXT_MENU_ITEMS = [
  { label: '设置招商政策', action: 'SET_POLICY', icon: 'Tickets',
    permission: 'merchant:policy:add', group: 'policy' },
  { label: '新增洽谈记录', action: 'ADD_NEGOTIATION', icon: 'ChatDotRound',
    permission: 'merchant:negotiation:add', group: 'negotiate' },
  { label: '创建招商意向', action: 'CREATE_INTENTION', icon: 'Plus',
    permission: 'merchant:intention:add', group: 'intention',
    condition: 'noActiveIntention' },
  { divider: true },
  { label: '意向签约转化', action: 'CONVERT_CONTRACT', icon: 'Document',
    permission: 'merchant:intention:edit', group: 'convert',
    condition: 'hasActiveIntention', workflow: true },
  { label: '取消意向', action: 'CANCEL_INTENTION', icon: 'Close',
    permission: 'merchant:intention:edit', group: 'convert',
    condition: 'hasActiveIntention' },
  { divider: true },
  { label: '商户进场', action: 'MERCHANT_ENTER', icon: 'Upload',
    permission: 'merchant:workbench:enter', group: 'entry',
    condition: 'isConverted', workflow: true },
  { label: '商户退场', action: 'MERCHANT_EXIT', icon: 'Download',
    permission: 'merchant:workbench:exit', group: 'entry',
    condition: 'isRented', workflow: true },
]
```

---

## 7. 接口依赖清单

### 复用现有API（无需新增）

| 操作 | HTTP | 端点 | 用途 |
|------|------|------|------|
| 获取政策列表 | GET | /merchant/policy/active | 政策选择下拉 |
| 获取商户列表 | GET | /merchant/info/list | 洽谈/意向表单 |
| 获取品牌列表 | GET | /merchant/brand/list | 意向表单品牌联动 |
| 创建洽谈 | POST | /merchant/negotiation/create | 洽谈表单提交 |
| 获取洽谈列表 | GET | /merchant/negotiation/page | 面板洽谈记录 |
| 创建意向 | POST | /merchant/intention/create | 意向表单提交 |
| 按铺位查意向 | GET | /merchant/intention/asset/{assetId} | 面板意向列表 |
| 签约转化 | PUT | /merchant/intention/{id}/convert | 直接转化（无审批时） |
| 取消意向 | PUT | /merchant/intention/{id}/cancel | 取消按钮 |
| 发起审批 | POST | /workflow/instance/start | 提交审批 |
| 查询审批状态 | GET | /workflow/instance/check-running | 检查进行中审批 |
| 审批记录 | GET | /workflow/instance/{id}/records | 查看审批进度 |
| 资产详情 | GET | /merchant/workbench/asset/{assetId} | 面板详情（已有） |
| 生命周期 | GET | /merchant/workbench/lifecycle/{assetId} | 时间轴（已有） |

### 需新增API（2个）

| 操作 | HTTP | 端点 | 用途 |
|------|------|------|------|
| 商户进场 | POST | /merchant/workbench/asset/{id}/enter | 更新铺位状态为RENTED |
| 商户退场 | POST | /merchant/workbench/asset/{id}/exit | 更新铺位状态为AVAILABLE |

---

## 8. 数据刷新策略

```
用户执行操作 → API调用成功 →
  ├── 无审批路径:
  │   1. 刷新资产详情 (getAssetDetail)
  │   2. 刷新生命周期 (getLifecycleData)
  │   3. 刷新洽谈记录 (getNegotiationRecords)
  │   4. 刷新审批状态 (checkRunningProcess)
  │   5. 刷新楼层数据 (loadFloorAssets) → Canvas颜色更新
  │   6. 关闭弹窗 + 提示"操作成功"
  │
  └── 审批路径:
      1. 刷新审批状态 (checkRunningProcess) → 面板显示"审批中"
      2. 保持 Canvas 颜色不变（审批通过后由回调触发更新）
      3. 关闭弹窗 + 提示"已提交审批"

审批通过回调 → BusinessCallback.onApproved() →
  1. 更新业务数据
  2. 下次用户打开面板时自动加载最新数据
```
