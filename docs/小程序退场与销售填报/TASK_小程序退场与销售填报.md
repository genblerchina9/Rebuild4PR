# TASK - 小程序退场协调与销售填报（含商户身份体系）

## 任务依赖图

```mermaid
graph TD
    T1[T1: DB变更 + 角色权限初始化] --> T2[T2: MerchantAccountService 自动开户]
    T1 --> T3[T3: 通知模板注册]
    T2 --> T4[T4: 合同生效触发开户集成]
    T2 --> T5[T5: 用户信息接口扩展]
    T3 --> T6[T6: MobileTerminationController]
    T3 --> T7[T7: MobileSalesReportController]
    T4 --> T8[T8: 退场/销售/开业通知触发集成]
    T6 --> T8
    T7 --> T8
    T8 --> T9[T9: 后端编译验证]
    T5 --> T9
    T7 --> T9
    T6 --> T9

    T9 --> T10[T10: pagesOperation分包骨架+API]
    T5 --> T11[T11: 首页商户工作台适配]
    T10 --> T12[T12: 退场列表页]
    T10 --> T13[T13: 退场详情页]
    T13 --> T14[T14: 费用结算页]
    T13 --> T15[T15: 物品交还确认页]
    T10 --> T16[T16: 销售填报首页]
    T10 --> T17[T17: 填报表单页]
    T16 --> T18[T18: 填报详情页]
    T11 --> T19[T19: 小程序构建验证]
    T12 --> T19
    T13 --> T19
    T14 --> T19
    T15 --> T19
    T16 --> T19
    T17 --> T19
    T18 --> T19
```

---

## 阶段一：后端 — 商户身份体系 (T1-T5)

### T1: 数据库变更 + 角色权限初始化

**输出**：`sql/58_merchant_account_system.sql`

**内容**：
1. `sys_user` 新增 `user_type`(VARCHAR 20, DEFAULT 'STAFF') + `merchant_id`(BIGINT NULL) + 索引
2. 新增 merchant 角色 (role_key='merchant', id=100)
3. 新增商户权限菜单项 (id=900010~900023, type='F')
4. merchant 角色绑定基础权限 (mobile:access + 900010~900014)
5. `contract_termination` 新增4个交还确认字段

**验收**：SQL脚本可执行，SysUser实体新增对应Java字段

---

### T2: MerchantAccountService 自动开户

**输出**：
- `service/IMerchantAccountService.java`
- `service/impl/MerchantAccountServiceImpl.java`

**核心方法**：
```
provisionMerchantAccount(MerchantContract contract) → SysUser
  1. contract.merchantId → merchantInfoMapper.selectById() → contactPhone
  2. 查 sys_user 是否已有此手机号
     - 已有MERCHANT → 跳过创建，确保merchant_id关联
     - 已有STAFF → 跳过（不转身份）
     - 不存在 → 创建 sys_user + 分配merchant角色
  3. 发送 MERCHANT_ACCOUNT_CREATED 通知
  4. 返回 SysUser

hasOpenedShop(Long merchantId) → boolean
  查 merchant_renovation where merchant_id=? and status='OPENED'

getMerchantIdByUserId(Long userId) → Long
  查 sys_user.merchant_id
```

**依赖**：T1（数据库字段就绪）

**验收**：编译通过，开户逻辑覆盖新建/已存在/STAFF三种场景

---

### T3: 通知模板注册

**输出**：修改 `NotificationTemplateRegistry.java`

**新增8个模板**：
| Key | 类型 | 收件人 |
|-----|------|-------|
| MERCHANT_ACCOUNT_CREATED | SYSTEM | 新建的商户用户 |
| MERCHANT_FEATURE_UNLOCKED | SYSTEM | 商户用户 |
| TERMINATION_NOTIFY | BUSINESS | 商户用户(按merchantId查) |
| TERMINATION_PROGRESS | BUSINESS | 商户用户(按merchantId查) |
| TERMINATION_COMPLETED | BUSINESS | 商户用户(按merchantId查) |
| SALES_REMIND | SYSTEM | 已开业商户用户 |
| SALES_APPROVED | BUSINESS | 提交人 |
| SALES_REJECTED | BUSINESS | 提交人 |

**验收**：编译通过，模板Key无冲突

---

### T4: 合同生效触发开户集成

**输出**：修改 `ContractWorkflowCallback.java` 的 `onApproved()` 方法

**改动**：在现有的"生成账单/创建装修/创建商品"逻辑之后，追加：
```java
// 仅新签合同触发开户（续签不重复创建）
if (!"RENEWAL".equals(contract.getContractType())) {
    merchantAccountService.provisionMerchantAccount(contract);
}
```

**依赖**：T2（MerchantAccountService就绪）

**验收**：编译通过，合同审批通过后自动创建商户账号

---

### T5: 用户信息接口扩展

**输出**：修改 `/auth/user-info` 返回值

**改动**：
1. 查询用户时补充 `userType`、`merchantId` 字段
2. 如果 merchantId 不为空，查 `merchant_info.merchant_name` 作为 `merchantName` 返回
3. 确保小程序 `refreshUserInfo()` 能解析新字段

**验收**：接口返回包含 userType/merchantId/merchantName

---

## 阶段二：后端 — 业务API + 通知集成 (T6-T9)

### T6: MobileTerminationController

**输出**：`controller/MobileTerminationController.java`

**4个接口**：
- GET `/mobile/termination/my-list` — 按 merchantId 过滤
- GET `/mobile/termination/{id}` — 详情 + 审批时间线
- GET `/mobile/termination/{id}/settlement` — 结算明细
- POST `/mobile/termination/{id}/handover` — 交还确认（辅助凭证）

**权限校验**：确保商户只能访问自己的退场记录

**验收**：编译通过，4个接口定义完整

---

### T7: MobileSalesReportController

**输出**：`controller/MobileSalesReportController.java`

**6个接口**：
- GET `/mobile/sales/my-shops` — 商户有效合同铺位（含默认商品）
- GET `/mobile/sales/today-status` — 今日各铺位填报状态
- GET `/mobile/sales/my-reports` — 填报历史
- GET `/mobile/sales/{id}` — 填报详情
- POST `/mobile/sales/submit` — 提交日报（自动设MERCHANT_SELF+DAILY）
- PUT `/mobile/sales/{id}` — 修改被驳回记录

**业务校验**：
- submit 检查铺位是否已开业
- submit 检查今日该铺位是否已有记录（防重复）
- update 仅允许REJECTED状态修改

**验收**：编译通过，6个接口定义完整

---

### T8: 退场/销售/开业通知触发集成

**输出**：修改多个Service/Callback

**触发点**：
1. `ContractTerminationCallback.onProcessStart()` → TERMINATION_NOTIFY (通知商户)
2. `ContractTerminationCallback.onTaskComplete()` → TERMINATION_PROGRESS (通知商户)
3. `ContractTerminationCallback.onApproved()` → TERMINATION_COMPLETED (通知商户)
4. `SalesReportServiceImpl.approveReport()` → SALES_APPROVED
5. `SalesReportServiceImpl.rejectReport()` → SALES_REJECTED
6. `RenovationServiceImpl` status→OPENED → MERCHANT_FEATURE_UNLOCKED
7. `ScheduledNotificationService` → 每日 SALES_REMIND

**验收**：编译通过，所有触发点正确

---

### T9: 后端编译验证

**输入**：T1-T8全部完成
**输出**：`mvn compile -q` 通过

**检查项**：
- 无编译错误、无循环依赖
- SecurityConfig 中 `/mobile/**` 需JWT认证（已在认证范围内）
- 新增Controller路径不冲突

---

## 阶段三：前端/小程序 (T10-T19)

### T10: pagesOperation 分包骨架 + API层

**输出**：
- `pagesOperation/api/termination.js` (4个函数)
- `pagesOperation/api/salesReport.js` (6个函数)
- `pagesOperation/utils/image.js` (复制)
- `pages.json` 注册分包 (7页)
- `utils/subscribe.js` 预留模板ID

**验收**：分包注册正确，无语法错误

---

### T11: 首页商户工作台适配

**输出**：修改 `pages/home/index.vue` + `stores/user.js`

**改动**：
1. user store 新增 `isMerchant`、`merchantId`、`merchantName` getter
2. `refreshUserInfo` 解析 userType/merchantId/merchantName
3. allRoles 新增 merchant Tab
4. 商户角色KPI卡片 + 快捷入口（根据状态动态显示）
5. 商户用户只显示商户Tab，商管用户不显示商户Tab

**验收**：商户用户首页显示商户工作台，商管用户不受影响

---

### T12: 退场列表页
**输出**：`pagesOperation/termination/list.vue`
参照 renovation/list.vue 模式

---

### T13: 退场详情页
**输出**：`pagesOperation/termination/detail.vue`
含审批进度时间线 + 基本信息 + 操作按钮

---

### T14: 费用结算页
**输出**：`pagesOperation/termination/settlement.vue`
净结算卡片 + 费用明细列表

---

### T15: 物品交还确认页
**输出**：`pagesOperation/termination/handover.vue`
拍照上传 + 备注 + 确认按钮 + 已确认状态展示

---

### T16: 销售填报首页
**输出**：`pagesOperation/sales/index.vue`
当月统计 + 今日状态列表 + 历史记录Tab

---

### T17: 填报表单页
**输出**：`pagesOperation/sales/form.vue`
铺位选择 + 日期 + 金额 + 附件 + 提交

---

### T18: 填报详情页
**输出**：`pagesOperation/sales/detail.vue`
基本信息 + 状态 + 驳回原因 + 修改重提按钮

---

### T19: 小程序构建验证

**输入**：T10-T18全部完成
**输出**：构建通过

---

## 执行计划

| 批次 | 任务 | 并行度 | 说明 |
|------|------|--------|------|
| 第1批 | T1 | 1 | DB + 权限基础设施 |
| 第2批 | T2, T3 | 2 | 开户服务 + 通知模板 |
| 第3批 | T4, T5 | 2 | 开户集成 + 用户信息扩展 |
| 第4批 | T6, T7 | 2 | 移动端API |
| 第5批 | T8 | 1 | 通知触发集成 |
| 第6批 | T9 | 1 | 后端编译验证 |
| 第7批 | T10, T11 | 2 | 分包骨架 + 首页适配 |
| 第8批 | T12, T13, T16, T17 | 4 | 核心页面 |
| 第9批 | T14, T15, T18 | 3 | 扩展页面 |
| 第10批 | T19 | 1 | 构建验证 |

## 工作量估算

| 模块 | 任务数 | 新增文件 | 修改文件 |
|------|--------|---------|---------|
| 商户身份体系 | T1-T5 | 4 (SQL+Service+ServiceImpl+DTO) | 4 (SysUser+Callback+UserInfo+SecurityConfig) |
| 移动端API | T6-T7 | 2 (Controller) | 0 |
| 通知集成 | T3, T8 | 0 | 4 (Registry+Callback+SalesService+Scheduler) |
| 小程序分包 | T10-T18 | 9 (7页面+2API) | 3 (pages.json+home+user store) |
| 验证 | T9, T19 | 0 | 0 |
| **合计** | **19** | **15** | **11** |
