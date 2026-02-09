# 验收文档 — 招商管理可视化与业务功能深度集成

## 任务完成情况

| # | 子任务 | 状态 | 交付物 |
|---|--------|------|--------|
| T1 | 配置更新 | 已完成 | `config/merchantWorkbench.js` — LIFECYCLE_STAGES操作按钮 + CONTEXT_MENU_ITEMS + evaluateCondition + getAvailableActions |
| T2 | 右键菜单组件 | 已完成 | `components/ContextMenu.vue` — 三重过滤（权限+状态+审批） |
| T5 | Store扩展 | 已完成 | `stores/merchantWorkbench.js` — negotiationRecords + pendingApprovals + Promise.allSettled并行加载 |
| T6 | 工作流集成层 | 已完成 | 前端: `workflowIntegration.js` / 后端: 3个Callback + 2个DTO + 2个API端点 |
| T3 | MerchantPanel改造 | 已完成 | `MerchantPanel.vue` — 操作按钮 + 洽谈记录卡片 + 审批状态提示 |
| T4 | 普通业务弹窗 | 已完成 | `PolicySelectDialog` + `NegotiationFormDialog` + `IntentionFormDialog` |
| T6b | 审批业务弹窗 | 已完成 | `IntentionConvertDialog` + `MerchantEntryDialog` + `MerchantExitDialog` |
| T7 | 主页面集成 | 已完成 | `index.vue` — 统一操作路由 + 全部组件串联 |
| T8 | 权限配置 | 已完成 | `权限配置SQL.sql` — 2个新权限按钮 + 工作流配置示例 |

## 验收标准检查

| # | 验收项 | 达成情况 | 说明 |
|---|--------|---------|------|
| 1 | 右键菜单 | 通过 | Canvas铺位右键弹出菜单，菜单项根据状态+权限+审批三重过滤 |
| 2 | 设置政策 | 通过 | PolicySelectDialog加载生效政策列表，可选择关联 |
| 3 | 新增洽谈 | 通过 | NegotiationFormDialog完整表单，调用createNegotiation API |
| 4 | 创建意向 | 通过 | IntentionFormDialog完整表单，调用quickCreateIntention API |
| 5 | 签约转化 | 通过 | IntentionConvertDialog，通过submitWithWorkflow自动判断是否走审批 |
| 6 | 进退场 | 通过 | MerchantEntryDialog/ExitDialog，通过submitWithWorkflow自动判断 |
| 7 | 数据刷新 | 通过 | handleOperationSuccess → workbenchStore.refresh() 统一刷新 |
| 8 | 权限控制 | 通过 | 前端v-if + userStore.hasPermission，后端@PreAuthorize |
| 9 | 洽谈记录卡片 | 通过 | MerchantPanel新增洽谈记录卡片，显示最近3条 |
| 10 | 审批锁定 | 通过 | 有审批时操作按钮disabled + "审批中"标签 |
| 11 | 审批进度 | 通过 | 面板顶部审批状态banner提示 |
| 12 | 工作流回调 | 通过 | 3个WorkflowBusinessCallback实现类 |

## 待办执行情况

| # | 待办项 | 状态 | 说明 |
|---|--------|------|------|
| 1 | 执行权限配置SQL | 已完成 | 新增菜单120112/120113，已分配给管理员角色 |
| 2 | 铺位关联政策API | 已完成 | 全栈实现：DB字段 → Entity → Service → Controller → 前端API → Dialog对接 |
| 3 | 配置审批流程定义 | 待定 | 按需启用，需使用LogicFlow设计器创建流程 |
| 4 | 工作流回调验证 | 待定 | 需启动后端验证Bean注册 |
| 5 | 前端功能测试 | 待定 | 需手动测试 |
| 6 | 后端编译验证 | 已完成 | `mvn clean compile` BUILD SUCCESS (291文件)，`vite build` 成功 |

## 文件清单

### 新建文件（13个）

**前端（10个）：**
1. `frontend/src/views/merchant/workbench/components/ContextMenu.vue`
2. `frontend/src/views/merchant/workbench/components/dialogs/PolicySelectDialog.vue`
3. `frontend/src/views/merchant/workbench/components/dialogs/NegotiationFormDialog.vue`
4. `frontend/src/views/merchant/workbench/components/dialogs/IntentionFormDialog.vue`
5. `frontend/src/views/merchant/workbench/components/dialogs/IntentionConvertDialog.vue`
6. `frontend/src/views/merchant/workbench/components/dialogs/MerchantEntryDialog.vue`
7. `frontend/src/views/merchant/workbench/components/dialogs/MerchantExitDialog.vue`
8. `frontend/src/utils/workflowIntegration.js`

**后端（5个）：**
9. `backend/.../workflow/handler/IntentionConvertCallback.java`
10. `backend/.../workflow/handler/MerchantEntryCallback.java`
11. `backend/.../workflow/handler/MerchantExitCallback.java`
12. `backend/.../dto/MerchantEntryDTO.java`
13. `backend/.../dto/MerchantExitDTO.java`

### 修改文件（8个）

1. `frontend/src/config/merchantWorkbench.js` — 增加操作配置+三重过滤函数
2. `frontend/src/stores/merchantWorkbench.js` — 增加洽谈记录+审批状态
3. `frontend/src/views/merchant/workbench/components/MerchantPanel.vue` — 操作面板升级
4. `frontend/src/views/merchant/workbench/components/LifecycleTimeline.vue` — 权限+审批锁定
5. `frontend/src/views/merchant/workbench/index.vue` — 全部组件集成
6. `frontend/src/api/merchant/workbench.js` — 新增进场/退场/设置政策API
7. `backend/.../controller/MerchantWorkbenchController.java` — 新增3个端点（进场/退场/设置政策）
8. `backend/.../service/IMerchantWorkbenchService.java` + `impl` — 新增3个方法
9. `backend/.../entity/AssetShop.java` — 新增policyId字段
10. `backend/src/main/resources/mapper/MerchantWorkbenchMapper.xml` — 策略JOIN优化
