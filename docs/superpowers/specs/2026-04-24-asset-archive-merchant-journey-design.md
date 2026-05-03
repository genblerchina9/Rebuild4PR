# 铺位档案 & 商户旅程 设计文档

> 日期: 2026-04-24
> 状态: 已确认

## 需求概述

### 需求1: 铺位档案（前生今世）
在招商工作台中点击具体铺位，可查看该铺位的全时间轴历史，包括所有历史合同、商户、品牌、经营数据、空置期，以及前瞻性的到期预警。

### 需求2: 商户全生命周期旅程
以商户为中心，用横向时间轴展示从首次接触到退场的完整生命周期：洽谈 → 意向 → 签约 → 装修 → 开业 → 经营 → 退场。

## 关键决策

| 决策项 | 结论 |
|--------|------|
| 功能入口 | 混合模式：铺位档案=工作台内 Drawer，商户旅程=独立页面 |
| 数据范围 | 全时间轴：过去历史 + 当前状态 + 未来预警 |
| 商户旅程视觉形式 | 横向时间轴 |
| 数据策略 | 纯聚合查询，不新建数据库表 |

## 一、铺位档案设计

### 1.1 入口与交互

- **入口**: 招商工作台右侧面板，新增"铺位档案"标签页（与现有"基本信息"、"招商进度"并列）
- **形式**: 右侧 Drawer，宽度 60%
- **触发**: 选中铺位后点击"铺位档案"Tab

### 1.2 数据来源

全部基于现有表聚合查询，不新建表：

| 数据项 | 来源表 | 查询逻辑 |
|--------|--------|----------|
| 历史合同 | `merchant_contract` | `WHERE asset_id = ? ORDER BY contract_start` |
| 商户/品牌 | `merchant_info` + `merchant_brand` | 通过合同关联 |
| 经营数据 | `merchant_sales_report` | `WHERE shop_id = ?` |
| 退场记录 | `contract_termination` | 通过合同关联 |
| 空置期 | 计算得出 | 前后合同日期间隔 |
| 前瞻预警 | 计算得出 | 合同到期日与当前日期比较 |

### 1.3 Drawer 布局

```
┌─────────────────────────────────────────────┐
│ 铺位 A-F1-003 档案                    [关闭] │
├─────────────────────────────────────────────┤
│ ┌─ 概览卡片 ──────────────────────────────┐ │
│ │ 面积: 120㎡ | 当前: 星巴克(经营中)       │ │
│ │ 累计入驻: 4家商户 | 累计空置: 180天      │ │
│ │ 平均租期: 2.3年 | 租金收益趋势 ↗        │ │
│ └──────────────────────────────────────────┘ │
│                                              │
│ ┌─ 时间轴 ────────────────────────────────┐ │
│ │                                          │ │
│ │ 2025-03 ━━━━━━● 星巴克 合同经营中        │ │
│ │   ├ 租期: 2025.03 ~ 2028.03              │ │
│ │   ├ 月均销售: ¥32万                      │ │
│ │   └ [查看合同] [查看销售]                 │ │
│ │                                          │ │
│ │ 2025-01 ━━● 空置期 (2个月)               │ │
│ │                                          │ │
│ │ 2022-06 ━━━━━━● 品牌B 已退场             │ │
│ │   ├ 租期: 2022.06 ~ 2024.12              │ │
│ │   ├ 退场原因: 合同到期不续                │ │
│ │   └ [查看详情]                            │ │
│ │                                          │ │
│ │ ... 更早记录 ...                          │ │
│ └──────────────────────────────────────────┘ │
│                                              │
│ ┌─ 前瞻信息 ──────────────────────────────┐ │
│ │ ⚠️ 当前合同将于 2028-03 到期              │ │
│ │ 建议提前 6 个月启动续约/招商              │ │
│ └──────────────────────────────────────────┘ │
└─────────────────────────────────────────────┘
```

### 1.4 概览统计项

- 当前状态（经营中/空置/装修中/已预订）
- 累计入驻商户数
- 累计空置天数
- 平均租期
- 当前合同剩余天数
- 租金收益趋势（简要）

### 1.5 时间轴事件类型

| 事件类型 | 图标 | 颜色 | 数据 |
|----------|------|------|------|
| 合同经营 | 绿色圆点 | success | 商户名、品牌、租期、月均销售 |
| 空置期 | 灰色圆点 | info | 空置时长 |
| 装修期 | 橙色圆点 | warning | 装修类型、周期 |
| 退场 | 红色圆点 | danger | 退场原因、退场日期 |
| 预订/意向 | 蓝色圆点 | primary | 商户名、意向状态 |

### 1.6 后端 API

**GET `/merchant/workbench/asset/{assetId}/archive`**

响应结构：
```java
AssetArchiveVO {
    Long assetId;
    String shopCode;
    String shopName;
    BigDecimal area;
    String currentStatus;        // OPERATING/VACANT/RENOVATING/RESERVED
    String currentMerchantName;
    String currentBrandName;
    Integer totalMerchants;       // 累计入驻商户数
    Integer totalVacantDays;      // 累计空置天数
    BigDecimal avgLeaseYears;     // 平均租期(年)
    Integer remainingDays;        // 当前合同剩余天数
    List<AssetTimelineEventVO> timelineEvents;  // 时间轴事件(按时间倒序)
}

AssetTimelineEventVO {
    String eventType;    // CONTRACT/VACANCY/RENOVATION/EXIT/INTENTION
    LocalDate startDate;
    LocalDate endDate;
    String merchantName;
    String brandName;
    Long contractId;
    String contractNo;
    BigDecimal monthlySalesAvg;  // 月均销售(经营期)
    String exitReason;           // 退场原因(EXIT期)
    BigDecimal rentAmount;       // 月租金
    String status;               // ACTIVE/COMPLETED/UPCOMING
}
```

### 1.7 前瞻信息计算逻辑

- 当前合同到期日在 6 个月内 → 显示到期预警
- 当前铺位空置 → 显示空置天数及招商建议
- 有进行中的意向/预订 → 显示预计入驻信息

---

## 二、商户旅程设计

### 2.1 入口与交互

- **入口**: 新增菜单"商户旅程"，路径 `/merchant/journey`
- **形式**: 独立页面
- **多入口**: 可从商户列表、铺位档案中的商户名链接跳转进入

### 2.2 数据来源

| 阶段 | 来源表 | 关键字段 |
|------|--------|----------|
| 首次接触 | `merchant_negotiation` | `create_time`, 洽谈轮次 |
| 意向达成 | `merchant_intention` | `intention_status`, `asset_id` |
| 正式签约 | `merchant_contract` | `contract_no`, `contract_start/end` |
| 装修进场 | `merchant_renovation` | `renovation_type`, 进度状态 |
| 日常经营 | `merchant_sales_report` | 月度销售数据 |
| 费用缴纳 | `payment_record` | 缴费记录 |
| 退场离场 | `contract_termination` | 退场原因、日期 |

### 2.3 页面布局

```
┌──────────────────────────────────────────────────┐
│ 商户旅程                              [搜索商户]  │
├──────────────────────────────────────────────────┤
│ ┌─ 商户概况 ───────────────────────────────────┐ │
│ │ [品牌Logo] 星巴克                              │ │
│ │ 首次接触: 2024-06 | 当前状态: 经营中           │ │
│ │ 关联铺位: A-F1-003 | 合同数: 1                 │ │
│ └───────────────────────────────────────────────┘ │
│                                                   │
│ ┌─ 横向时间轴 ────────────────────────────────┐  │
│ │                                              │  │
│ │  接触    意向    签约    装修    开业   经营   │  │
│ │   ●━━━━━━●━━━━━━●━━━━━━●━━━━━━●━━━━━━●     │  │
│ │  6月     7月    8月    9月    11月   →now     │  │
│ │  ↑选中                                       │  │
│ └──────────────────────────────────────────────┘  │
│                                                   │
│ ┌─ 阶段详情卡片 (根据选中节点动态展示) ─────────┐ │
│ │                                              │ │
│ │  [签约阶段]                                   │ │
│ │  合同编号: CT-2024-0089                       │ │
│ │  租赁铺位: A-F1-003 (120㎡)                   │ │
│ │  租期: 2024.09 ~ 2027.09                     │ │
│ │  租金模式: 固定租金 ¥15,000/月                │ │
│ │  审批状态: 已通过 ✓                           │ │
│ │                                              │ │
│ │  [查看合同] [查看铺位]                         │ │
│ └──────────────────────────────────────────────┘  │
│                                                   │
│ ┌─ 经营数据面板 ──────────────────────────────┐  │
│ │  月度销售趋势 (折线图)                        │  │
│ │  缴费记录摘要                                 │  │
│ └──────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────┘
```

### 2.4 时间轴阶段定义

| 阶段 | 标识 | 数据来源 | 详情内容 |
|------|------|----------|----------|
| 首次接触 | FIRST_CONTACT | negotiation | 洽谈轮次、带看记录、联系人 |
| 意向达成 | INTENTION | intention | 意向铺位、意向品牌、意向状态 |
| 合同签约 | CONTRACT_SIGNED | contract | 合同号、铺位、租期、租金模式 |
| 装修进场 | RENOVATION | renovation | 装修类型、开始/结束日期、进度 |
| 开业经营 | OPERATION | sales_report | 月度销售、销售趋势图 |
| 退场离场 | EXIT | termination | 退场原因、退场日期、费用结算 |

### 2.5 后端 API

**GET `/merchant/journey/{merchantId}`**

响应结构：
```java
MerchantJourneyVO {
    Long merchantId;
    String merchantName;
    String brandName;
    String brandLogo;
    String currentStatus;        // RECRUITING/NEGOTIATING/INTENTION/CONTRACTING/OPERATING/EXITED
    LocalDate firstContactDate;
    List<String> relatedShops;   // 关联铺位编码列表
    Integer contractCount;
    List<MerchantJourneyStageVO> stages;
    SalesSummaryVO salesSummary;
}

MerchantJourneyStageVO {
    String stageType;     // FIRST_CONTACT/INTENTION/CONTRACT_SIGNED/RENOVATION/OPERATION/EXIT
    LocalDate startDate;
    LocalDate endDate;
    String status;        // COMPLETED/IN_PROGRESS/UPCOMING
    Map<String, Object> details;  // 各阶段特有数据
}

SalesSummaryVO {
    BigDecimal totalSales;
    BigDecimal avgMonthlySales;
    List<MonthlySalesVO> monthlyTrend;  // 最近12个月
    Integer paymentRecordCount;
}
```

**GET `/merchant/journey/search`**

用于商户搜索下拉：
```java
List<MerchantSimpleVO> {
    Long merchantId;
    String merchantName;
    String brandName;
}
```

### 2.6 前端组件结构

```
views/merchant/journey/
├── index.vue                    # 商户旅程主页面
├── components/
│   ├── MerchantSelector.vue     # 商户搜索选择器
│   ├── JourneyTimeline.vue      # 横向时间轴组件
│   ├── StageDetailCard.vue      # 阶段详情卡片
│   └── SalesChartPanel.vue      # 经营数据面板
```

### 2.7 菜单配置

在 `sys_menu` 表新增菜单：
- 菜单名: 商户旅程
- 路径: `/merchant/journey`
- 图标: `Route` (Lucide)
- 父级: 招商管理
- 排序: 在"招商工作台"之后

---

## 三、后端新增类清单

### VO/DTO 类

| 类名 | 包路径 | 用途 |
|------|--------|------|
| `AssetArchiveVO` | `dto.asset` | 铺位档案响应 |
| `AssetTimelineEventVO` | `dto.asset` | 时间轴事件 |
| `MerchantJourneyVO` | `dto.merchant` | 商户旅程响应 |
| `MerchantJourneyStageVO` | `dto.merchant` | 旅程阶段 |
| `SalesSummaryVO` | `dto.merchant` | 销售摘要 |

### Service 层

| 类名 | 方法 | 说明 |
|------|------|------|
| `MerchantWorkbenchServiceImpl` | `getAssetArchive(Long assetId)` | 新增方法，聚合铺位档案数据 |
| `MerchantJourneyService` (新) | `getJourney(Long merchantId)` | 商户旅程数据聚合 |
| `MerchantJourneyService` (新) | `searchMerchants(String keyword)` | 商户搜索 |

### Controller 层

| 类名 | 端点 | 说明 |
|------|------|------|
| `MerchantWorkbenchController` | `GET /asset/{assetId}/archive` | 铺位档案接口 |
| `MerchantJourneyController` (新) | `GET /{merchantId}` | 商户旅程接口 |
| `MerchantJourneyController` (新) | `GET /search` | 商户搜索接口 |

---

## 四、前端新增文件清单

### 铺位档案（工作台增强）

| 文件 | 说明 |
|------|------|
| `components/AssetArchiveDrawer.vue` | 铺位档案 Drawer 组件 |
| `MerchantPanel.vue` 修改 | 增加"铺位档案"Tab |
| `workbench.js` 修改 | 新增 `getAssetArchive(assetId)` API |

### 商户旅程（新页面）

| 文件 | 说明 |
|------|------|
| `views/merchant/journey/index.vue` | 商户旅程主页面 |
| `views/merchant/journey/components/MerchantSelector.vue` | 商户搜索选择器 |
| `views/merchant/journey/components/JourneyTimeline.vue` | 横向时间轴 |
| `views/merchant/journey/components/StageDetailCard.vue` | 阶段详情卡片 |
| `views/merchant/journey/components/SalesChartPanel.vue` | 经营数据面板 |
| `api/merchant/journey.js` | API 封装 |

---

## 五、实现顺序建议

1. **后端先行**: 先实现铺位档案和商户旅程的聚合查询 API
2. **铺位档案前端**: 在工作台面板中集成
3. **商户旅程前端**: 新建独立页面
4. **联调测试**: 两个功能分别验证数据正确性

---

## 六、边界与约束

- 不新建数据库表，全部聚合查询
- 遵循现有代码规范（Java 8、Element Plus、Lucide Icons）
- 前端 ID prop 使用 `[String, Number]` 类型
- Drawer 内的 select/date-picker 使用 `:teleported="false"`
- 写操作接口加 `@Log` 注解（本需求为只读查询，不涉及）
