# 待办事项 — 招商管理可视化与业务功能深度集成

## 已完成 ✅

### 1. ✅ 执行权限配置SQL
- 已在数据库中执行INSERT语句，新增 `merchant:workbench:enter`（菜单ID: 120112）和 `merchant:workbench:exit`（菜单ID: 120113）
- 已为管理员角色（role_id=1）分配权限

### 2. ✅ 铺位关联政策API
- 数据库：`asset_shop` 表新增 `policy_id` 字段（BIGINT NULL）
- 后端：`AssetShop` 实体新增 `policyId` 字段
- 后端：`IMerchantWorkbenchService` + `MerchantWorkbenchServiceImpl` 新增 `setAssetPolicy` 方法
- 后端：`MerchantWorkbenchController` 新增 `POST /merchant/workbench/asset/{assetId}/policy` 端点
- 前端：`workbench.js` 新增 `setAssetPolicy(assetId, policyId)` API
- 前端：`PolicySelectDialog.vue` 已对接真实API
- Mapper：`MerchantWorkbenchMapper.xml` 更新策略JOIN逻辑（优先使用 policy_id，回退到 business_type_id）

### 6. ✅ 后端编译验证
- `mvn clean compile` — 291个源文件编译成功（BUILD SUCCESS）
- `vite build` — 前端构建成功（built in 32.44s）

## 待办（按需操作）

### 3. 配置审批流程定义（按需启用）
如果需要签约转化、进场、退场走审批流程：
1. 在 工作流管理 > 流程定义 中，使用LogicFlow设计器创建审批流程
2. 取消注释 `权限配置SQL.sql` 中的 `wf_business_process` INSERT语句
3. 将 `process_definition_key` 替换为实际创建的流程定义key

### 4. 工作流回调验证
**需验证：** 3个WorkflowBusinessCallback实现类注册是否生效
- `IntentionConvertCallback` (businessType: INTENTION_CONVERT)
- `MerchantEntryCallback` (businessType: MERCHANT_ENTRY)
- `MerchantExitCallback` (businessType: MERCHANT_EXIT)

**验证方法：** 启动后端服务后，查看Spring容器日志确认这3个Bean已注册

### 5. 前端功能测试清单
- [ ] 选中铺位 → 右键菜单显示，菜单项根据铺位状态动态变化
- [ ] 面板操作按钮 → 各弹窗正常打开和提交
- [ ] 生命周期阶段按钮 → 对应操作弹窗打开
- [ ] 审批锁定 → 有进行中审批时，workflow操作按钮禁用
- [ ] 操作成功后 → 面板和Canvas颜色自动刷新
- [ ] 无权限时 → 操作按钮不显示

### 招商经理角色权限分配
- 当前新增权限仅分配给了管理员角色
- 如需招商经理也能使用进场/退场功能，需在 **系统管理 > 角色管理** 中为招商经理角色勾选：
  - 商户进场（merchant:workbench:enter）
  - 商户退场（merchant:workbench:exit）
