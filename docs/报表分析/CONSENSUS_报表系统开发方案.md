# 报表系统设计与开发方案

> 基于《购物中心系统经营管理数据分析报表设计方案》，结合现有系统已实现功能，制定分阶段开发计划。

---

## 一、现状盘点：已有 vs 缺失

### 1.1 已实现的报表（6 个）

| # | 报表名称 | 后端API | 前端页面 | 覆盖需求 |
|---|---------|---------|---------|---------|
| 1 | 铺位台账 | `/report/asset/shop-ledger` | `report/asset/ShopLedger.vue` | 空置铺位分析（部分） |
| 2 | 出租率分析 | `/report/asset/lease-rate` | `report/asset/LeaseRateAnalysis.vue` | 出租率全景分析（部分） |
| 3 | 合同到期预警 | `/report/asset/contract-expiry` | `report/asset/ContractExpiry.vue` | 租户签约明细（部分） |
| 4 | 招商进度总览 | `/report/leasing/progress` | `report/leasing/ProgressOverview.vue` | 招商进度跟踪（部分） |
| 5 | 收入月报 | `/report/finance/revenue-monthly` | `report/finance/RevenueMonthly.vue` | 收入构成分析（部分） |
| 6 | 收缴预警 | `/report/finance/collection-alert` | `report/finance/CollectionAlert.vue` | 租金收缴报表（部分） |

### 1.2 占位但未实现的页面（3 个）

| # | 页面 | 路径 | 状态 |
|---|------|------|------|
| 1 | 总经理驾驶舱 | `report/dashboard/index.vue` | 占位符 "功能开发中" |
| 2 | 销售报表 | `reports/sales/index.vue` | 占位符 "功能开发中" |
| 3 | 客流报表 | `reports/traffic/index.vue` | 占位符 "功能开发中" |

### 1.3 可用的数据源

| 数据域 | 核心表 | 关键字段 |
|--------|--------|---------|
| 资产/铺位 | `asset_shop`, `asset_floor`, `asset_building` | 面积、状态、业态、楼层 |
| 合同 | `merchant_contract` | 合同金额、期限、状态、业态 |
| 费用/账单 | `contract_monthly_fee`, `contract_payment_plan` | 应收、实收、逾期、费用类型 |
| 商户/品牌 | `merchant_info`, `merchant_brand` | 商户级别、业态、品牌 |
| 销售 | `merchant_sales_report` | 销售额、月份、审核状态 |
| 意向/洽谈 | `merchant_intention`, `merchant_negotiation` | 意向状态、洽谈进度 |
| 装修/开业 | `merchant_renovation` | 装修状态、进场日期 |
| 工单 | `wo_work_order` | 工单类型、状态、处理时长 |
| 业态规划 | `org_business_ratio`, `floor_business_ratio` | 目标占比、当前占比 |
| 押金 | `merchant_deposit` | 押金类型、余额 |

### 1.4 暂无数据源的报表

以下报表需要外部系统数据，当前系统暂不包含：

| 报表 | 缺失数据 | 建议 |
|------|---------|------|
| 客流转化分析表 | 客流计数系统数据 | 保留占位，接入后再开发 |
| 会员运营分析表 | 会员系统数据 | 保留占位，接入后再开发 |
| 停车管理报表 | 停车场系统数据 | 保留占位，接入后再开发 |
| 能耗分析报表 | 水电气抄表数据 | 可基于水电煤抄表模块开发 |
| 保洁/安保巡检报表 | 巡检系统数据 | 保留占位，接入后再开发 |
| 成本费用管控报表 | 成本核算数据 | 需要财务成本模块支持 |

---

## 二、总体架构设计

### 2.1 技术方案

```
前端（Vue 3 + Element Plus + ECharts）
├── report/                    # 报表中心（已有菜单结构）
│   ├── dashboard/             # 总经理驾驶舱
│   ├── asset/                 # 资产报表（已实现3个）
│   ├── leasing/               # 招商报表（已实现1个）
│   ├── finance/               # 财务报表（已实现2个）
│   ├── operation/             # 营运报表（新增）
│   ├── property/              # 物业报表（新增）
│   └── marketing/             # 企划报表（新增）
│
后端（Spring Boot + MyBatis-Plus）
├── controller/ReportController.java       # 已有，扩展新接口
├── controller/DashboardController.java    # 已有，扩展驾驶舱
├── mapper/ReportMapper.xml               # 已有，扩展新SQL
├── service/ReportServiceImpl.java        # 已有，扩展新方法
└── vo/report/                            # 已有，新增VO类
```

### 2.2 复用策略

- **后端**：在现有 `ReportController` + `ReportMapper.xml` + `ReportServiceImpl` 上扩展，不新建 Controller
- **前端**：在现有 `report/` 目录下按部门新增子目录，复用现有的 ECharts 图表模式
- **菜单**：在 `sys_menu` 中新增二级目录（营运报表、物业报表、企划报表）和子菜单
- **权限**：遵循现有 `report:{module}:{action}` 命名规范

### 2.3 通用筛选器组件

新建一个通用的报表筛选器组件 `ReportFilter.vue`，统一支持：

- 时间范围（日/周/月/季/年）
- 楼栋/楼层级联
- 业态选择
- 导出按钮

---

## 三、分阶段开发计划

### 第一阶段：核心报表增强 + 营运报表（优先级最高）

> 目标：补齐现有6个报表的缺失指标，新增销售/坪效分析

#### T1：招商进度跟踪表（增强现有）

**现状**：有招商进度总览（进度分布饼图、楼层签约率、业态签约情况）
**需增强**：
- 新增「签约周期」指标（从意向创建到合同签约的平均天数）
- 新增「剩余可租面积」实时计算
- 新增「待租铺位数量」趋势折线（按月）

**数据源**：`asset_shop` + `merchant_contract` + `merchant_intention`
**可视化**：折线图（进度趋势）+ 表格（铺位明细）

#### T2：出租率全景分析（增强现有）

**现状**：有按楼层/业态的出租率柱状图
**需增强**：
- 新增「空置铺位分布热力图」（结合资产可视化楼层图）
- 新增「空置铺位明细列表」带面积/空置时长
- 新增同比/环比趋势

**数据源**：`asset_shop` + `asset_floor` + `asset_building`
**可视化**：热力图 + 饼图（业态占比）+ 趋势折线图

#### T3：销售与坪效分析表（**新建**）

**核心指标**：
- 总销售额、业态销售额占比
- 单铺坪效（销售额/套内面积）
- 坪效 TOP10 / 末10 租户
- 同比/环比增长

**数据源**：`merchant_sales_report` + `asset_shop`
**后端**：
```
GET /report/operation/sales-efficiency
参数: startMonth, endMonth, floorId, businessType
返回: SalesEfficiencyVO { totalSales, salesByBusinessType[], topShops[], bottomShops[], monthlyTrend[] }
```

**前端**：柱状图（业态销售）+ 散点图（坪效分布）+ 表格（明细）

#### T4：租户经营异动监控表（**新建**）

**核心指标**：
- 销售额环比下滑≥20%的租户列表
- 连续3月坪效低于行业均值的预警
- 经营达标率

**数据源**：`merchant_sales_report`（需至少3个月数据才有意义）
**后端**：
```
GET /report/operation/merchant-anomaly
参数: period(MONTH/QUARTER), floorId, businessType
返回: MerchantAnomalyVO { decliningMerchants[], lowEfficiencyWarnings[], healthDistribution }
```

**前端**：红黄绿预警表格 + 折线图（异动趋势）

#### T5：总经理驾驶舱（**新建**）

**核心指标**（整合各模块核心数据一页展示）：
- 出租率、收缴率、当月销售额、坪效
- 招商进度（签约率/开业率）
- 逾期账单金额/数量
- 到期合同数量
- 维修工单处理率

**数据源**：复用各 ReportService 方法 + DashboardService
**前端**：KPI卡片 + 小型图表（仪表盘/环形图/趋势线），参考万达商管1页展示

---

### 第二阶段：招商深化 + 财务增强

#### T6：品牌落位适配度报表（**新建**）

**核心指标**：
- 业态占比（实际 vs 目标），利用 `org_business_ratio` / `floor_business_ratio` 已有数据
- 品牌级别分布（顶奢/高端/大众），利用 `merchant_info.merchant_level`
- 租户重合度分析

**数据源**：`org_business_ratio` + `floor_business_ratio` + `merchant_info`
**后端**：
```
GET /report/leasing/brand-positioning
参数: orgId, floorId
返回: BrandPositioningVO { actualVsTarget[], brandLevelDistribution[], floorRatios[] }
```

**前端**：雷达图（实际vs目标）+ 柱状图（品牌级别）

#### T7：空置铺位分析报表（**新建**）

**核心指标**：
- 空置铺位编号、空置时长、面积
- 业态、意向租户数量
- 招商推进阶段
- 优先级排序（空置时长越长优先级越高）

**数据源**：`asset_shop` + `merchant_intention` + `merchant_negotiation`
**后端**：
```
GET /report/leasing/vacant-analysis
参数: buildingId, floorId, businessType, sortBy(VACANCY_DURATION/AREA)
返回: VacantAnalysisVO { summary{}, vacantShops[] }
```

**前端**：列表（带优先级排序和进度标识）+ 面积占比图

#### T8：收缴率分析增强（增强现有）

**现状**：有收缴预警（汇总统计 + 逾期分布）
**需增强**：
- 按业态/租户维度的收缴率
- 收缴率趋势折线图（按月）
- 逾期明细表格（租户名、合同号、逾期金额、逾期天数）
- 一键导出逾期明细

**数据源**：`contract_payment_plan` + `merchant_contract` + `merchant_info`
**后端**：扩展现有 `getCollectionAlert()` 方法

#### T9：收入构成分析增强（增强现有）

**现状**：有收入月报（月度趋势 + 费用项构成）
**需增强**：
- 按收入来源分类（租金/物业费/停车费/广告位/其他）
- 同比/环比分析
- 预算 vs 实际对比

**数据源**：`contract_monthly_fee` + `base_fee_item`

#### T10：业态组合效益报表（**新建**）

**核心指标**：
- 业态销售额贡献占比
- 业态坪效对比
- 业态联动分析（相邻业态的客流带动关系 — 简化为面积配比与销售贡献的关联度）

**数据源**：`merchant_sales_report` + `asset_shop` + `base_business_type`
**后端**：
```
GET /report/operation/business-type-performance
参数: startMonth, endMonth
返回: BizTypePerformanceVO { salesContribution[], efficiencyComparison[], areaAnalysis[] }
```

---

### 第三阶段：物业报表 + 数据驾驶舱

#### T11：维修工单处理报表（**新建**）

**核心指标**：
- 工单数量（按月/类型）
- 处理时长（平均/最长）
- 工单类型分布（水电/空调/消防）
- 满意度统计

**数据源**：`wo_work_order`
**后端**：
```
GET /report/property/work-order-stats
参数: startMonth, endMonth, orderType, buildingId
返回: WorkOrderStatsVO { totalCount, avgHandleTime, typeDistribution[], monthlyTrend[] }
```

**前端**：柱状图（工单类型）+ 折线图（处理时长趋势）

#### T12：设施设备完好率报表（**新建**）

> 注：当前系统暂无独立的设备管理模块，建议基于工单类型"维修"做简化版

**核心指标**：
- 各类设备维修工单数量
- 维修响应及时率（24小时内处理）
- 设备故障频率统计

**数据源**：`wo_work_order`（按 subtype 分类统计）

#### T13：广告位经营报表（**新建**）

**核心指标**：
- 广告位出租率
- 广告收入
- 单广告位收益
- 客户续约率

**数据源**：`asset_advertising`（已有实体）+ 合同数据
**后端**：
```
GET /report/marketing/advertising-stats
参数: startMonth, endMonth
返回: AdStatsVO { occupancyRate, totalRevenue, adPerformance[], renewalRate }
```

#### T14：营销活动效果分析表（**新建**）

> 注：当前系统暂无营销活动模块，需先确认是否有活动数据表。
> 若无数据，可先搭建框架页面，预留数据接口。

#### T15：自定义报表平台 + 高级筛选

- 统一的报表筛选器组件（时间/楼层/业态/导出）
- 报表数据导出（Excel/CSV）
- 报表订阅（定期推送系统通知）

---

## 四、技术实现要点

### 4.1 后端开发规范

每个新报表接口遵循现有模式：

```java
// ReportController.java 新增接口
@GetMapping("/operation/sales-efficiency")
@PreAuthorize("hasAuthority('report:operation:salesEfficiency')")
public Result<SalesEfficiencyVO> getSalesEfficiency(
        @RequestParam(required = false) String startMonth,
        @RequestParam(required = false) String endMonth,
        @RequestParam(required = false) Long floorId,
        @RequestParam(required = false) String businessType) {
    return Result.success(reportService.getSalesEfficiency(startMonth, endMonth, floorId, businessType));
}
```

```xml
<!-- ReportMapper.xml 新增SQL -->
<select id="selectSalesEfficiency" resultType="...SalesEfficiencyVO$ShopEfficiency">
    SELECT ...
    FROM merchant_sales_report msr
    JOIN asset_shop s ON msr.shop_id = s.id
    ...
</select>
```

### 4.2 前端开发规范

每个报表页面遵循现有模式：

```vue
<template>
  <div class="report-page">
    <ReportFilter @search="handleSearch" @export="handleExport" />
    <div class="charts-container">
      <!-- ECharts 图表 -->
    </div>
    <div class="table-container">
      <!-- 数据表格 -->
    </div>
  </div>
</template>
```

### 4.3 权限配置

新增权限标识遵循 `report:{module}:{action}` 规范：

| 新增权限 | 说明 |
|---------|------|
| `report:operation:salesEfficiency` | 销售坪效分析 |
| `report:operation:merchantAnomaly` | 租户异动监控 |
| `report:operation:bizTypePerformance` | 业态组合效益 |
| `report:leasing:brandPositioning` | 品牌落位适配度 |
| `report:leasing:vacantAnalysis` | 空置铺位分析 |
| `report:property:workOrderStats` | 维修工单统计 |
| `report:marketing:adStats` | 广告位经营 |
| `report:dashboard:view` | 总经理驾驶舱 |

### 4.4 菜单结构扩展

```
报表中心 (id=60)
├── 资产报表 (6010)          ← 已有
│   ├── 铺位台账 (6011)      ← 已有
│   ├── 出租率分析 (6012)    ← 已有 [增强]
│   └── 到期预警 (6013)      ← 已有
├── 招商报表 (6020)          ← 已有
│   ├── 招商进度 (6021)      ← 已有 [增强]
│   ├── 品牌落位适配度 (NEW) ← 第二阶段
│   └── 空置铺位分析 (NEW)   ← 第二阶段
├── 营运报表 (NEW)           ← 第一阶段
│   ├── 销售坪效分析 (NEW)   ← T3
│   ├── 租户异动监控 (NEW)   ← T4
│   └── 业态组合效益 (NEW)   ← T10
├── 财务报表 (6030)          ← 已有
│   ├── 收入月报 (6031)      ← 已有 [增强]
│   └── 收缴预警 (6032)      ← 已有 [增强]
├── 物业报表 (NEW)           ← 第三阶段
│   └── 维修工单统计 (NEW)   ← T11
├── 企划报表 (NEW)           ← 第三阶段
│   └── 广告位经营 (NEW)     ← T13
└── 总经理驾驶舱 (NEW)       ← T5（独立页面）
```

---

## 五、开发顺序与工时估算

| 阶段 | 任务 | 类型 | 优先级 |
|------|------|------|--------|
| **第一阶段** | T1 招商进度增强 | 增强 | P0 |
| | T2 出租率分析增强 | 增强 | P0 |
| | T3 销售坪效分析（新建） | 新建 | P0 |
| | T4 租户异动监控（新建） | 新建 | P1 |
| | T5 总经理驾驶舱（新建） | 新建 | P1 |
| **第二阶段** | T6 品牌落位适配度（新建） | 新建 | P1 |
| | T7 空置铺位分析（新建） | 新建 | P1 |
| | T8 收缴率增强 | 增强 | P1 |
| | T9 收入构成增强 | 增强 | P2 |
| | T10 业态组合效益（新建） | 新建 | P2 |
| **第三阶段** | T11 维修工单统计（新建） | 新建 | P2 |
| | T12 设施完好率（新建） | 新建 | P2 |
| | T13 广告位经营（新建） | 新建 | P3 |
| | T14 营销活动效果（新建） | 新建 | P3 |
| | T15 筛选器/导出/订阅 | 通用 | P2 |

---

## 六、确认要点

请确认以下问题后开始开发：

1. **开发顺序**：是否按第一阶段（T1-T5）先行开发？
2. **数据可用性**：当前系统是否有足够的测试数据（销售数据至少3个月）用于报表展示？
3. **总经理驾驶舱**：是否放在第一阶段开发？还是放到后续阶段？
4. **外部数据源**：客流、会员、停车等外部系统数据，当前是否有接入计划？还是暂不开发这些报表？
5. **导出功能**：是否每个报表都需要支持 Excel 导出？
