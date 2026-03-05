# DESIGN - 小程序退场协调与销售填报（含商户身份体系）

## 一、整体架构

```
┌──────────────────────────────────────────────────────────────────────┐
│                       微信小程序 (uni-app)                            │
│                                                                      │
│  ┌──────────────────────────┐    ┌──────────────────────────────┐   │
│  │    商管工作台 (已有)        │    │    商户工作台 (新增)           │   │
│  │  物业│营运│财务│招商        │    │    我的铺位│日常经营           │   │
│  │  工单/审批/筹备/合同       │    │    合同/装修/工单/填报/退场    │   │
│  └──────────────────────────┘    └──────────────────────────────┘   │
│                                                                      │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────────┐     │
│  │ pagesWorkorder│  │ pagesApproval │  │ pagesBusiness          │     │
│  │ (已有)        │  │ (已有)        │  │ (已有)                 │     │
│  └──────────────┘  └──────────────┘  └────────────────────────┘     │
│                                                                      │
│  ┌──────────────────────────────────────┐                           │
│  │ pagesOperation (新增)                 │                           │
│  │ termination/ list|detail|settlement  │                           │
│  │              handover                │                           │
│  │ sales/ index|form|detail             │                           │
│  └──────────────────────────────────────┘                           │
└────────────────────────────┬─────────────────────────────────────────┘
                             │ HTTP (JWT)
┌────────────────────────────▼─────────────────────────────────────────┐
│                        Spring Boot 后端                               │
│                                                                      │
│  ┌─────────────────────────────────────────────────────────────────┐ │
│  │               商户身份体系 (新增核心模块)                          │ │
│  │                                                                  │ │
│  │  sys_user 扩展                                                   │ │
│  │  ├── merchant_id (FK → merchant_info.id)                        │ │
│  │  └── user_type  (STAFF / MERCHANT)                              │ │
│  │                                                                  │ │
│  │  合同生效 → 自动开户                                              │ │
│  │  ContractWorkflowCallback.onApproved()                          │ │
│  │  └── MerchantAccountService.provisionMerchantAccount(contract)  │ │
│  │      ├── 创建/复用 sys_user (username=contactPhone)             │ │
│  │      ├── 分配 merchant 角色 + mobile:access 权限                │ │
│  │      └── 发送开户通知                                            │ │
│  │                                                                  │ │
│  │  生命周期权限动态调整                                              │ │
│  │  RenovationServiceImpl.updateStatus()                           │ │
│  │  └── status=OPENED → 解锁全功能权限                              │ │
│  └─────────────────────────────────────────────────────────────────┘ │
│                                                                      │
│  ┌──────────────────────┐  ┌──────────────────────────────────────┐ │
│  │MobileTermination     │  │MobileSalesReport                     │ │
│  │Controller            │  │Controller                            │ │
│  │ GET /my-list         │  │ GET /my-shops                        │ │
│  │ GET /{id}            │  │ GET /today-status                    │ │
│  │ GET /{id}/settlement │  │ GET /my-reports                      │ │
│  │ POST /{id}/handover  │  │ POST /submit                        │ │
│  └──────────────────────┘  │ PUT /{id}                           │ │
│                             │ GET /{id}                           │ │
│                             └──────────────────────────────────────┘ │
│                                                                      │
│  ┌─────────────────────────────────────────────────────────────────┐ │
│  │ NotificationTemplateRegistry — 新增8个模板                       │ │
│  │ MERCHANT_ACCOUNT_CREATED / TERMINATION_NOTIFY /                 │ │
│  │ TERMINATION_PROGRESS / TERMINATION_COMPLETED /                  │ │
│  │ SALES_REMIND / SALES_APPROVED / SALES_REJECTED /                │ │
│  │ MERCHANT_FEATURE_UNLOCKED                                       │ │
│  └─────────────────────────────────────────────────────────────────┘ │
└──────────────────────────────────────────────────────────────────────┘
```

## 二、商户身份体系设计

### 2.1 数据库变更

```sql
-- sys_user 扩展
ALTER TABLE sys_user
  ADD COLUMN user_type VARCHAR(20) DEFAULT 'STAFF' COMMENT '用户类型 STAFF=商管 MERCHANT=商户',
  ADD COLUMN merchant_id BIGINT NULL COMMENT '关联商户ID (仅MERCHANT类型)',
  ADD INDEX idx_sys_user_merchant_id (merchant_id);

-- 新增商户角色
INSERT INTO sys_role (id, role_name, role_key, role_sort, status, create_by, create_time)
VALUES (100, '商户', 'merchant', 99, 1, 'system', NOW())
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- 商户基础权限 (装修中即可用)
INSERT INTO sys_menu (id, menu_name, parent_id, menu_type, perms, create_by, create_time) VALUES
(900010, '商户工作台', 0, 'F', 'mobile:workbench:merchant', 'system', NOW()),
(900011, '查看合同', 0, 'F', 'merchant:contract:view', 'system', NOW()),
(900012, '查看装修进度', 0, 'F', 'merchant:renovation:view', 'system', NOW()),
(900013, '物业报修', 0, 'F', 'merchant:workorder:create', 'system', NOW()),
(900014, '接收通知', 0, 'F', 'merchant:notification:view', 'system', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- 商户全功能权限 (开业后解锁)
INSERT INTO sys_menu (id, menu_name, parent_id, menu_type, perms, create_by, create_time) VALUES
(900020, '销售上报', 0, 'F', 'merchant:sales:submit', 'system', NOW()),
(900021, '查看账单', 0, 'F', 'merchant:bill:view', 'system', NOW()),
(900022, '查看退场', 0, 'F', 'merchant:termination:view', 'system', NOW()),
(900023, '确认交还', 0, 'F', 'merchant:termination:handover', 'system', NOW())
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name);

-- merchant角色绑定基础权限 (900010-900014 + mobile:access)
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(100, 900001), -- mobile:access
(100, 900010), (100, 900011), (100, 900012), (100, 900013), (100, 900014);

-- contract_termination 新增交还确认字段
ALTER TABLE contract_termination
  ADD COLUMN handover_confirmed TINYINT DEFAULT 0 COMMENT '商户交还确认',
  ADD COLUMN handover_time DATETIME COMMENT '交还确认时间',
  ADD COLUMN handover_images TEXT COMMENT '交还照片JSON数组',
  ADD COLUMN handover_remark VARCHAR(500) COMMENT '交还备注';
```

### 2.2 商户自动开户服务

新建 `MerchantAccountService`，核心方法：

```java
/**
 * 合同生效时自动为商户创建/关联系统账号
 *
 * 触发时机：ContractWorkflowCallback.onApproved() 中调用
 *
 * 逻辑：
 * 1. 通过 contract.merchantId → merchant_info.contact_phone 获取手机号
 * 2. 查询 sys_user 是否已有该手机号账号
 *    - 已有且 user_type=MERCHANT：仅补充 merchant_id 关联（支持一户多铺）
 *    - 已有且 user_type=STAFF：跳过（商管人员不转商户身份）
 *    - 不存在：创建新 sys_user
 * 3. 分配 merchant 角色 + 基础权限
 * 4. 发送开户通知
 */
public SysUser provisionMerchantAccount(MerchantContract contract);
```

**账号创建规则**：

| 字段 | 值 |
|------|-----|
| username | `merchant_info.contact_phone` |
| password | BCrypt加密的随机8位密码（含字母+数字） |
| realname | `merchant_info.contact_person` |
| phone | `merchant_info.contact_phone` |
| user_type | `MERCHANT` |
| merchant_id | `contract.merchant_id` |
| status | 1 (启用) |
| 角色 | merchant |
| 权限 | mobile:access + 基础功能权限 |

**一户多铺场景**：同一商户（同手机号）签多个合同时，账号不重复创建，只更新关联。

### 2.3 权限动态升降级

```java
/**
 * 商户功能权限随生命周期自动变化
 *
 * 触发点1：RenovationServiceImpl — status变为OPENED时
 *   → 为商户角色追加全功能权限 (900020-900023)
 *
 * 触发点2：ContractTerminationServiceImpl — 退场完成时
 *   → 移除写操作权限，保留只读权限
 *
 * 实现方式：直接操作 sys_role_menu 表
 *   开业解锁 → INSERT IGNORE INTO sys_role_menu
 *   退场降级 → 不删除角色权限（其他商户可能也在用）
 *             → 改为在 Controller 层按 contract.status 判断
 */
public void unlockFullFeatures(Long merchantId);
```

**更优方案**：权限不按角色动态增删（避免影响所有商户），而是在 **Controller 层** 根据当前商户的合同/装修状态做业务级权限判断：

```java
// MobileSalesReportController.submit()
// 检查当前商户是否有已开业的铺位
if (!merchantAccountService.hasOpenedShop(currentUser.getMerchantId())) {
    return Result.error("您的铺位尚未开业，暂不支持销售填报");
}
```

这样角色权限保持静态（merchant 角色有所有移动端权限），由业务层根据实际状态控制功能可用性。

### 2.4 首页商户工作台

`pages/home/index.vue` 中新增商户角色Tab：

```javascript
const allRoles = [
  { key: 'property',  label: '物业',  perm: 'mobile:workbench:property' },
  { key: 'operation', label: '营运',  perm: 'mobile:workbench:operation' },
  { key: 'finance',   label: '财务',  perm: 'mobile:workbench:finance' },
  { key: 'leasing',   label: '招商',  perm: 'mobile:workbench:leasing' },
  // 新增
  { key: 'merchant',  label: '商户',  perm: 'mobile:workbench:merchant' }
]
```

**商户工作台KPI卡片**：
- 本月销售额（已提交总额）
- 待缴费用（未支付账单数）
- 装修进度（当前阶段）
- 合同到期（剩余天数）

**商户快捷入口**（根据状态动态显示）：

| 入口 | 跳转页面 | 可见条件 |
|------|---------|---------|
| 我的合同 | `/pagesBusiness/contract/list` | 始终 |
| 装修进度 | `/pagesBusiness/renovation/list` | 始终 |
| 物业报修 | `/pagesWorkorder/workorder/create` | 始终 |
| 消息中心 | `/pages/message/index` | 始终 |
| 销售填报 | `/pagesOperation/sales/index` | 已开业 |
| 账单查询 | `/pagesBusiness/finance/overview` | 已开业 |
| 退场进度 | `/pagesOperation/termination/list` | 退场中 |

### 2.5 用户身份判断流程

```
微信登录 → 绑定sys_user → 读取 user_type
                                │
                ┌───────────────┼───────────────┐
                ▼               ▼               ▼
          user_type=STAFF  user_type=MERCHANT  未设置(兼容)
                │               │               │
          商管工作台         商户工作台         商管工作台
          (已有4个Tab)      (新增商户Tab)      (默认行为)
```

前端判断逻辑：
```javascript
// stores/user.js - refreshUserInfo 后
const isMerchant = computed(() => userInfo.value?.userType === 'MERCHANT')

// home/index.vue - 显示角色Tab时
// 商户用户只显示 merchant Tab
// 商管用户显示 property/operation/finance/leasing Tab
const visibleRoles = computed(() => {
  if (isMerchant.value) {
    return allRoles.filter(r => r.key === 'merchant')
  }
  return allRoles.filter(r => r.key !== 'merchant' && userStore.hasPermission(r.perm))
})
```

## 三、后端API设计

### 3.1 MobileTerminationController

路径：`/mobile/termination`，需JWT认证。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/my-list` | 当前商户的退场记录（通过 currentUser.merchantId 过滤） |
| GET | `/{id}` | 退场详情 + 审批时间线 |
| GET | `/{id}/settlement` | 费用结算明细 |
| POST | `/{id}/handover` | 商户确认交还（拍照+备注，仅辅助凭证） |

**审批时间线数据**：
```java
List<WfTask> tasks = wfTaskMapper.selectByProcessInstanceId(approvalInstanceId);
// 转为 [{nodeName, assigneeName, action, completeTime, comment}]
```

### 3.2 MobileSalesReportController

路径：`/mobile/sales`，需JWT认证。

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/my-shops` | 当前商户有效合同的铺位列表（含默认商品） |
| GET | `/today-status` | 今日各铺位填报状态（已填/未填） |
| GET | `/my-reports` | 填报历史记录（分页） |
| GET | `/{id}` | 填报详情 |
| POST | `/submit` | 提交日报（自动设MERCHANT_SELF+DAILY） |
| PUT | `/{id}` | 修改被驳回记录（REJECTED→PENDING） |

**my-shops 查询逻辑**：
```sql
SELECT s.id AS shopId, s.shop_name AS shopName,
       c.id AS contractId, c.contract_no AS contractNo,
       p.id AS productId, p.product_name AS productName
FROM merchant_contract c
JOIN asset_shop s ON c.asset_id = s.id
LEFT JOIN merchant_product p ON p.contract_id = c.id AND p.is_default = 1
WHERE c.merchant_id = #{merchantId}
  AND c.contract_status = 'ACTIVE'
  AND c.deleted = 0
```

**today-status 查询逻辑**：
```sql
-- 在 my-shops 结果基础上 LEFT JOIN 今日填报记录
LEFT JOIN merchant_sales_report r
  ON r.shop_id = s.id AND r.report_date = #{today} AND r.deleted = 0
```

### 3.3 用户信息接口扩展

修改 `GET /auth/user-info` 返回值，新增：
```json
{
  "userType": "MERCHANT",
  "merchantId": 12345,
  "merchantName": "XX品牌店"
}
```

### 3.4 通知模板（8个）

| 模板Key | 类型 | 触发时机 | 收件人 |
|---------|------|---------|-------|
| `MERCHANT_ACCOUNT_CREATED` | SYSTEM | 合同生效自动开户 | 新创建的商户用户 |
| `MERCHANT_FEATURE_UNLOCKED` | SYSTEM | 铺位开业 | 商户用户 |
| `TERMINATION_NOTIFY` | BUSINESS | 退场申请创建 | 商户用户 |
| `TERMINATION_PROGRESS` | BUSINESS | 审批节点完成 | 商户用户 |
| `TERMINATION_COMPLETED` | BUSINESS | 审批全部通过 | 商户用户 |
| `SALES_REMIND` | SYSTEM | 每日定时 | 已开业商户用户 |
| `SALES_APPROVED` | BUSINESS | 审核通过 | 提交人 |
| `SALES_REJECTED` | BUSINESS | 审核驳回 | 提交人 |

## 四、前端设计（小程序）

### 4.1 用户身份适配

**stores/user.js 扩展**：
```javascript
// 新增 getter
isMerchant: (state) => state.userInfo?.userType === 'MERCHANT'
merchantId: (state) => state.userInfo?.merchantId
merchantName: (state) => state.userInfo?.merchantName
```

**refreshUserInfo 扩展**：后端 `/auth/user-info` 返回 userType/merchantId/merchantName，存入 userInfo。

### 4.2 首页工作台适配

- 商户用户：只显示「商户」Tab，快捷入口根据合同/装修状态动态过滤
- 商管用户：保持现有4个Tab不变，新增退场/销售填报入口（在营运Tab下）
- 通过 `isMerchant` 计算属性控制

### 4.3 pagesOperation 分包（7页）

结构同之前方案，不再重复。

### 4.4 页面访问权限控制

小程序路由层面无拦截（uni-app不支持中间件），在各页面 `onLoad` 中判断：
```javascript
// 商户专属页面
if (!userStore.isMerchant) {
  uni.showToast({ title: '仅商户可访问', icon: 'none' })
  uni.navigateBack()
  return
}

// 需要已开业才能访问的页面（如销售填报）
// 通过调用 API 时后端返回的业务错误码控制
```

## 五、数据流向

### 5.1 商户开户流程

```
合同审批通过 (ContractWorkflowCallback.onApproved)
  │
  ├── 已有：生成账单、创建装修记录、创建默认商品
  │
  └── 新增：MerchantAccountService.provisionMerchantAccount()
        │
        ├── 查 merchant_info.contact_phone
        ├── 查 sys_user 是否已有此手机号
        │     ├── 已有MERCHANT用户 → 跳过创建，仅关联
        │     ├── 已有STAFF用户 → 跳过（不转身份）
        │     └── 不存在 → 创建 sys_user + 分配角色权限
        │
        ├── 发送 MERCHANT_ACCOUNT_CREATED 通知
        └── 返回 SysUser
```

### 5.2 权限动态变化

```
装修状态 = OPENED (RenovationServiceImpl)
  │
  └── 通知商户：MERCHANT_FEATURE_UNLOCKED
      "您的铺位已开业，销售填报等功能已解锁"

商户登录小程序 → 首页检测铺位状态 → 动态显示/隐藏功能入口
  │
  └── 后端 API 业务层兜底：未开业商户调用填报API → 返回错误提示
```

### 5.3 退场协调流程

```
商管后台创建退场 → 通知商户(TERMINATION_NOTIFY)
  → 商户小程序查看退场进度/结算
  → 商户确认交还(辅助凭证)
  → 审批全部通过 → 通知商户(TERMINATION_COMPLETED)
```

### 5.4 销售填报流程

```
每日定时 → 提醒未填报商户(SALES_REMIND)
  → 商户打开填报页 → 选铺位 → 填金额 → 提交
  → 后台审核 → 通过(SALES_APPROVED) / 驳回(SALES_REJECTED)
  → 驳回后商户修改重提
```

## 六、接口契约

### 6.1 用户信息（扩展已有接口）

```
GET /auth/user-info
Response 新增字段:
{
  ...现有字段,
  "userType": "MERCHANT",      // STAFF 或 MERCHANT
  "merchantId": 12345,          // 商户用户才有
  "merchantName": "XX品牌店"    // 商户用户才有
}
```

### 6.2 MobileTerminationController

```
GET /mobile/termination/my-list?page=1&size=20&status=PENDING
Response: Result<PageResult<ContractTerminationVO>>

GET /mobile/termination/{id}
Response: Result<{
  ...ContractTerminationVO,
  approvalTimeline: [{ nodeName, assigneeName, action, completeTime, comment }],
  handoverConfirmed, handoverTime, handoverImages, handoverRemark
}>

GET /mobile/termination/{id}/settlement
Response: Result<{ totalOutstanding, totalRefundable, penaltyAmount, netSettlement, settlementRemark }>

POST /mobile/termination/{id}/handover
Body: { images: ["url1"], remark: "已清场" }
Response: Result<Void>
```

### 6.3 MobileSalesReportController

```
GET /mobile/sales/my-shops
Response: Result<List<{ shopId, shopName, contractId, contractNo, productId, productName }>>

GET /mobile/sales/today-status?date=2026-03-05
Response: Result<List<{ shopId, shopName, reported, reportId, salesAmount }>>

GET /mobile/sales/my-reports?page=1&size=20&reportMonth=2026-03
Response: Result<PageResult<MerchantSalesReport>>

GET /mobile/sales/{id}
Response: Result<MerchantSalesReport>

POST /mobile/sales/submit
Body: { shopId, contractId, productId, reportDate, salesAmount, attachments }
Response: Result<MerchantSalesReport>

PUT /mobile/sales/{id}
Body: { salesAmount, attachments }
Response: Result<Void>
```
