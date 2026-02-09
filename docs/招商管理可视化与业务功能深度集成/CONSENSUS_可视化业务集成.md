# 共识文档 - 招商管理可视化与业务功能深度集成

## 1. 明确需求描述

将招商工作台从只读展示升级为操作中心，用户在可视化平面图中点击铺位后，可以直接在工作台界面内完成以下业务操作：

1. **设置招商政策** — 为铺位关联/变更招商政策
2. **新增洽谈记录** — 记录与潜在商户的洽谈情况
3. **创建招商意向** — 对铺位创建招商意向
4. **意向签约转化** — 将意向转化为合同（调用现有API）
5. **进退场处理** — 商户进场确认和退场处理
6. **查看关联数据** — 快速查看该铺位所有关联的政策/洽谈/意向记录

## 2. 技术实现方案

### 2.1 交互设计方案

```
┌──────────────────────────────────────────────────────────┐
│ LayerToolbar (楼层选择 / 图层切换 / 筛选)                  │
├──────────┬───────────────────────────┬───────────────────┤
│          │                           │ MerchantPanel     │
│ Legend   │    Canvas 画布             │ ┌───────────────┐ │
│ Panel    │                           │ │ 基本信息 [编辑]│ │
│          │    [右键菜单]              │ ├───────────────┤ │
│          │    ┌──────────┐           │ │ 招商政策 [设置]│ │
│          │    │ 设置政策  │           │ ├───────────────┤ │
│          │    │ 新增洽谈  │           │ │ 意向信息 [+]  │ │
│          │    │ 创建意向  │           │ ├───────────────┤ │
│          │    │ 签约转化  │           │ │ 洽谈记录 [+]  │ │
│          │    │ 进场/退场 │           │ ├───────────────┤ │
│          │    └──────────┘           │ │ 生命周期       │ │
│          │                           │ │ [各阶段操作]   │ │
│          │                           │ └───────────────┘ │
├──────────┴───────────────────────────┴───────────────────┤
│ StatisticsCharts (可折叠)                                 │
└──────────────────────────────────────────────────────────┘
```

### 2.2 核心改造点

#### A. MerchantPanel 升级（右侧面板）

**当前状态：** 4张只读信息卡片 + 生命周期时间轴
**改造目标：** 每张卡片增加操作按钮，信息+操作一体化

| 卡片 | 现有内容 | 新增操作 |
|------|---------|---------|
| 基本信息 | 编码/面积/状态/业态 | 无（资产基础信息不在此修改） |
| 招商政策 | 政策名/标准租金/物业费 | **[设置政策]** 按钮 → PolicySelectDialog |
| 意向信息 | 状态/商户/品牌/租金/洽谈次数 | **[创建意向]** / **[签约转化]** / **[取消意向]** |
| 洽谈记录 | （新增卡片） | **[新增洽谈]** 按钮 + 最近3条洽谈记录列表 |
| 生命周期 | 7阶段时间轴 | 每个IN_PROGRESS阶段增加上下文操作按钮 |

#### B. 右键菜单（ContextMenu）

Canvas 铺位右键弹出菜单，提供快捷操作入口：

```javascript
const contextMenuItems = [
  { label: '设置招商政策', icon: 'Tickets',     action: 'SET_POLICY',       permission: 'merchant:policy:add' },
  { label: '新增洽谈记录', icon: 'ChatDotRound', action: 'ADD_NEGOTIATION',  permission: 'merchant:negotiation:add' },
  { label: '创建招商意向', icon: 'Plus',         action: 'CREATE_INTENTION', permission: 'merchant:intention:add' },
  { divider: true },
  { label: '意向签约转化', icon: 'Document',     action: 'CONVERT_CONTRACT', permission: 'merchant:intention:edit', condition: 'hasActiveIntention' },
  { label: '取消意向',     icon: 'Close',        action: 'CANCEL_INTENTION', permission: 'merchant:intention:edit', condition: 'hasActiveIntention' },
  { divider: true },
  { label: '商户进场',     icon: 'Upload',       action: 'MERCHANT_ENTER',   condition: 'isConverted' },
  { label: '商户退场',     icon: 'Download',     action: 'MERCHANT_EXIT',    condition: 'isRented' },
]
```

菜单项根据铺位当前状态动态显示/隐藏（condition字段控制）。

#### C. 业务操作弹窗

| 弹窗组件 | 触发方式 | 调用API | 核心字段 |
|---------|---------|---------|---------|
| PolicySelectDialog | 卡片[设置政策] / 右键 | `GET /merchant/policy/active` + 关联更新 | 选择已有政策关联到铺位 |
| NegotiationFormDialog | 卡片[新增洽谈] / 右键 | `POST /merchant/negotiation/create` | 商户、洽谈类型、内容、结果、下次跟进日期 |
| IntentionFormDialog | 卡片[创建意向] / 右键 | `POST /merchant/intention/create` | 商户、品牌、拟议租金、意向日期 |
| IntentionConvertDialog | 卡片[签约转化] / 右键 | `PUT /merchant/intention/{id}/convert` | 确认转化 |
| MerchantEntryDialog | 右键[商户进场] | 更新铺位状态 | 进场日期、备注 |
| MerchantExitDialog | 右键[商户退场] | 更新铺位状态 | 退场日期、退场原因 |

#### D. 生命周期操作增强

为每个IN_PROGRESS阶段配置上下文操作按钮：

```javascript
// config/merchantWorkbench.js 更新
LIFECYCLE_STAGES = [
  { key: 'ASSET_SETUP',         actions: [] },  // 资产管理模块负责
  { key: 'BUSINESS_PLANNING',   actions: [{ label: '设置政策', action: 'SET_POLICY' }] },
  { key: 'MERCHANT_EXECUTION',  actions: [
    { label: '新增洽谈', action: 'ADD_NEGOTIATION' },
    { label: '创建意向', action: 'CREATE_INTENTION' }
  ]},
  { key: 'CONTRACT_SIGNED',     actions: [{ label: '签约转化', action: 'CONVERT_CONTRACT' }] },
  { key: 'BILLING_PAYMENT',     actions: [] },  // 预留
  { key: 'OPERATION_MGMT',      actions: [
    { label: '商户进场', action: 'MERCHANT_ENTER' },
    { label: '商户退场', action: 'MERCHANT_EXIT' }
  ]},
  { key: 'CONTRACT_RENEWAL',    actions: [] },  // 预留
]
```

### 2.3 数据刷新策略

```
用户执行操作 → API调用成功 →
  1. 刷新资产详情 (getAssetDetail)
  2. 刷新生命周期 (getLifecycleData)
  3. 刷新楼层数据 (loadFloorAssets) → Canvas颜色更新
  4. 关闭弹窗 + 提示成功
```

## 3. 验收标准

| # | 验收项 | 标准 |
|---|--------|------|
| 1 | 右键菜单 | Canvas铺位右键弹出菜单，菜单项根据铺位状态动态显示 |
| 2 | 设置政策 | 可选择已有生效政策关联到铺位，保存后政策卡片显示关联信息 |
| 3 | 新增洽谈 | 可填写洽谈表单并保存，面板显示最新洽谈记录 |
| 4 | 创建意向 | 可创建意向，保存后意向卡片和Canvas颜色同步更新 |
| 5 | 签约转化 | 有活跃意向时可执行签约转化，铺位状态变为"已签约" |
| 6 | 进退场 | 已签约铺位可执行进场/退场操作 |
| 7 | 数据刷新 | 任何操作成功后，面板和Canvas自动刷新 |
| 8 | 权限控制 | 操作按钮受权限控制，无权限时不显示 |
| 9 | 洽谈记录卡片 | 面板新增洽谈记录卡片，显示最近3条记录 |

## 4. 权限管控（无缝衔接现有体系）

### 双层权限架构
- **后端**：`@RequirePermission` 自定义AOP → `PermissionAspect` 拦截校验
- **前端**：`v-hasPermi` 指令 → `userStore.permissions` 匹配 → 无权限则移除DOM
- **权限格式**：`模块:资源:操作`（如 `merchant:policy:add`）

### 权限控制策略
- 面板操作按钮、右键菜单项全部通过 `v-hasPermi` 控制可见性
- 后端API端点通过 `@RequirePermission` 二次校验
- 仅新增2个权限标识：`merchant:workbench:enter`（进场）、`merchant:workbench:exit`（退场）
- 其余全部复用现有模块权限（policy:add, negotiation:add, intention:add/edit 等）

### 菜单项三重过滤
1. **权限过滤** — 用户无权限的操作不渲染
2. **状态过滤** — 根据铺位当前状态动态显示（空置/有意向/已签约/已入驻）
3. **审批过滤** — 有进行中审批时，相关操作禁用并显示"审批中"

## 5. 工作流集成（对接现有工作流底座）

### 集成原则
- 系统已有完整的轻量级工作流引擎（LogicFlow + WorkflowBusinessCallback）
- 签约转化、商户进场、商户退场等关键业务操作**预留工作流审批能力**
- 采用**"可配置审批"模式**：是否走审批由 `wf_business_process` 表配置决定
- 未配置审批流程时直接执行，配置后自动走审批

### 需接入工作流的操作

| 操作 | businessType | 审批模式 | 回调行为 |
|------|-------------|---------|---------|
| 意向签约转化 | `INTENTION_CONVERT` | 可配置 | 通过→执行转化，驳回→恢复ACTIVE |
| 商户进场 | `MERCHANT_ENTRY` | 可配置 | 通过→状态改RENTED |
| 商户退场 | `MERCHANT_EXIT` | 可配置 | 通过→状态改AVAILABLE+关闭意向 |

### 技术实现
- **前端**：统一工具函数 `submitWithWorkflow()` — 自动判断是否走审批
- **后端**：3个 `WorkflowBusinessCallback` 实现类 — 审批通过/驳回回调
- **面板**：新增 `ApprovalStatusBadge` 组件 — 展示审批进度
- **防重**：提交前检查是否已有进行中审批，审批中时禁用相关操作按钮

## 6. 技术约束

1. **最少新增后端端点** — 仅新增2个（进场/退场），其余复用现有107个API
2. **前端弹窗组件** — 新建6个弹窗 + 1个审批徽标组件（workbench/components/dialogs/）
3. **右键菜单组件** — 新建1个 ContextMenu.vue 组件
4. **工作流集成工具** — 新建1个 workflowIntegration.js 工具函数
5. **后端回调** — 新建3个 WorkflowBusinessCallback 实现类
6. **配置驱动** — 操作按钮通过 merchantWorkbench.js 配置管理，标记 workflow/permission
7. **权限一致** — 复用现有权限体系（v-hasPermi + @RequirePermission）

## 7. 验收标准（更新）

| # | 验收项 | 标准 |
|---|--------|------|
| 1 | 右键菜单 | Canvas铺位右键弹出菜单，菜单项根据**状态+权限+审批**三重过滤 |
| 2 | 设置政策 | 可选择已有生效政策关联到铺位，保存后政策卡片显示关联信息 |
| 3 | 新增洽谈 | 可填写洽谈表单并保存，面板显示最新洽谈记录 |
| 4 | 创建意向 | 可创建意向，保存后意向卡片和Canvas颜色同步更新 |
| 5 | 签约转化 | 无审批→直接转化；有审批→提交审批并显示"审批中" |
| 6 | 进退场 | 无审批→直接执行；有审批→提交审批 |
| 7 | 数据刷新 | 任何操作成功后，面板和Canvas自动刷新 |
| 8 | 权限控制 | 前端v-hasPermi隐藏按钮 + 后端@RequirePermission拦截请求 |
| 9 | 洽谈记录卡片 | 面板新增洽谈记录卡片，显示最近3条记录 |
| 10 | 审批锁定 | 有进行中审批时，相关操作按钮禁用并显示审批状态 |
| 11 | 审批进度 | 面板可查看审批进度（复用现有 ApprovalHistory 组件） |
| 12 | 工作流回调 | 审批通过/驳回后业务状态正确更新 |
