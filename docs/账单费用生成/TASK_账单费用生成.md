# TASK - 账单费用生成功能任务拆分

> 基于 DESIGN 文档的原子化任务分解。

---

## 任务依赖图

```mermaid
graph TB
    T1[T1: 数据库变更<br/>新增字段/索引/菜单] --> T2[T2: 后端Entity更新<br/>ContractPaymentPlan新增字段]
    T2 --> T3[T3: 修复月度费用生成算法<br/>面积/递增/逻辑修复]
    T2 --> T4[T4: 增强应付计划生成<br/>账单编号/冗余字段/保护]
    T3 --> T5[T5: 修复滞纳金计算<br/>读取分段配置]
    T4 --> T5
    T5 --> T6[T6: 新增全局账单查询API<br/>分页查询/逾期汇总]

    T3 --> T7[T7: 前端-月度费用Tab完善<br/>MonthlyFeeTable.vue]
    T5 --> T8[T8: 前端-收付计划Tab完善<br/>PaymentPlanTab.vue + 收款弹窗]
    T6 --> T9[T9: 前端-独立账单管理页面<br/>billing/index.vue]

    T7 --> T10[T10: i18n + 权限 + 菜单<br/>语言包/权限标识/菜单SQL]
    T8 --> T10
    T9 --> T10

    T10 --> T11[T11: 集成测试与验证<br/>编译/功能/数据校验]

    style T1 fill:#e1f5fe
    style T2 fill:#e1f5fe
    style T3 fill:#fff3e0
    style T4 fill:#fff3e0
    style T5 fill:#fff3e0
    style T6 fill:#fff3e0
    style T7 fill:#e8f5e9
    style T8 fill:#e8f5e9
    style T9 fill:#e8f5e9
    style T10 fill:#f3e5f5
    style T11 fill:#fce4ec
```

**颜色说明**: 蓝=数据层, 橙=后端Service, 绿=前端, 紫=配置, 红=验证

---

## 任务详细定义

### T1: 数据库变更

**输入契约**：
- 数据库连接可用
- 现有 contract_payment_plan 表结构

**输出契约**：
- contract_payment_plan 表新增 bill_no, contract_no, merchant_name, asset_name 字段
- 新增唯一索引 uk_bill_no
- 新增查询索引 idx_contract_no
- 新增菜单记录（账单管理）

**实现约束**：
- 使用 ALTER TABLE 添加字段，不影响现有数据
- 新增字段允许 NULL（兼容已有记录）
- SQL 文件放在 `backend/src/main/resources/sql/` 目录

**交付物**：
- `backend/src/main/resources/sql/31_payment_plan_billing.sql`

**验收标准**：
- SQL 执行无报错
- 表结构符合设计

---

### T2: 后端 Entity 更新

**输入契约**：T1 完成

**输出契约**：
- ContractPaymentPlan.java 新增 billNo, contractNo, merchantName, assetName 字段
- VO/DTO 如有需要同步更新

**实现约束**：
- 使用 @TableField 注解映射
- 字段类型与数据库一致

**交付物**：
- 修改 `ContractPaymentPlan.java`

**验收标准**：
- Maven 编译通过

---

### T3: 修复月度费用生成算法

**输入契约**：T2 完成

**输出契约**：
- 面积参数正确传入 calculateAmount()
- 递增按年度累计计算（第1年×1.0, 第2年×1.05...）
- SQM_MONTHLY 首尾月按天折算

**实现约束**：
- 修改 `ContractMonthlyFeeServiceImpl.java`
- 注入 `IMerchantContractService` 获取合同面积
- 新增 `calculateCompoundIncrease()` 私有方法
- 不改变 API 接口签名

**交付物**：
- 修改 `ContractMonthlyFeeServiceImpl.java`

**验收标准**：
- 面积100㎡, 单价80元/㎡/月 → monthlyAmount = 8000
- 递增5%, 3年合同 → 第1年8000, 第2年8400, 第3年8820
- 首月15天/30天 → 4000
- Maven 编译通过

---

### T4: 增强应付计划生成

**输入契约**：T2 完成

**输出契约**：
- 生成时填充 billNo, contractNo, merchantName, assetName
- 已有收款记录时拦截重新生成
- 跳过 planAmount=0 的空期
- 账单编号唯一

**实现约束**：
- 修改 `ContractPaymentPlanServiceImpl.java`
- 新增账单编号生成逻辑（可在 Service 内 private 方法实现）
- 需注入 `IMerchantContractService` 获取合同信息

**交付物**：
- 修改 `ContractPaymentPlanServiceImpl.java`

**验收标准**：
- 生成的计划包含 billNo、合同号、商户名
- 对已收款合同调用生成接口返回 400 错误
- Maven 编译通过

---

### T5: 修复滞纳金计算

**输入契约**：T3, T4 完成

**输出契约**：
- 从 ContractPeriod 读取 lateFeeEnabled, lateFeeType, lateFeeValue, lateFeeCap, graceDays
- 支持 FIXED, PERCENT_DAILY, PERCENT_ONCE 三种计算方式
- 正确应用宽限期和上限

**实现约束**：
- 修改 `ContractPaymentPlanServiceImpl.calculateLateFee()`
- 需通过 periodService 查找对应分段配置

**交付物**：
- 修改 `ContractPaymentPlanServiceImpl.java`

**验收标准**：
- 宽限期3天内不产生滞纳金
- PERCENT_DAILY: 0.05%/天，逾期10天，金额10000 → 滞纳金50元
- 上限10% → 最多1000元
- Maven 编译通过

---

### T6: 新增全局账单查询 API

**输入契约**：T4 完成

**输出契约**：
- GET /merchant/payment-plan/page 分页查询
- GET /merchant/payment-plan/overdue-summary 逾期汇总
- 支持按合同号、商户名、状态、日期范围筛选

**实现约束**：
- 在 `ContractPaymentPlanController` 中新增接口
- 在 `ContractPaymentPlanServiceImpl` 中新增 Service 方法
- 可能需要新建 Mapper XML 自定义查询（JOIN 合同表）
  或利用冗余字段直接查询

**交付物**：
- 修改 Controller, Service, 可能新增 Mapper XML
- 新增 `PaymentPlanPageVO` 如有需要

**验收标准**：
- curl 测试分页查询正常
- 状态筛选结果正确
- 模糊搜索正常
- Maven 编译通过

---

### T7: 前端 — 月度费用 Tab 完善

**输入契约**：T3 后端接口可用

**输出契约**：
- 完整的月度费用展示表格
- 生成/重新生成按钮
- 费用汇总区域
- 免租标记和递增标记
- 导出功能（如后端支持）

**实现约束**：
- 使用 el-table（合同详情内，数据量不大）
- 遵循 i18n 规范
- Dialog 内 select 加 teleported=false
- 接收 ID 类型 prop 用 [String, Number]

**交付物**：
- 完善 `MonthlyFeeTable.vue`
- 如需，新增 `MonthlyFeeSummary.vue`

**验收标准**：
- 数据正确展示
- 生成按钮正常工作
- 免租行灰色样式
- vite build 编译通过

---

### T8: 前端 — 收付计划 Tab 完善

**输入契约**：T5 后端接口可用

**输出契约**：
- 完整的收付计划表格
- 汇总卡片（应收/已收/待收/逾期）
- 生成/重新生成按钮（含保护逻辑）
- 收款登记弹窗
- 逾期状态刷新
- 状态 Tag 样式

**实现约束**：
- 使用 el-table
- 收款弹窗独立组件 PaymentDialog.vue
- 金额格式化展示
- 状态颜色：待付default、已付success、部分warning、逾期danger

**交付物**：
- 完善 `PaymentPlanTab.vue`
- 新建 `PaymentSummaryCards.vue`
- 新建 `PaymentDialog.vue`

**验收标准**：
- 汇总卡片数据正确
- 收款弹窗正常工作
- 逾期行红色高亮
- vite build 编译通过

---

### T9: 前端 — 独立账单管理页面

**输入契约**：T6 后端接口可用

**输出契约**：
- 独立路由 /merchant/billing
- 搜索筛选区域
- 全局汇总卡片
- 跨合同账单列表（vxe-table）
- 支持导出/打印
- 收款操作（复用 PaymentDialog）

**实现约束**：
- 使用 vxe-table（跨合同大数据量 + 导出需求）
- 按 30-table-design-spec.md 规范
- 新建 billing API 文件

**交付物**：
- 新建 `src/views/merchant/billing/index.vue`
- 新建 `src/api/merchant/billing.js`
- 修改路由配置（如需前端路由）

**验收标准**：
- 页面可访问
- 数据正确展示
- 筛选功能正常
- 导出功能正常
- vite build 编译通过

---

### T10: i18n + 权限 + 菜单

**输入契约**：T7-T9 完成

**输出契约**：
- zh-CN/merchant.js 和 en-US/merchant.js 新增账单相关 i18n 键
- zh-CN/menu.js 和 en-US/menu.js 新增账单管理菜单翻译
- 所有页面文本使用 t() 函数
- 权限标识配置正确

**实现约束**：
- 遵循 40-i18n-design-spec.md 规范
- 复用 common.* 通用键
- 同步双语

**交付物**：
- 修改 zh-CN/merchant.js, en-US/merchant.js
- 修改 zh-CN/menu.js, en-US/menu.js
- 确认所有新增文本无硬编码

**验收标准**：
- 切换中英文所有文本正确翻译
- 无 console 报错

---

### T11: 集成测试与验证

**输入契约**：T1-T10 全部完成

**输出契约**：
- 前端 vite build 编译通过
- 后端 Maven 编译通过
- 端到端功能流程验证

**验收标准**：

| # | 测试场景 | 预期结果 |
|---|----------|----------|
| 1 | 创建合同 → 配置分段 → 添加费用项 | 数据保存成功 |
| 2 | 生成月度费用 | 金额 = 单价 × 面积 × 天数比例 |
| 3 | 验证免租期 | 免租月 actualAmount = 0 |
| 4 | 验证递增 | 第2年 = 第1年 × (1+递增率) |
| 5 | 生成应付计划 | 按期数汇总，包含账单编号 |
| 6 | 收款登记 | 状态正确变更 |
| 7 | 已收款后重新生成 | 拦截提示 |
| 8 | 逾期状态刷新 | 滞纳金计算正确 |
| 9 | 独立账单页面 | 跨合同查询正常 |
| 10 | 导出功能 | Excel 文件下载成功 |
| 11 | 中英文切换 | 所有文本正确 |

---

## 执行顺序建议

```
Phase 1 (后端修复): T1 → T2 → T3 + T4 (可并行) → T5 → T6
Phase 2 (前端开发): T7 + T8 + T9 (可并行，但依赖后端)
Phase 3 (收尾):     T10 → T11
```

**可并行任务**：
- T3 和 T4 无相互依赖，可并行
- T7、T8、T9 为独立前端组件，可并行（但 T8 复用 T7 的 PaymentDialog）

**关键路径**：T1 → T2 → T3 → T5 → T6 → T9 → T10 → T11

---

## 工作量评估

| 任务 | 复杂度 | 文件数 |
|------|--------|--------|
| T1 数据库变更 | 低 | 1 SQL |
| T2 Entity更新 | 低 | 1 Java |
| T3 月度费用修复 | 中 | 1 Java |
| T4 应付计划增强 | 中 | 1 Java |
| T5 滞纳金修复 | 低 | 1 Java |
| T6 全局查询API | 中 | 2-3 Java |
| T7 月度费用UI | 中 | 1-2 Vue |
| T8 收付计划UI | 高 | 3 Vue |
| T9 账单管理页面 | 高 | 2-3 Vue + 1 JS |
| T10 i18n/权限 | 中 | 4 JS |
| T11 集成测试 | 低 | 0 |
