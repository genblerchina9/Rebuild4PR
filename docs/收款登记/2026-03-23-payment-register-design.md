# 收款登记页面设计规格

> 版本: v1.1 | 日期: 2026-03-23 | Review修订版

## 1. 概述

### 1.1 业务背景
收款登记是财务人员的核心操作之一：商户来交钱时，财务选择商户和对应账单，输入收款金额完成登记。现有实现（PaymentDialog.vue）嵌在合同详情中，只支持单账单、无独立入口，不便于日常高频操作。

### 1.2 设计目标
- 提供独立页面入口，支持从菜单直接访问
- 默认单账单模式，同时支持多账单批量收款
- 简化预收款冲抵操作（开关+总额，自动分配）
- 凭证和发票只读展示，不在此页面做审核操作
- 单页平铺式布局（方案B），通过折叠区控制信息密度

### 1.3 技术栈
- 前端：Vue 3 + Element Plus + 品牌色 #C49A6C
- 后端：Spring Boot + MyBatis-Plus，Java 8
- 路由：`/payment/register`

### 1.4 数据模型关键约束
商户与账单的关系链路：`merchant_info.id → merchant_contract.merchant_id → contract_payment_plan.contract_id`。
账单表 `contract_payment_plan` 无 `merchant_id` 列，需通过 `merchant_contract` 表 JOIN 查询。
商户选择器选择的是 `merchant_info.id`，查询账单时聚合该商户所有合同下的待收账单。

## 2. 页面结构

```
┌─────────────────────────────────────────────┐
│ 页头：← 返回  收款登记                        │
├─────────────────────────────────────────────┤
│ 区域1：商户选择 + 收款基本信息（一行表单）     │
├─────────────────────────────────────────────┤
│ 区域2：账单明细（核心操作区）                  │
│  表格 + 汇总栏                               │
├─────────────────────────────────────────────┤
│ 区域3：预收款冲抵（默认折叠）                  │
├─────────────────────────────────────────────┤
│ 区域4：凭证 & 发票（默认折叠，只读）           │
├═════════════════════════════════════════════┤
│ 底部固定栏：金额汇总 + 操作按钮               │
└─────────────────────────────────────────────┘
```

### 2.1 入口路由
- 路径：`/payment/register`
- 菜单位置：收付管理 → 收款登记
- 带参数入口：`/payment/register?merchantId=xxx&billIds=1,2,3`（从其他页面跳转时预填）
- URL 带 `billIds` 时：根据第一个 billId 反查 merchantId 并自动锁定商户

## 3. 区域详细设计

### 3.1 区域1：商户选择 + 收款基本信息

**布局**：4列网格表单（`grid-template-columns: repeat(4, 1fr)`），第二行备注 `span 2`。

| 字段 | 组件 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| 商户 | el-select 远程搜索 | 是 | 空（URL带参时预填） | 选后锁定，触发加载待收账单和预收款余额 |
| 收款日期 | el-date-picker | 是 | 今天 | — |
| 收款方式 | el-select | 否 | 银行转账 | 见下方枚举定义 |
| 银行回单号 | el-input | 否 | 空 | — |
| 收款人 | el-input（只读） | — | 当前登录用户 | 灰底只读 |
| 备注 | el-input | 否 | 空 | span 2列 |

**收款方式枚举**（与现有 `paymentMethod` 字段对齐）：

| 显示名 | 存储值 | 说明 |
|--------|--------|------|
| 银行转账 | BANK | 新增值 |
| 微信 | WECHAT | 已有 |
| 支付宝 | ALIPAY | 已有 |
| 现金 | CASH | 新增值 |
| 支票 | CHECK | 新增值 |

> 注：现有 `paymentChannel` 字段（MANUAL/WECHAT/ALIPAY/UNION）用于标识支付渠道来源，与此处的 `paymentMethod`（收款方式）是不同维度。提交时两个字段都传，`paymentChannel` 固定为 `MANUAL`（手工登记）。

**交互规则**：
- 商户选择器：输入关键字远程搜索，调用 `merchant_info` 查询，下拉显示「商户名 - 品牌名」
- 选中商户后：选择器变为只读态（灰底+锁图标），右侧出现「更换商户」文字按钮
- 点击「更换商户」：如已选账单，弹确认框"更换商户将清空已选账单和冲抵信息，确定？"
- URL 带 `merchantId` 参数时自动填入并锁定
- 选中商户后自动触发：加载该商户的待收账单列表（用于选择弹窗）、查询预收款余额

### 3.2 区域2：账单明细（核心操作区）

**卡片头部**：
- 左侧：标题"账单明细" + 已选笔数标签（如"3笔"）
- 右侧：「+ 选择账单」按钮（未选商户时 disabled）

**表格列定义**：

| 列 | 宽度 | 说明 |
|-----|------|------|
| 操作 | 40px | 删除按钮（×），移除该账单 |
| 账单编号 | 160px | 品牌色高亮，可点击跳转账单详情（新窗口） |
| 合同编号 | 140px | 关联的合同编号 |
| 账单周期 | 100px | 由 `periodStart` 格式化，如 2026-03 |
| 到期日 | 100px | `dueDate` 字段。逾期（< 今天）的显示红色 |
| 账单金额 | 120px | `totalAmount`，右对齐，等宽数字字体 |
| 已收金额 | 120px | `paidAmount`，右对齐，绿色 |
| 欠款金额 | 120px | `totalAmount - paidAmount`，右对齐，红色 |
| **本次收款** | 120px | **可编辑 el-input-number**，右对齐 |
| **滞纳金** | 100px | **可编辑 el-input-number**，右对齐，默认0 |

**汇总栏**（表格底部，bg-section 背景）：
`账单金额 ¥200,000 | 已收 ¥20,000 | 欠款 ¥180,000 | 本次收款 ¥130,000 | 滞纳金 ¥0`

**账单选择弹窗**：
- 触发：点击「+ 选择账单」
- 筛选条件：商户（已锁定）、账单状态（全部/已确认/部分收款/逾期）
- 可选状态范围：`CONFIRMED`、`PARTIAL`、`OVERDUE`（不含 `PENDING` 和 `REVIEWING`）
- 弹窗表格列：勾选框、账单编号、合同编号、账单周期、账单金额、已收金额、欠款金额、到期日、状态标签
- 底部显示：已选 N 笔，欠款金额 ¥xxx
- 已存在于表格中的账单不重复添加

**金额自动填充**：
- 账单添加到表格后，「本次收款」默认填入该账单的欠款金额（默认全额收款）
- 用户可手动修改

**校验规则**：
- 本次收款 ≥ 0
- 单个账单收款超过欠款金额时：提交时弹确认框"账单 BILL-xxx 收款金额超过欠款 ¥xxx，超出部分将记为预收款，是否继续？"

### 3.3 区域3：预收款冲抵（默认折叠）

**折叠头**：
- 左侧：「▸ 预收款冲抵」
- 右侧：`可用余额：¥80,000.00`
- 无预收款余额时：显示「该商户无可用预收款」，不可展开

**展开内容**：

```
[✓ 开关] 使用预收款冲抵

冲抵总额 [¥30,000.00  ]  [按欠款比例拆分]
提示：系统自动按各账单欠款比例分配冲抵金额

┌ 分配明细 ─────────────────────────────┐
│ 账单编号       欠款      占比    冲抵   │
│ BILL-0001  ¥80,000  44.4%  ¥13,333  │
│ BILL-0002  ¥50,000  27.8%  ¥8,333   │
│ BILL-0003  ¥50,000  27.8%  ¥8,334   │
│ 合计       ¥180,000  100%  ¥30,000  │
└───────────────────────────────────────┘
```

**交互规则**：
- 开关关闭：冲抵总额清零，分配明细隐藏
- 开关打开：冲抵总额输入框激活，默认值为0
- 输入冲抵总额后点击「按欠款比例拆分」或总额输入框 blur 时：自动计算分配
- 冲抵总额 ≤ 可用余额
- 冲抵总额 ≤ 所有账单的欠款总额
- 分配明细表**只读**，不支持手动逐笔调整

**分配算法**：
```
scale = 2（小数位数）
roundingMode = HALF_UP
每个账单的冲抵金额 = 冲抵总额 × (该账单欠款 / 欠款总额)，保留2位小数
尾差 = 冲抵总额 - Σ 各账单冲抵金额
尾差分配给欠款最大的账单（非最后一个，避免顺序依赖）
```

### 3.4 区域4：凭证 & 发票（默认折叠，只读）

**折叠头**：
- 左侧：「▸ 凭证 & 发票」
- 右侧：`1个凭证 · 2张发票`（动态统计）
- 无凭证且无发票时：显示「暂无相关凭证和发票」

**展开内容**：两栏并排

**左栏 - 收款凭证**：
- 数据来源：根据已选账单的 planId 调用 `GET /merchant/payment-voucher/plan/{planId}` 逐个查询后聚合
- 卡片展示：文件图标、文件名、金额、支付方式、上传时间、状态标签（待审核/已处理/已驳回）
- 纯只读，不做任何操作
- 无数据时显示「暂无凭证」

**右栏 - 已开发票**：
- 数据来源：根据已选账单的 billNo 调用 `GET /invoice/info/list?billNo={billNo}` 查询（复用已有发票查询接口）
- 卡片展示：发票号、发票类型、金额、开票日期、状态标签
- 纯只读，不做任何操作
- 无数据时显示「暂无发票」

**数据刷新**：已选账单变化时自动刷新凭证和发票数据

### 3.5 底部固定操作栏

**布局**：`position: sticky; bottom: 0`，白色背景 + 顶部边框 + box-shadow

**左侧金额汇总**：
| 指标 | 计算公式 | 颜色 |
|------|----------|------|
| 应收总额 | Σ 各账单欠款金额 | 品牌色 |
| 本次收款 | Σ 各账单本次收款 + 冲抵总额 | 品牌色 |
| 其中冲抵 | 冲抵总额 | 警告色(橙) |
| 现金收款 | 本次收款 - 冲抵总额 | 成功色(绿) |

**右侧操作按钮**：
- 「取消」：返回上一页
- 「确认登记收款」：主按钮，触发提交

### 3.6 提交流程

**提交前校验**：
1. 商户必选
2. 至少选一个账单
3. 收款日期必填
4. 至少有一个账单的「本次收款」> 0 或冲抵总额 > 0
5. 单个账单收款超过欠款时弹确认框

**提交数据结构**：
```json
{
  "merchantId": 123,
  "paymentDate": "2026-03-22",
  "paymentMethod": "BANK",
  "paymentChannel": "MANUAL",
  "bankReceiptNo": "...",
  "remark": "...",
  "billPayments": [
    {
      "planId": 1001,
      "paidAmount": 60000.00,
      "lateFeeAmount": 0,
      "offsetAmount": 13333.33
    },
    {
      "planId": 1002,
      "paidAmount": 40000.00,
      "lateFeeAmount": 0,
      "offsetAmount": 8333.33
    }
  ],
  "totalOffsetAmount": 30000.00
}
```

**事务性**：批量接口必须 `@Transactional`，全部成功或全部回滚。任一账单处理失败（如状态已变更）则整体失败并返回错误信息，指明是哪个账单出了什么问题。

**并发控制**：对每个 `contract_payment_plan` 记录使用乐观锁（基于 `update_time` 字段）。提交时检查记录的 `update_time` 与页面加载时一致，不一致则提示"账单 BILL-xxx 已被其他用户修改，请刷新后重试"。

**提交成功后**：
- 显示成功提示
- 跳转到收款记录列表页（或返回来源页）

## 4. 后端接口需求

### 4.1 需要新增的接口

| 接口 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 批量收款登记 | POST | `/merchant/payment-plan/batch-register` | 一次性处理多个账单的收款+冲抵，@Transactional |
| 查询商户预收款余额 | GET | `/merchant/prepayment/balance/{merchantId}` | 返回该商户可用的预收款总余额 |
| 查询商户待收账单 | GET | `/merchant/payment-plan/pending-by-merchant/{merchantId}` | 通过 merchant_contract JOIN 查询该商户所有合同下的待收账单 |

**@Log 注解要求**：
```java
// 批量收款登记
@Log(module = "收付计划", function = "批量收款登记", description = "批量收款登记",
     businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
```

**权限标识**：复用现有 `merchant:paymentPlan:pay` 权限（批量收款与单笔收款是同一操作的不同规模，不需要额外权限）。

### 4.2 可复用的现有接口

| 接口 | 用途 |
|------|------|
| `GET /merchant/payment-voucher/plan/{planId}` | 查询账单关联的凭证 |
| `GET /invoice/info/list?billNo={billNo}` | 查询账单关联的发票 |
| `POST /merchant/payment-plan/register-payment` | 单笔收款登记（批量接口内部复用此逻辑） |

## 5. 预收款冲抵数据模型

### 5.1 新建表：merchant_prepayment（商户预收款）

记录商户的预收款余额。每笔预收款来源可以是：意向金、押金、超额收款等。

```sql
CREATE TABLE `merchant_prepayment` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `merchant_id` BIGINT NOT NULL COMMENT '商户ID（merchant_info.id）',
  `prepayment_type` VARCHAR(30) NOT NULL COMMENT '预收款类型：INTENTION_DEPOSIT(意向金)/RENOVATION_DEPOSIT(装修押金)/UTILITY_DEPOSIT(水电押金)/OVERPAYMENT(超额收款)/OTHER(其他)',
  `total_amount` DECIMAL(12,2) NOT NULL COMMENT '原始金额',
  `used_amount` DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '已冲抵金额',
  `balance` DECIMAL(12,2) NOT NULL COMMENT '可用余额（= total_amount - used_amount）',
  `source_no` VARCHAR(64) COMMENT '来源单号（收款单号、合同号等）',
  `receive_date` DATE COMMENT '收款日期',
  `status` VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：AVAILABLE(可用)/EXHAUSTED(已用完)/REFUNDED(已退款)',
  `remark` VARCHAR(500) COMMENT '备注',
  `deleted` TINYINT DEFAULT 0,
  `create_by` VARCHAR(64),
  `create_time` DATETIME,
  `update_by` VARCHAR(64),
  `update_time` DATETIME,
  PRIMARY KEY (`id`),
  KEY `idx_merchant_id` (`merchant_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商户预收款表';
```

### 5.2 新建表：prepayment_offset_record（冲抵记录）

记录每次冲抵的明细，支持审计追溯。

```sql
CREATE TABLE `prepayment_offset_record` (
  `id` BIGINT NOT NULL COMMENT '主键ID',
  `prepayment_id` BIGINT NOT NULL COMMENT '预收款ID',
  `plan_id` BIGINT NOT NULL COMMENT '账单ID（contract_payment_plan.id）',
  `bill_no` VARCHAR(32) COMMENT '账单编号',
  `offset_amount` DECIMAL(12,2) NOT NULL COMMENT '冲抵金额',
  `offset_date` DATE NOT NULL COMMENT '冲抵日期',
  `batch_no` VARCHAR(64) COMMENT '批次号（同一次批量收款的所有冲抵记录共享）',
  `remark` VARCHAR(500),
  `deleted` TINYINT DEFAULT 0,
  `create_by` VARCHAR(64),
  `create_time` DATETIME,
  PRIMARY KEY (`id`),
  KEY `idx_prepayment_id` (`prepayment_id`),
  KEY `idx_plan_id` (`plan_id`),
  KEY `idx_batch_no` (`batch_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预收款冲抵记录表';
```

### 5.3 冲抵处理逻辑

在批量收款登记接口内（同一事务中）：
1. 查询该商户所有 `status = AVAILABLE` 的预收款记录
2. 按 `receive_date ASC` 排序（先收先抵）
3. 从预收款中扣减冲抵总额：遍历预收款记录，依次扣减 `balance`，更新 `used_amount`
4. 余额为0的记录 `status` 改为 `EXHAUSTED`
5. 为每个账单创建 `prepayment_offset_record` 记录
6. 更新各账单的 `paid_amount`（加上冲抵金额）

**并发安全**：预收款余额扣减使用 `UPDATE ... SET balance = balance - ? WHERE id = ? AND balance >= ?`，利用数据库行锁防止超扣。

## 6. 前端文件结构

```
frontend/src/
├── views/payment/
│   └── register/
│       └── index.vue              # 收款登记主页面
├── api/merchant/
│   └── paymentPlan.js             # 追加批量登记、商户待收账单、预收款余额等 API
└── locales/
    ├── zh-CN/payment.js           # 追加收款登记相关文案
    └── en-US/payment.js
```

## 7. 与现有实现的关系

- `PaymentDialog.vue`（合同详情内的收款弹窗）**保留**，作为快捷入口
- 新页面 `register/index.vue` 作为独立入口，功能更完整
- 单笔收款继续使用现有 `/register-payment` 接口，多笔收款使用新增 `/batch-register` 接口
- 不修改现有 PaymentDialog 的功能

## 8. 非功能需求

- **响应式**：1200px 以下表单改为 2 列，768px 以下改为 1 列
- **性能**：商户选择器使用防抖远程搜索（300ms），账单列表分页加载
- **安全**：复用现有权限标识 `merchant:paymentPlan:pay`
- **加载状态**：选择商户后显示 loading 骨架屏，API 返回后替换为实际内容

## 9. 边界场景处理

| 场景 | 处理方式 |
|------|----------|
| 提交时账单已被其他用户收款（状态变更） | 乐观锁检测，提示"账单已被修改，请刷新" |
| 两个财务同时冲抵同一笔预收款 | 数据库行锁 `balance >= ?` 防止超扣 |
| URL 带 billIds 但账单属于不同商户 | 取第一个 billId 的商户，忽略不属于该商户的 billIds |
| URL 带 billIds 但某个账单已全额收款 | 加载时自动过滤已收清账单，提示"N笔账单已收清，已自动过滤" |
| 商户无任何待收账单 | 账单选择弹窗显示空状态"该商户暂无待收账单" |
| 冲抵总额输入后，账单被删除导致欠款总额变小 | 自动重新校验：如冲抵总额 > 新的欠款总额，截断为欠款总额 |
