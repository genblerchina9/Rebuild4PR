# CONSENSUS_T11T15 - 第三阶段报表开发共识

## 明确需求描述

**目标**: 完成第三阶段(T11-T15)报表开发：
1. 物业工单报表(T11-T13): 统计、分布、效率分析
2. 广告位经营报表(T14-T15): 概览、经营分析

## 技术实现方案

### 后端结构

**VO 文件** (4个):
- `WorkOrderStatisticsVO.java` - 工单统计 KPI + 明细
- `WorkOrderDistributionVO.java` - 工单分布(多维度 breakdown)
- `WorkOrderEfficiencyVO.java` - 工单效率(时效指标 + 趋势)
- `AdvertisingOverviewVO.java` - 广告位概览 KPI
- `AdvertisingAnalysisVO.java` - 广告位分析(多维度 breakdown)

**ReportMapper.xml 新增SQL** (约10个):
- 工单统计: selectWorkOrderKPI, selectWorkOrderStatusDistribution, selectWorkOrderDetails
- 工单分布: selectWorkOrderByPriority, selectWorkOrderByType, selectWorkOrderBySource, selectWorkOrderByBuilding
- 工单效率: selectWorkOrderEfficiencyMetrics, selectWorkOrderDailyTrend
- 广告位概览: selectAdvertisingKPI, selectAdvertisingStatusDistribution
- 广告位分析: selectAdvertisingByType, selectAdvertisingByDisplayType, selectAdvertisingTopByRent, selectAdvertisingByBuilding

**ReportServiceImpl.java** 新增4个方法: getWorkOrderStatistics, getWorkOrderDistribution, getWorkOrderEfficiency, getAdvertisingOverview, getAdvertisingAnalysis

**ReportController.java** 新增5个端点:
- GET /report/property/work-order-statistics
- GET /report/property/work-order-distribution
- GET /report/property/work-order-efficiency
- GET /report/property/advertising-overview
- GET /report/property/advertising-analysis

### 前端结构

**页面组件** (5个):
- `views/report/property/WorkOrderStatistics.vue`
- `views/report/property/WorkOrderDistribution.vue`
- `views/report/property/WorkOrderEfficiency.vue`
- `views/report/property/AdvertisingOverview.vue`
- `views/report/property/AdvertisingAnalysis.vue`

**API**: `api/report/index.js` 新增5个导出函数

**i18n**: 在 `locales/zh-CN/report.js` 和 `en-US/report.js` 中新增 property / advertising sections

**菜单SQL**: 写入 `sql/72_phase3_report_menu.sql`

**测试数据SQL**: 写入 `sql/73_test_data_for_phase3.sql`

### 技术约束
- Java 8 (source/target 1.8)，禁止 switch expressions / var / records
- 筛选参数必须传递到 SQL 层（buildingId → JOIN asset_building 过滤）
- 前端主题: CSS 变量 + ECharts tooltip 背景自适应 + 禁止 :deep(.dark) 块

## 验收标准
1. 后端编译通过，无 SQL 错误
2. 5个新页面能正常打开，显示数据
3. 筛选器变化自动触发数据刷新
4. 深色/浅色主题正确切换
5. 工单统计/分布/效率有实际数据展示（如数据不足先显示0）
6. 广告位数据不足时：告知用户需要补充广告位基础数据
