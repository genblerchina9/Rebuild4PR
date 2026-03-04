# ALIGNMENT - 业务单据打印系统

> 阶段1: Align（对齐阶段）— 模糊需求 → 精确规范

## 1. 项目上下文

### 1.1 技术栈

| 层 | 技术 |
|---|------|
| 前端 | Vue 3.4 + Element Plus + VxeTable + vue-print-next 1.1.6 |
| 后端 | Spring Boot 3.2 + MyBatis-Plus + Java 8 |
| 样式 | SCSS + CSS Variables 主题系统 |
| 国际化 | vue-i18n（zh-CN / en-US） |

### 1.2 现有打印能力

| 能力 | 位置 | 说明 |
|------|------|------|
| `vue-print-next` | `main.js` L97 注册 `v-print` 指令 | 已安装，仅 BillDetailDialog 使用 |
| 账单打印 | `BillDetailDialog.vue` L264-268 | 用 `VuePrintNext({ el: '#billPrintArea' })` 打印账单详情 |
| VxeTable 导出/打印 | `vxe-table.js` L55-56 | 表格数据的 CSV/HTML 导出和内置打印 |
| 打印 CSS | `index.scss` L709-713 | 仅 `.no-print { display: none }` |
| VxeTable 打印样式 | `vxe-table-theme.scss` L212-238 | 隐藏工具栏/分页，设置边框颜色 |

### 1.3 已有数据接口

| 业务 | 获取详情 API | 返回类型 |
|------|-------------|---------|
| 合同 | `GET /merchant/contract/{id}` | ContractDetailVO（~50字段） |
| 账单 | `GET /merchant/payment-plan/contract/{contractId}` | List\<ContractPaymentPlan\> |
| 月度费用 | `GET /merchant/monthly-fee/contract/{contractId}` | List\<ContractMonthlyFee\> |
| 装修 | `GET /api/operation/renovation/{id}` | MerchantRenovation（~40字段） |
| 通知 | `GET /api/notification/list` | List\<NotificationVO\> |

### 1.4 已有工具函数

- `formatMoney(value)` — 金额格式化（千分位 + 2位小数）
- `parseTime(time, pattern)` — 日期格式化
- `t('key')` — i18n 翻译

---

## 2. 原始需求理解

用户需要一个**业务单据打印系统**，能够针对不同业务类型生成定制化的打印文档：

### 2.1 用户确认的方案方向

> "基础需求用纯前端模板快速实现，高级 PDF 需求在前端模板基础上叠加后端 PDF 生成，兼顾灵活性和规范性。"

**两阶段实施**：
1. **阶段 A（前端打印）**：Vue 打印模板组件 + `vue-print-next` + `@media print` CSS
2. **阶段 B（后端 PDF）**：复用前端模板的 HTML 结构，后端渲染 PDF 供下载/归档

---

## 3. 需求边界确认

### 3.1 纳入范围（本次实施 — 阶段 A）

| 单据类型 | 触发位置 | 预期效果 |
|---------|---------|---------|
| **招商合同** | 合同详情页"打印"按钮 | A4纵向，甲乙方信息 + 商铺 + 租金条款 + 费用条件 + 特殊条款 + 签章区 |
| **账单/缴费通知单** | 账单列表"打印"按钮 / 账单详情"打印" | A4纵向，商户信息 + 费用明细表 + 合计 + 应付截止 |
| **月度费用明细** | 合同详情 > 月度费用Tab"打印" | A4纵向/横向，按期汇总的费用分解表 |
| **装修通知单** | 装修管理"打印进场通知" | A4纵向，装修信息 + 时间计划 + 注意事项 + 签章区 |
| **催缴通知单** | 账单列表（逾期状态）"催缴通知" | A4纵向，致函格式 + 欠费明细 + 滞纳金 + 限期要求 |

### 3.2 暂不纳入（阶段 B — 后端 PDF）

- 后端 PDF 生成接口
- PDF 文件存储与归档
- 批量打印 / 批量导出 PDF
- 电子签章对接
- 打印模板管理后台（在线编辑模板）

### 3.3 明确不做

- 票据套打（需专用硬件对接）
- 邮件/短信发送 PDF 附件
- 打印日志审计

---

## 4. 技术实现方案概要

### 4.1 前端架构

```
components/PrintPreview/
├── PrintPreviewDialog.vue        # 统一打印预览弹窗（全屏预览 + 打印/关闭）
├── PrintWrapper.vue              # 打印区域包装器（纸张模拟 + 打印样式隔离）
├── templates/                    # 各业务单据模板
│   ├── ContractPrintTemplate.vue       # 招商合同打印模板
│   ├── BillPrintTemplate.vue           # 账单/缴费通知单模板
│   ├── MonthlyFeePrintTemplate.vue     # 月度费用明细模板
│   ├── RenovationNoticePrintTemplate.vue  # 装修进场通知单模板
│   └── CollectionNoticePrintTemplate.vue  # 催缴通知单模板
└── styles/
    └── print.scss                # 统一打印样式（纸张、字号、边距、分页）
```

### 4.2 使用方式

```vue
<!-- 任何业务页面中 -->
<PrintPreviewDialog
  v-model="showPrint"
  template="contract"
  :data="contractDetail"
/>
```

### 4.3 打印样式策略

- 模板内部使用**纯 HTML + CSS**排版，不依赖 Element Plus 组件
- 统一 `print.scss` 定义 A4 纸张尺寸、字号、边距、分页规则
- 使用 `page-break-before/after/inside` 控制分页
- 表格使用原生 `<table>` 确保打印一致性

---

## 5. 疑问与决策点

### Q1: 合同打印的内容范围

合同详情有 ~50 个字段，打印模板是否需要**全部字段**，还是只打印**核心条款**？

**建议**：打印核心条款（甲乙方、商铺、租期、租金、费用、押金、特殊条款、签章区），非核心字段（审批状态、创建人、更新时间等内部管理字段）不打印。

**→ 等待确认**

### Q2: 打印模板是否需要公司 Logo / 抬头

正式单据（合同、催缴通知单）是否需要在顶部显示公司 Logo 和公司名称抬头？

**建议**：需要。可在系统设置中配置公司名称和 Logo 图片 URL，模板中引用。

**→ 等待确认**

### Q3: 签章区的实现方式

合同和通知单需要签章区，当前是否只需要**预留空白签章位置**（打印后手动盖章），还是需要支持**电子签章图片**？

**建议**：当前阶段只预留空白位置 + 虚线框 + 文字标注（甲方盖章、乙方盖章、日期），电子签章留到阶段 B。

**→ 等待确认**

### Q4: 催缴通知单的逾期计算规则

催缴通知单需要显示滞纳金，滞纳金计算规则是否已在系统中实现？是否直接使用 `lateFeeAmount` 字段值？

**建议**：直接使用后端返回的 `lateFeeAmount` 和 `overdueDays`，不在前端重新计算。

**→ 自动决策（使用已有字段）**

### Q5: 打印预览是否需要缩放功能

打印预览弹窗是否需要支持缩放（放大/缩小预览），还是固定 A4 比例展示即可？

**建议**：固定 A4 比例展示，不做缩放功能。保持简洁。

**→ 自动决策（固定比例）**

### Q6: i18n 国际化

打印模板是否需要支持中英文切换？考虑到合同等正式文件通常固定为中文。

**建议**：打印模板中的固定文字（如"甲方"、"乙方"、"合计"等）使用中文硬编码，不走 i18n。业务数据（商户名、合同号等）照常显示。

**→ 等待确认**

---

## 6. 验收标准

### 功能验收

- [ ] 合同详情页点击"打印"，弹出预览窗口，展示完整合同排版，点击打印调起浏览器打印
- [ ] 账单列表/详情点击"打印"，弹出缴费通知单预览，包含费用明细表和合计
- [ ] 月度费用 Tab 点击"打印"，弹出费用明细汇总表预览
- [ ] 装修管理点击"打印进场通知"，弹出装修通知单预览
- [ ] 逾期账单点击"催缴通知"，弹出催缴通知单预览
- [ ] 所有模板打印输出排版整齐，无错位、截断
- [ ] 表格不被页面边界切断（跨页时有续表表头）

### 技术验收

- [ ] 打印模板为独立 Vue 组件，不依赖 Element Plus 组件
- [ ] 统一的打印预览弹窗，支持所有模板类型
- [ ] 打印样式与页面样式隔离，不影响正常页面显示
- [ ] Chrome / Edge 浏览器打印效果一致
- [ ] 代码复用现有工具函数（formatMoney、parseTime）
