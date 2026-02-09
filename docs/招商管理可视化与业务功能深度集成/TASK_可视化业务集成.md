# 原子化任务文档 - 招商管理可视化与业务功能深度集成

## 任务依赖图

```mermaid
graph LR
    T1[T1: 配置更新<br>生命周期+菜单+权限] --> T3
    T2[T2: 右键菜单组件<br>ContextMenu.vue] --> T7
    T3[T3: MerchantPanel改造<br>操作面板+审批状态] --> T7
    T4[T4: 普通业务弹窗<br>政策/洽谈/意向] --> T7
    T5[T5: Store扩展<br>洽谈+审批状态] --> T3
    T5 --> T4
    T6[T6: 工作流集成层<br>工具函数+回调] --> T6b
    T6b[T6b: 审批业务弹窗<br>转化/进场/退场] --> T7
    T7[T7: 主页面集成<br>index.vue串联] --> T8
    T8[T8: 权限配置<br>sys_menu+流程定义] --> T9
    T9[T9: 验证测试<br>端到端验证]
```

## 并行关系

- **第一批（可并行）**: T1, T2, T5, T6
- **第二批（可并行）**: T3(依赖T1,T5), T4(依赖T5), T6b(依赖T6)
- **第三批**: T7（依赖T2, T3, T4, T6b）
- **第四批**: T8（依赖T7，需数据库操作）
- **第五批**: T9（依赖T8）

---

## T1: 配置更新 — 生命周期操作 + 右键菜单 + 权限标识

**目标**: 更新 merchantWorkbench.js，为各生命周期阶段添加操作配置，新增右键菜单配置和动态菜单计算函数

**输入契约**:
- 文件: `frontend/src/config/merchantWorkbench.js`
- 现状: LIFECYCLE_STAGES 仅"招商执行"阶段有1个action

**输出契约**:
- LIFECYCLE_STAGES 各阶段按设计文档添加 actions 配置
  - 每个action增加 `permission` 字段对接 v-hasPermi
  - 需审批操作增加 `workflow: true` 和 `businessType` 标记
- 新增 `CONTEXT_MENU_ITEMS` 常量：定义右键菜单配置
  - 每项包含: label, action, icon, permission, group, condition(可选), workflow(可选)
- 新增 `getAvailableActions(assetDetail, pendingApprovals)` 函数
  - 三重过滤: 业务状态 + 权限 + 审批状态
  - 返回过滤后的可用操作数组

**验收标准**:
- 配置文件语法正确，无编译错误
- 权限标识与现有模块一致（`merchant:policy:add` 等）
- 新增进退场权限标识: `merchant:workbench:enter`, `merchant:workbench:exit`
- workflow标记的操作覆盖: 签约转化、商户进场、商户退场

---

## T2: 右键菜单组件 — ContextMenu.vue

**目标**: 新建 Canvas 铺位右键上下文菜单组件

**输入契约**:
- T1 中的 CONTEXT_MENU_ITEMS 配置和 getAvailableActions 函数
- assetDetail 对象数据结构
- pendingApprovals 审批状态数据

**输出契约**:
- 文件: `frontend/src/views/merchant/workbench/components/ContextMenu.vue`
- Props: visible, position({x,y}), assetDetail, pendingApprovals
- Events: @action(actionType), @close
- 特性:
  - 调用 getAvailableActions() 动态计算显示项
  - 分组显示（divider分隔）
  - 有审批进行中的操作显示"审批中"标签并禁用
  - 无权限的菜单项不渲染
  - 点击菜单外区域自动关闭（v-click-outside 或 document 监听）

**验收标准**:
- 菜单在鼠标位置准确显示
- 空置铺位: 显示"设置政策/新增洽谈/创建意向"
- 有意向铺位: 显示"签约转化/取消意向"
- 已签约铺位: 显示"商户进场"
- 已入驻铺位: 显示"商户退场"
- 审批中操作: 显示但灰色禁用

---

## T3: MerchantPanel 改造 — 操作面板 + 审批状态

**目标**: 将只读面板升级为操作面板，增加操作按钮、洽谈记录卡片、审批状态徽标

**输入契约**:
- 文件: `frontend/src/views/merchant/workbench/components/MerchantPanel.vue`
- T1 配置更新
- T5 Store 扩展后的数据（negotiationRecords, pendingApprovals）

**输出契约**:

1. **招商政策卡片改造**:
   - 有政策: 显示信息 + `v-hasPermi="'merchant:policy:add'"` [变更政策] 按钮
   - 无政策: el-empty + [去设置] 引导按钮

2. **意向信息卡片改造**:
   - 有意向: 显示信息 + [签约转化] / [取消意向] 按钮（权限控制）
   - 审批中: 显示 ApprovalStatusBadge 组件 + 禁用操作按钮
   - 无意向: el-empty + [创建意向] 引导按钮

3. **新增洽谈记录卡片**:
   - v-hasPermi 控制 [新增洽谈] 按钮
   - 显示最近3条洽谈记录（从Store获取）
   - 空态: [新增洽谈] 引导

4. **新增 ApprovalStatusBadge.vue**:
   - Props: approvals(Array)
   - 显示: "⏳ 审批中 - 签约转化审批 - 当前节点: XX"
   - [查看进度] 按钮 → 打开审批历史（复用现有 ApprovalHistory 组件）

5. **LifecycleTimeline.vue 改造**:
   - 各阶段操作按钮增加 v-hasPermi 权限控制
   - 有审批的阶段显示审批状态
   - 审批进行中时操作按钮禁用

6. **emit 统一**: 所有操作通过 `emit('action', { type, data })` 向外传递

**验收标准**:
- 各卡片操作按钮正确显示，受权限控制
- 审批状态正确展示（有审批时显示徽标）
- 审批进行中时相关按钮禁用
- 洽谈记录卡片显示最近3条记录

---

## T4: 普通业务弹窗 — 政策选择 / 洽谈记录 / 创建意向

**目标**: 创建3个无需审批的业务操作弹窗

**输入契约**:
- 各弹窗所需的API（见设计文档接口清单）
- T5 Store数据获取能力

### T4.1 PolicySelectDialog.vue

```
目的: 为铺位关联招商政策
API: GET /merchant/policy/active → 获取可用政策列表
展示: 表格/列表（政策名称/业态/标准租金/物业费）
操作: 选中一条 → 确认关联
提交: 更新铺位的业态关联（通过资产编辑API或后端新增关联逻辑）
```

### T4.2 NegotiationFormDialog.vue

```
目的: 为当前铺位记录洽谈
API: POST /merchant/negotiation/create
预填: assetId
表单:
  - merchantId: 商户选择（el-select, GET /merchant/info/list 加载）
  - negotiationType: 洽谈类型（el-select: 首次洽谈/回访/重点跟进）
  - negotiationContent: 洽谈内容（el-input textarea）
  - result: 洽谈结果（el-select: 意向达成/继续跟进/暂缓/放弃）
  - nextFollowDate: 下次跟进日期（el-date-picker）
  - remark: 备注（el-input textarea）
验证: merchantId 必填, negotiationContent 必填
```

### T4.3 IntentionFormDialog.vue

```
目的: 为当前铺位创建招商意向
API: POST /merchant/intention/create
预填: assetId
表单:
  - merchantId: 商户选择（el-select）
  - brandId: 品牌选择（联动，根据 merchantId 筛选 GET /merchant/brand/list）
  - proposedRent: 拟议租金（el-input-number）
  - intentionDate: 意向日期（el-date-picker, 默认今天）
  - expectedStartDate: 预计进场日期（el-date-picker）
  - remark: 备注
验证: merchantId, proposedRent 必填
```

**输出契约**:
- 3个Vue组件在 `components/dialogs/` 目录
- v-model 控制显示
- props: assetId, assetName（预填上下文）
- emit: @success（操作成功通知父组件）

**验收标准**:
- 表单验证正确（必填字段提示）
- API调用成功后 emit success
- 加载状态（提交中按钮 loading）
- 弹窗正常打开/关闭

---

## T5: Store 扩展 — 洽谈记录 + 审批状态

**目标**: 扩展 merchantWorkbench Store，增加洽谈记录、审批状态的加载

**输入契约**:
- 文件: `frontend/src/stores/merchantWorkbench.js`
- API: `GET /merchant/negotiation/page`, `GET /workflow/instance/check-running`

**输出契约**:

1. 新增 state:
   ```javascript
   negotiationRecords: [],   // 当前铺位最近洽谈记录
   pendingApprovals: [],     // 当前铺位进行中的审批
   ```

2. 新增 actions:
   ```javascript
   async loadNegotiationRecords(assetId) { ... }  // 加载最近3条洽谈
   async loadPendingApprovals(assetId) { ... }     // 检查进行中审批
   ```

3. 修改 selectAsset():
   - 并行加载: 详情 + 生命周期 + 洽谈记录 + 审批状态

4. 修改 refresh():
   - 同步刷新所有关联数据（包括审批状态）

**验收标准**:
- selectAsset 后 negotiationRecords 有数据（API有返回时）
- selectAsset 后 pendingApprovals 正确反映审批状态
- refresh 后所有数据同步更新

---

## T6: 工作流集成层 — 工具函数 + 后端回调

**目标**: 创建前端工作流提交工具函数和后端审批回调类

**输入契约**:
- 现有 `frontend/src/api/workflow/instance.js` API
- 现有 `WorkflowBusinessCallback` 接口
- `IWorkflowService` 服务层

**输出契约**:

### 前端

- 文件: `frontend/src/utils/workflowIntegration.js`
- 函数: `submitWithWorkflow({ businessType, businessId, businessTitle, directAction, variables })`
  - 自动检查是否有审批流程配置
  - 有审批: 调 `startProcess()` → 返回 `{ needApproval: true, processInstanceId }`
  - 无审批: 调 `directAction()` → 返回 `{ needApproval: false }`
  - 重复审批保护: 检查是否已有进行中审批

### 后端

- 文件: `backend/.../callback/IntentionConvertCallback.java`
  - businessType: `INTENTION_CONVERT`
  - onApproved: 调用 `intentionService.convertToContract(businessId)`
  - onRejected: 恢复意向状态为 ACTIVE

- 文件: `backend/.../callback/MerchantEntryCallback.java`
  - businessType: `MERCHANT_ENTRY`
  - onApproved: 更新铺位状态为 RENTED

- 文件: `backend/.../callback/MerchantExitCallback.java`
  - businessType: `MERCHANT_EXIT`
  - onApproved: 更新铺位状态为 AVAILABLE + 关闭相关意向

### 后端API新增

- `POST /merchant/workbench/asset/{id}/enter` — 商户进场
  - `@RequirePermission(permissions = {"merchant:workbench:enter"})`
  - 接收 MerchantEntryDTO (entryDate, remark)
  - 更新 asset_shop.status = 'RENTED'

- `POST /merchant/workbench/asset/{id}/exit` — 商户退场
  - `@RequirePermission(permissions = {"merchant:workbench:exit"})`
  - 接收 MerchantExitDTO (exitDate, exitReason, remark)
  - 更新 asset_shop.status = 'AVAILABLE'

**验收标准**:
- submitWithWorkflow 可正确判断审批路径
- 有审批: 流程实例创建成功
- 无审批: 直接执行业务成功
- Callback 注册为 Spring Bean，businessType 匹配正确
- 进退场API权限校验正确

---

## T6b: 审批业务弹窗 — 签约转化 / 商户进场 / 商户退场

**目标**: 创建3个需对接工作流的业务弹窗

**输入契约**:
- T6 中的 `submitWithWorkflow` 工具函数
- 各弹窗所需API

### T6b.1 IntentionConvertDialog.vue

```
目的: 意向签约转化
展示: 当前意向摘要（商户/品牌/租金/铺位）
操作: 确认转化（二次确认）
提交: submitWithWorkflow({
  businessType: 'INTENTION_CONVERT',
  businessId: intentionId,
  directAction: () => convertToContract(intentionId)
})
```

### T6b.2 MerchantEntryDialog.vue

```
目的: 商户进场确认
前置: 铺位已签约(CONVERTED)
表单: entryDate(进场日期), remark(备注)
提交: submitWithWorkflow({
  businessType: 'MERCHANT_ENTRY',
  businessId: assetId,
  directAction: () => merchantEnter(assetId, formData)
})
```

### T6b.3 MerchantExitDialog.vue

```
目的: 商户退场
前置: 铺位已入驻(RENTED)
表单: exitDate(退场日期), exitReason(退场原因: 合约到期/提前解约/违约), remark(备注)
提交: submitWithWorkflow({
  businessType: 'MERCHANT_EXIT',
  businessId: assetId,
  directAction: () => merchantExit(assetId, formData)
})
```

**输出契约**:
- 3个Vue组件在 `components/dialogs/` 目录
- 成功后根据 needApproval 显示不同提示
- emit: @success

**验收标准**:
- 有审批流程: 提示"已提交审批"
- 无审批流程: 直接执行并提示"操作成功"
- 重复提交保护（已有审批进行中时提示）

---

## T7: 主页面集成 — index.vue 串联

**目标**: 在 workbench/index.vue 中集成右键菜单和所有弹窗

**输入契约**:
- T2: ContextMenu
- T3: MerchantPanel (改造后)
- T4: 3个普通弹窗
- T6b: 3个审批弹窗
- T5: Store

**输出契约**:
- 导入所有新组件
- Canvas 右键事件 → 确定是否点击了铺位 → 打开 ContextMenu
- ContextMenu @action / MerchantPanel @action → 统一路由到对应 Dialog
- 统一 handleAction(actionType, actionData) 路由函数:
  ```javascript
  const handleAction = ({ type, data }) => {
    switch(type) {
      case 'SET_POLICY':       policyDialogVisible.value = true; break
      case 'ADD_NEGOTIATION':  negotiationDialogVisible.value = true; break
      case 'CREATE_INTENTION': intentionDialogVisible.value = true; break
      case 'CONVERT_CONTRACT': convertDialogVisible.value = true; break
      case 'MERCHANT_ENTER':   entryDialogVisible.value = true; break
      case 'MERCHANT_EXIT':    exitDialogVisible.value = true; break
    }
  }
  ```
- 所有 Dialog @success → store.refresh() → Canvas/面板刷新

**验收标准**:
- 右键铺位正确显示菜单
- 所有操作路径畅通（菜单→弹窗→提交→刷新）
- 面板操作路径畅通（按钮→弹窗→提交→刷新）
- 无组件导入遗漏

---

## T8: 权限配置 — sys_menu + 工作流程定义

**目标**: 在数据库中配置新增的权限和审批流程

**输出契约**:

### 权限配置 SQL

```sql
-- 在招商工作台菜单下新增按钮权限
INSERT INTO sys_menu (menu_name, parent_id, perms, menu_type, order_num)
VALUES ('商户进场', <workbench_menu_id>, 'merchant:workbench:enter', 'F', 10);

INSERT INTO sys_menu (menu_name, parent_id, perms, menu_type, order_num)
VALUES ('商户退场', <workbench_menu_id>, 'merchant:workbench:exit', 'F', 11);
```

### 工作流程定义

- 在工作流设计器中创建3个审批流程模板:
  1. `INTENTION_CONVERT` — 意向签约转化审批
  2. `MERCHANT_ENTRY` — 商户进场审批
  3. `MERCHANT_EXIT` — 商户退场审批

- 在 `wf_business_process` 中注册业务-流程映射

**验收标准**:
- admin角色自动拥有新增权限（通过 `*:*:*`）
- 招商经理角色可配置进退场权限
- 审批流程可在工作流设计器中查看和修改

---

## T9: 验证测试 — 端到端验证

**测试场景**:

| # | 场景 | 操作路径 | 预期结果 |
|---|------|---------|---------|
| 1 | 右键设置政策 | 右键铺位 → 设置政策 → 选择 → 确认 | 政策卡片显示信息 |
| 2 | 面板新增洽谈 | 点击铺位 → 洽谈卡片[+] → 填写 → 提交 | 洽谈列表新增记录 |
| 3 | 创建意向 | 点击铺位 → 意向卡片[创建] → 填写 → 提交 | Canvas颜色变化 |
| 4 | 签约转化(无审批) | 有意向铺位 → [签约转化] → 确认 | 直接转化成功 |
| 5 | 签约转化(有审批) | 有意向铺位 → [签约转化] → 确认 | 提示"已提交审批" + 面板显示"审批中" |
| 6 | 商户进场 | 已签约铺位 → 右键进场 → 填写 → 确认 | 状态变RENTED或提交审批 |
| 7 | 商户退场 | 已入驻铺位 → 右键退场 → 填写 → 确认 | 状态变AVAILABLE或提交审批 |
| 8 | 权限控制 | 无权限用户查看面板 | 操作按钮不显示 |
| 9 | 审批锁定 | 有审批进行中的铺位 | 相关操作按钮禁用 |
| 10 | 审批进度查看 | 面板审批徽标 → [查看进度] | 显示审批历史时间轴 |

**验收标准**:
- 所有场景可执行
- 前端无控制台报错
- 权限校验前后端一致
- 工作流路径正确（有审批走审批，无审批直接执行）
- 数据操作后 Canvas 和面板同步刷新
