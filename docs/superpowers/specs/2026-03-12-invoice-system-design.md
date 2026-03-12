# 数电票开票系统设计文档

**项目名称：** 商户账单数电票开票系统
**文档版本：** v1.1
**创建日期：** 2026-03-12
**设计者：** Claude Code
**状态：** 待审批
**变更记录：** v1.1 - 补充商户确认流程、操作日志、通知集成、安全权限等内容

---

## 一、项目概述

### 1.1 背景

当前系统已有账单生成与收款登记功能，但缺少开票能力。商户付款后需要财务手工线下开票，效率低下且容易出错。本项目旨在实现自动化数电票开具功能，打通从账单生成到发票交付的完整流程。

### 1.2 目标

- 实现基于百旺数电票接口的自动化开票功能
- 支持商户主动发起开票申请
- 支持财务后台批量开票（单张/合并）
- 支持发票红冲与状态查询
- 预留多平台扩展能力，未来可无缝切换至其他开票平台
- 全流程状态可视化，商管与商户双方透明可见

### 1.3 核心流程

```
账单生成 → 商管审核（营运+财务） → 商户确认 → 商户付款 → 商户申请开票 → 财务开票 → 发票交付
```

---

## 二、需求分析

### 2.1 功能需求

| 需求编号 | 需求描述 | 优先级 |
|---------|---------|--------|
| F-001 | 账单两级审批流程（营运经理 → 财务经理） | P0 |
| F-002 | 商户小程序确认账单 | P0 |
| F-003 | 商户主动发起开票申请 | P0 |
| F-004 | 财务后台单张/合并开票 | P0 |
| F-005 | 百旺数电票接口对接 | P0 |
| F-006 | 发票红冲功能 | P0 |
| F-007 | 发票状态查询 | P1 |
| F-008 | 发票补交付（微信/邮箱） | P1 |
| F-009 | 全流程状态可视化 | P1 |
| F-010 | 多平台扩展能力（架构预留） | P2 |

### 2.2 非功能需求

| 需求类型 | 具体要求 |
|---------|---------|
| 性能 | 百旺接口调用超时 30 秒，自动重试 3 次；单次申请最多关联 50 张账单 |
| 可用性 | 百旺接口失败不影响主业务，异步处理 |
| 安全性 | AppSecret/Key 加密存储，签名验证，权限矩阵控制 |
| 可扩展性 | 策略模式抽象平台接口，配置化切换 |
| 可维护性 | 完整的单元测试（≥75%）和操作日志 |

---

## 三、架构设计

### 3.1 整体架构

```
┌─────────────────────────────────────────────────────────────┐
│                        前端层                                │
├──────────────────────┬──────────────────────────────────────┤
│    商管后台 (Vue 3)   │      商户小程序 (UniApp)              │
│  - 账单管理页面        │  - 我的账单（含确认功能）               │
│  - 开票操作对话框      │  - 申请开票                          │
│  - 发票记录页面        │  - 发票查看                          │
└──────────┬───────────┴──────────────┬───────────────────────┘
           │                          │
           │ HTTPS                    │ HTTPS
           │                          │
┌──────────▼──────────────────────────▼───────────────────────┐
│                      后端层 (Spring Boot)                    │
├─────────────────────────────────────────────────────────────┤
│  Controller 层                                               │
│  - BillApprovalController  │  BillConfirmController          │
│  - InvoiceController                                       │
├─────────────────────────────────────────────────────────────┤
│  Service 层                                                  │
│  - BillApprovalService  │  BillConfirmService                │
│  - InvoiceRequestService │  InvoiceRecordService             │
│  - (对接工作流引擎)       │  (集成 NotificationHelper)         │
├─────────────────────────────────────────────────────────────┤
│  开票平台抽象层（策略模式）                                   │
│  <<interface>> InvoicePlatformService                        │
│  + issue() / redFlush() / query() / deliver()               │
│                                                              │
│  BaiwangInvoiceServiceImpl ← 百旺实现（本次开发）              │
│  PlaceholderInvoiceServiceImpl ← 占位实现（未来扩展）         │
│                                                              │
│  InvoicePlatformRouter ← 根据配置路由到具体实现               │
└─────────────────────────────────────────────────────────────┘
           │                          │
           │                          │
┌──────────▼──────────────────────────▼───────────────────────┐
│                      外部依赖                                │
├─────────────────────────────────────────────────────────────┤
│  - 百旺数电票 API   - 工作流引擎   - 消息通知               │
└─────────────────────────────────────────────────────────────┘
```

### 3.2 分层说明

#### 3.2.1 Controller 层

| 控制器 | 职责 |
|-------|------|
| `BillApprovalController` | 账单审批相关接口（提交/审批/查询） |
| `BillConfirmController` | 商户确认账单接口 |
| `InvoiceController` | 开票相关接口（申请/开票/红冲/查询） |

#### 3.2.2 Service 层

| 服务 | 职责 |
|-----|------|
| `BillApprovalService` | 账单审批业务逻辑，对接工作流引擎 |
| `BillConfirmService` | 商户确认业务逻辑 |
| `InvoiceRequestService` | 开票申请 CRUD，状态联动 |
| `InvoiceRecordService` | 发票记录管理，调用平台服务 |

#### 3.2.3 平台抽象层

| 组件 | 职责 |
|-----|------|
| `InvoicePlatformService` | 平台接口契约（策略模式） |
| `InvoicePlatformRouter` | 根据配置路由到具体平台实现 |
| `BaiwangInvoiceServiceImpl` | 百旺平台具体实现 |

---

## 四、数据库设计

### 4.1 现有表说明

**`contract_payment_plan` 表已存在**，定义在 `backend/src/main/resources/sql/27_contract_payment_plan.sql`。

### 4.2 账单表扩展 (`contract_payment_plan`)

```sql
-- 文件路径: database/sql/98_invoice_payment_plan_enhancement.sql
-- 新增字段
ALTER TABLE contract_payment_plan
  ADD COLUMN merchant_confirmed_time DATETIME COMMENT '商户确认时间',
  ADD COLUMN invoice_status VARCHAR(20) DEFAULT 'NONE' COMMENT '开票状态: NONE/APPLIED/INVOICING/INVOICED/FAILED/RED_FLUSHED';

-- status 枚举值新增
-- REVIEWING - 审核中（新增）
-- MERCHANT_CONFIRMED - 商户已确认（新增）
```

**状态枚举：**

| 状态值 | 说明 |
|-------|------|
| PENDING | 待审核 |
| REVIEWING | 审核中（新增） |
| CONFIRMED | 商管已确认 |
| MERCHANT_CONFIRMED | 商户已确认（新增） |
| PAID | 已付 |
| PARTIAL | 部分付款 |
| OVERDUE | 逾期 |

**开票状态枚举：**

| 状态值 | 说明 |
|-------|------|
| NONE | 未申请 |
| APPLIED | 已申请 |
| INVOICING | 开票中 |
| INVOICED | 已开票 |
| FAILED | 开票失败 |
| RED_FLUSHED | 已红冲 |

### 4.3 商户表扩展（开票信息来源）

```sql
-- 文件路径: database/sql/99_merchant_invoice_info_enhancement.sql
-- 商户表新增开票信息字段
ALTER TABLE merchant
  ADD COLUMN invoice_title_type TINYINT DEFAULT 1 COMMENT '开票抬头类型: 1=企业 2=个人',
  ADD COLUMN invoice_title_name VARCHAR(100) COMMENT '开票抬头名称',
  ADD COLUMN invoice_tax_no VARCHAR(30) COMMENT '税号',
  ADD COLUMN invoice_phone VARCHAR(20) COMMENT '开票联系电话',
  ADD COLUMN invoice_email VARCHAR(100) COMMENT '开票接收邮箱',
  ADD COLUMN invoice_open_id VARCHAR(100) COMMENT '微信OpenId（用于微信卡包交付）';
```

### 4.4 开票申请表 (`bill_invoice_request`)

```sql
CREATE TABLE bill_invoice_request (
  id              BIGINT PRIMARY KEY COMMENT '雪花ID',
  request_no      VARCHAR(32) NOT NULL UNIQUE COMMENT '申请编号',
  merchant_id     BIGINT NOT NULL COMMENT '商户ID',
  merchant_name   VARCHAR(100) COMMENT '商户名称（冗余）',

  -- 开票抬头信息（从商户档案快照）
  title_type      TINYINT COMMENT '1=企业 2=个人',
  buyer_name      VARCHAR(100) NOT NULL COMMENT '开票抬头',
  buyer_tax_no    VARCHAR(30) COMMENT '税号',
  buyer_phone     VARCHAR(20) COMMENT '电话',
  buyer_email     VARCHAR(100) COMMENT '邮箱',

  -- 交付方式
  deliver_type    VARCHAR(10) COMMENT '1=微信卡包 2=邮箱 1,2=两者',
  buyer_open_id   VARCHAR(100) COMMENT '微信OpenId',

  -- 金额汇总
  total_amount    DECIMAL(12,2) NOT NULL COMMENT '申请开票总金额',

  -- 状态
  status          VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/DONE/FAILED',
  remark          VARCHAR(500) COMMENT '备注',

  -- 通用字段
  create_by       VARCHAR(50),
  create_time     DATETIME,
  update_by       VARCHAR(50),
  update_time     DATETIME,
  deleted         TINYINT DEFAULT 0,

  INDEX idx_merchant (merchant_id),
  INDEX idx_status (status),
  INDEX idx_create_time (create_time)
) COMMENT='开票申请表';
```

### 4.5 申请-账单关联表 (`bill_invoice_request_item`)

```sql
CREATE TABLE bill_invoice_request_item (
  id          BIGINT PRIMARY KEY,
  request_id  BIGINT NOT NULL COMMENT '申请ID',
  bill_id     BIGINT NOT NULL COMMENT '账单ID',
  bill_no     VARCHAR(32) COMMENT '账单编号（冗余）',
  amount      DECIMAL(12,2) COMMENT '该账单开票金额',

  UNIQUE KEY uk_bill (bill_id),
  INDEX idx_request (request_id)
) COMMENT='开票申请明细表';
```

### 4.6 发票记录表 (`bill_invoice_record`)

```sql
CREATE TABLE bill_invoice_record (
  id                  BIGINT PRIMARY KEY,
  record_no           VARCHAR(32) NOT NULL UNIQUE COMMENT '发票记录编号',
  request_id          BIGINT NOT NULL COMMENT '关联申请ID',

  -- 平台信息（多平台扩展核心）
  platform            VARCHAR(20) DEFAULT 'BAIWANG' COMMENT '开票平台: BAIWANG/...',
  platform_bill_no    VARCHAR(64) COMMENT '传给平台的业务单号（billNo）',
  platform_request_id VARCHAR(64) COMMENT '平台返回的requestId（排查用）',

  -- 发票信息
  invoice_type        VARCHAR(10) COMMENT '1=数电普票 2=数电专票',
  invoice_no          VARCHAR(50) COMMENT '发票号码',
  invoice_date        DATETIME COMMENT '开票日期',
  invoice_amount      DECIMAL(12,2) COMMENT '发票金额',
  pdf_url             VARCHAR(500) COMMENT '发票PDF地址',
  qr_code             VARCHAR(500) COMMENT '查验二维码',

  -- 红冲
  status              VARCHAR(20) DEFAULT 'ACTIVE' COMMENT 'ACTIVE/RED_FLUSHED',
  red_flush_reason    VARCHAR(200) COMMENT '红冲原因',
  red_flush_time      DATETIME COMMENT '红冲时间',
  red_flush_by        VARCHAR(50) COMMENT '红冲操作人',
  original_record_id  BIGINT COMMENT '被红冲的原发票记录ID',

  -- 通用字段
  create_by VARCHAR(50),
  create_time DATETIME,
  update_by VARCHAR(50),
  update_time DATETIME,
  deleted TINYINT DEFAULT 0,

  INDEX idx_request (request_id),
  INDEX idx_invoice_no (invoice_no),
  INDEX idx_platform (platform)
) COMMENT='发票记录表';
```

### 4.7 工作流配置（复用现有表结构）

```sql
-- 账单审批流程定义（两级：营运经理 → 财务经理）
INSERT INTO wf_process_definition (definition_key, definition_name, ...)
VALUES ('BILL', '账单审批流程', ...);

-- 流程节点配置
INSERT INTO wf_process_node (process_key, node_key, node_name, assignee_type, assignee_value, ...)
VALUES
  ('BILL', 'operation_review', '营运经理审核', 'ROLE', 'operation_manager', ...),
  ('BILL', 'finance_review', '财务经理审核', 'ROLE', 'finance_manager', ...);
```

---

## 五、接口设计

### 5.1 账单审批接口

#### 5.1.1 提交审批

```
POST /bill/approval/submit
Content-Type: application/json

Request:
{
  "billIds": [1001, 1002, 1003]
}

Response:
{
  "code": 200,
  "message": "提交成功",
  "data": {
    "processInstanceId": "wf_123",
    "currentNode": "营运经理审核"
  }
}
```

**操作日志：**
```java
@Log(module = "账单审批", function = "提交审批", description = "提交账单审批",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
```

#### 5.1.2 审批历史

```
GET /bill/approval/history/{billId}

Response:
{
  "code": 200,
  "data": [
    {
      "nodeName": "营运经理审核",
      "assignee": "张三",
      "status": "APPROVED",
      "comment": "审核通过",
      "approveTime": "2026-03-12 10:30:00"
    }
  ]
}
```

#### 5.1.3 待办任务

```
GET /bill/approval/pending-tasks?page=1&size=10

Response:
{
  "code": 200,
  "data": {
    "total": 25,
    "records": [...]
  }
}
```

### 5.2 商户确认接口

#### 5.2.1 商户确认账单

```
POST /bill/confirm
Content-Type: application/json

Request:
{
  "billIds": [1001, 1002]
}

Response:
{
  "code": 200,
  "message": "账单已确认",
  "data": {
    "confirmedCount": 2
  }
}
```

**业务规则：**
- 只有状态为 `CONFIRMED`（商管已确认）的账单才能被商户确认
- 确认后账单状态变为 `MERCHANT_CONFIRMED`
- 确认操作不可逆
- 商户可选择部分确认或批量确认

**操作日志：**
```java
@Log(module = "账单管理", function = "商户确认账单", description = "商户确认账单",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
```

### 5.3 开票申请接口（商户端）

#### 5.3.1 创建申请

```
POST /invoice/request/create
Content-Type: application/json

Request:
{
  "billIds": [1001, 1002, 1003],
  "deliverType": "1,2",
  "remark": "10月账合并开票"
}

Response:
{
  "code": 200,
  "message": "申请已提交",
  "data": {
    "requestId": "REQ202410120001",
    "requestNo": "INV-2026-001"
  }
}
```

**业务规则：**
- 只能对已付款（`PAID` 或 `PARTIAL`）的账单申请开票
- 开票金额不能超过已付金额
- 单次申请最多关联 50 张账单
- 开票信息自动从商户档案读取，商户可在提交前修改

**操作日志：**
```java
@Log(module = "开票申请", function = "创建开票申请", description = "商户创建开票申请",
     businessType = Log.BusinessType.INSERT, operationType = "ADD")
```

#### 5.3.2 我的申请列表

```
GET /invoice/request/my?status=ALL&page=1&size=10

Response:
{
  "code": 200,
  "data": {
    "total": 5,
    "records": [
      {
        "requestNo": "INV-2026-001",
        "totalAmount": 3000.00,
        "status": "DONE",
        "createTime": "2026-03-12 09:00:00",
        "invoiceCount": 1
      }
    ]
  }
}
```

### 5.4 财务开票接口（后台）

#### 5.4.1 待开票申请列表

```
GET /invoice/request/pending?page=1&size=10

Response:
{
  "code": 200,
  "data": {
    "total": 10,
    "records": [
      {
        "requestNo": "INV-2026-001",
        "merchantName": "XX商户",
        "totalAmount": 3000.00,
        "buyerName": "XX有限公司",
        "buyerTaxNo": "91110105XXXXXXXXX",
        "billCount": 3,
        "createTime": "2026-03-12 09:00:00"
      }
    ]
  }
}
```

#### 5.4.2 执行开票

```
POST /invoice/issue
Content-Type: application/json

Request:
{
  "requestId": "REQ202410120001",
  "invoiceType": "1",
  "remark": "10月租金"
}

Response:
{
  "code": 200,
  "message": "开票成功",
  "data": {
    "recordId": "123456",
    "invoiceNo": "2100XXXXXXXXX",
    "invoiceDate": "2026-03-12 14:30:00",
    "pdfUrl": "https://xxx.baiwang.com/pdf/xxx.pdf"
  }
}
```

**操作日志：**
```java
@Log(module = "发票管理", function = "开具发票", description = "财务开具数电票",
     businessType = Log.BusinessType.INSERT, operationType = "ADD")
```

#### 5.4.3 查询开票状态

```
GET /invoice/record/{recordId}/status

Response:
{
  "code": 200,
  "data": {
    "recordId": "123456",
    "invoiceNo": "2100XXXXXXXXX",
    "status": "INVOICED",
    "platformRequestId": "BW2024XXXXXX",
    "pdfUrl": "https://xxx.baiwang.com/pdf/xxx.pdf"
  }
}
```

#### 5.4.4 发票红冲

```
POST /invoice/red-flush
Content-Type: application/json

Request:
{
  "recordId": "123456",
  "reason": "购买方退货"
}

Response:
{
  "code": 200,
  "message": "红冲成功"
}
```

**操作日志：**
```java
@Log(module = "发票管理", function = "发票红冲", description = "红冲发票",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
```

#### 5.4.5 补交付

```
POST /invoice/deliver
Content-Type: application/json

Request:
{
  "recordId": "123456",
  "deliverType": "2",
  "buyerEmail": "xxx@xx.com"
}

Response:
{
  "code": 200,
  "message": "补交付成功"
}
```

---

## 六、前端设计

### 6.1 商管后台页面结构

```
frontend/src/views/payment/
├── bill/
│   ├── index.vue                    # 账单管理页面（重构）
│   │   ├── [搜索区：日期/商户/状态]
│   │   ├── [数据表格：支持批量勾选]
│   │   └── [操作列：审核/开票/红冲/查看]
│   │
│   └── components/
│       ├── BillApprovalDialog.vue    # 审批对话框
│       ├── InvoiceIssueDialog.vue    # 开票对话框
│       └── RedFlushDialog.vue        # 红冲对话框
│
└── invoice/
    └── index.vue                     # 发票记录页面
```

### 6.2 商户小程序页面结构

```
miniprogram/src/pages/
├── bill/
│   ├── list.vue                      # 我的账单
│   │   └── [状态筛选：全部/待确认/待付款/已付款/待开票]
│   ├── detail.vue                    # 账单详情（含进度条）
│   └── components/
│       ├── BillConfirmDialog.vue     # 确认账单弹窗（新增）
│       └── InvoiceApplyDialog.vue    # 申请开票弹窗
│
└── invoice/
    └── list.vue                      # 我的发票
        └── [发票列表 + 下载PDF]
```

### 6.3 状态进度条组件

小程序账单详情页展示全流程状态：

```
[账单生成] → [商管审核] → [商户确认] → [付款] → [开票]
    ✓          ✓(2/2)       ✓          ✓        进行中...
```

每个节点根据状态高亮/灰显，点击可查看详情。

---

## 七、通知集成

### 7.1 通知模板注册

在 `NotificationTemplateRegistry` 中注册以下模板：

| 模板Key | 类型 | 业务域 | 收件角色/用户 | 触发时机 |
|---------|------|--------|-------------|---------|
| BILL_SUBMITTED | APPROVAL | BILL | operation_manager | 账单提交审核 |
| BILL_APPROVED | BUSINESS | BILL | finance_manager, merchant(创建人) | 账单审核通过 |
| BILL_REJECTED | APPROVAL | BILL | 提交人 | 账单驳回 |
| BILL_READY_FOR_CONFIRM | BUSINESS | BILL | merchant(创建人) | 账单待商户确认 |
| BILL_MERCHANT_CONFIRMED | BUSINESS | BILL | finance_manager | 商户已确认 |
| INVOICE_REQUEST_SUBMITTED | BUSINESS | INVOICE | finance_manager | 开票申请提交 |
| INVOICE_ISSUED | BUSINESS | INVOICE | merchant(创建人) | 发票开具成功 |
| INVOICE_FAILED | SYSTEM | INVOICE | finance_manager | 开票失败 |

### 7.2 通知内容示例

```java
// 账单待确认通知
register(NotificationTemplate.builder()
    .key("BILL_READY_FOR_CONFIRM")
    .type("BUSINESS")
    .titlePattern("账单待确认 - {bizNo}")
    .contentPattern("您有新的账单需要确认，金额：{amount}元，请及时处理")
    .linkPattern("/pages/bill/detail?id={bizId}")
    .notifyCreator(true)
    .priority("NORMAL")
    .bizType("BILL")
    .build());

// 发票开具成功通知
register(NotificationTemplate.builder()
    .key("INVOICE_ISSUED")
    .type("BUSINESS")
    .titlePattern("发票已开具 - {invoiceNo}")
    .contentPattern("您的发票已开具成功，金额：{amount}元")
    .linkPattern("/pages/invoice/detail?id={bizId}")
    .notifyCreator(true)
    .priority("NORMAL")
    .bizType("INVOICE")
    .build());
```

---

## 八、异常处理与重试机制

### 8.1 百旺接口异常处理策略

| 错误类型 | 处理策略 |
|---------|---------|
| 签名验证失败 (1001) | 立即失败，记录日志告警 |
| 业务参数错误 (2001-2003) | 立即失败，返回具体错误信息 |
| 系统异常/超时 (9999) | 自动重试 3 次，间隔 10 秒 |
| 开票中状态 | 标记为 INVOICING，定时轮询查询 |

### 8.2 重试实现

```java
@Retryable(
    value = { SocketTimeoutException.class, ConnectException.class },
    maxAttempts = 3,
    backoff = @Backoff(delay = 10000)
)
public InvoiceResult issue(InvoiceIssueCommand cmd) {
    // HTTP 调用百旺接口
}
```

### 8.3 定时轮询任务

```java
@Scheduled(fixedDelay = 300000) // 每5分钟
public void pollPendingInvoices() {
    // 查询状态为 INVOICING 且创建时间在 30 分钟内的记录
    // 调用百旺查询接口
    // 更新本地状态
}
```

### 8.4 幂等性保证

| 场景 | 保证机制 |
|-----|---------|
| 重复提交申请 | `bill_id` 唯一索引 |
| 重复调用开票 | `platform_request_id` 去重 |
| 重复红冲 | 状态检查 |

---

## 九、配置管理与多平台扩展

### 9.1 系统配置项

| 配置项 Key | 说明 | 示例值 |
|-----------|------|--------|
| `invoice.platform` | 开票平台 | `BAIWANG` / 其他平台 |
| `invoice.baiwang.appId` | 百旺 AppId | `BW_TEST_001` |
| `invoice.baiwang.appSecret` | 百旺 AppSecret | `***`（加密） |
| `invoice.baiwang.key` | 百旺 Key | `***`（加密） |
| `invoice.baiwang.baseUrl` | 百旺接口地址 | `https://openapi-test.baiwang.com` |

### 9.2 平台路由器实现

```java
@Component
public class InvoicePlatformRouter {

    private final SysConfigService configService;
    private final Map<String, InvoicePlatformService> platformMap;

    public InvoicePlatformService getActivePlatform() {
        String platform = configService.get("invoice.platform");
        return platformMap.get(platform);
    }
}
```

### 9.3 新增平台扩展示例

```java
@Service
public class PlaceholderInvoiceServiceImpl implements InvoicePlatformService {

    @Override
    public String getPlatformCode() {
        return "PLACEHOLDER";
    }

    @Override
    public InvoiceResult issue(InvoiceIssueCommand cmd) {
        throw new UnsupportedOperationException("该平台暂未实现");
    }
}
```

**扩展步骤：**
1. 新增 `XXXInvoiceServiceImpl` 实现类
2. 修改系统配置 `invoice.platform = XXX`
3. 无需修改任何业务代码

---

## 十、安全与权限

### 10.1 权限矩阵

| 操作 | 商户 | 营运经理 | 财务经理 | 超管 |
|-----|-----|---------|---------|-----|
| 查看自己账单 | ✓ | ✓ | ✓ | ✓ |
| 提交账单审批 | ✗ | ✓ | ✗ | ✓ |
| 审批账单 | ✗ | ✓(营运) | ✓(财务) | ✓ |
| 确认账单 | ✓(自己的) | ✗ | ✗ | ✓ |
| 创建开票申请 | ✓ | ✗ | ✗ | ✓ |
| 执行开票 | ✗ | ✗ | ✓ | ✓ |
| 发票红冲 | ✗ | ✗ | ✓ | ✓ |
| 查看所有发票 | ✗ | ✗ | ✓ | ✓ |

### 10.2 数据隔离

- **商户端**：WHERE merchant_id = 当前登录商户
- **后台**：支持按商户/部门/日期多维度查询，需相应权限

### 10.3 敏感数据保护

- **AppSecret/Key**：数据库 AES-256 加密存储
- **传输**：全链路 HTTPS
- **签名**：每次请求签名验证
- **操作日志**：所有关键操作记录 `sys_operation_log` 表

---

## 十一、测试策略

### 11.1 单元测试覆盖率

| 模块 | 目标覆盖率 |
|-----|----------|
| Service 层 | ≥ 80% |
| Controller 层 | ≥ 70% |
| Platform 实现类 | ≥ 75% |

### 11.2 集成测试场景

- 完整流程：账单生成→审核→确认→付款→申请→开票
- 合并开票：3 张账单合并 1 张发票
- 红冲流程：发票→红冲→重开
- 异常场景：签名错误、参数缺失、网络超时

### 11.3 Mock 测试策略

使用 WireMock 模拟百旺接口：
- 正常开票响应
- 签名错误响应 (1001)
- 系统超时响应 (9999)
- 开票中响应（需轮询）

### 11.4 API 测试脚本

使用 curl 覆盖所有 REST API，确保接口契约正确。

---

## 十二、实施计划

### 12.1 分阶段实施

| 阶段 | 内容 | 周期 |
|-----|------|------|
| 阶段一 | 基础架构（数据库表、接口定义、路由器） | 1-2 天 |
| 阶段二 | 账单审批流程（工作流对接、前端页面） | 2-3 天 |
| 阶段三 | 商户确认模块（确认接口、小程序页面） | 1-2 天 |
| 阶段四 | 开票申请模块（商户申请、后台管理） | 2 天 |
| 阶段五 | 百旺对接核心（开票/红冲/查询接口） | 3-4 天 |
| 阶段六 | 小程序集成（账单/发票页面） | 2 天 |
| 阶段七 | 通知集成（通知模板、触发逻辑） | 1 天 |
| 阶段八 | 测试与优化（单元测试、联调、文档） | 2-3 天 |

### 12.2 总周期估算

**总计：14-18 天**（单人开发）

### 12.3 里程碑交付物

| 里程碑 | 交付物 | 验收标准 |
|-------|--------|---------|
| M1: 架构就绪 | 数据库表、接口定义、路由器 | 编译通过，接口文档生成 |
| M2: 审批可用 | 账单审批流程 | 可提交审批、审批通过/驳回 |
| M3: 确认可用 | 商户确认功能 | 商户可确认账单 |
| M4: 申请可用 | 开票申请功能 | 商户可申请，后台可查看 |
| M5: 开票成功 | 百旺开票 | 可成功开具测试发票 |
| M6: 小程序上线 | 小程序页面 | 商户可申请、查看发票 |
| M7: 通知就绪 | 通知集成 | 关键节点通知正常发送 |
| M8: 验收通过 | 测试报告、文档 | 所有测试通过，文档齐全 |

---

## 十三、附录

### 13.1 百旺接口规范

详见：`docs/百旺数电票对接文档（V3版本）.md`

### 13.2 工作流引擎文档

工作流引擎位于 `backend/src/main/java/com/mallmanagesystem/workflow/`，参考合同审批实现。

### 13.3 通知系统文档

详见：`.claude/rules/50-notification-dev-spec.md`

### 13.4 操作日志规范

详见：`.claude/rules/60-operation-log-spec.md`

### 13.5 相关文件路径

**后端：**
- Entity: `backend/src/main/java/com/mallmanagesystem/entity/`
- Controller: `backend/src/main/java/com/mallmanagesystem/controller/`
- Service: `backend/src/main/java/com/mallmanagesystem/service/`
- Invoice: `backend/src/main/java/com/mallmanagesystem/invoice/`
- Workflow: `backend/src/main/java/com/mallmanagesystem/workflow/`

**前端：**
- 商管后台: `frontend/src/views/payment/`
- 小程序: `miniprogram/src/pages/`

**数据库：**
- SQL 脚本: `database/sql/` 和 `backend/src/main/resources/sql/`

---

**文档结束**
