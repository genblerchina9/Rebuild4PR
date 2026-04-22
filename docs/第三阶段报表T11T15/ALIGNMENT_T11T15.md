# ALIGNMENT_T11T15 - 第三阶段报表（物业工单 + 广告位经营）

## 1. 项目上下文分析

### 1.1 已有数据基础

**工单系统 (wo_work_order)**
- 核心字段: order_type, subtype, priority, status, source, building_id, floor_id, shop_id, assigned_to, assigned_dept_id, deadline, assigned_at, accepted_at, completed_at, closed_at, create_time
- 状态枚举: PENDING(待派单), ASSIGNED(已派单), IN_PROGRESS(处理中), COMPLETED(已完成), CLOSED(已关闭), CANCELLED(已取消)
- 优先级: URGENT(紧急), HIGH(高), NORMAL(普通), LOW(低)
- 工单类型: REPAIR(报修), INSPECTION(巡检), OTHER(其他)
- 来源: INTERNAL(内部), MERCHANT(商户), PUBLIC(公共)
- 工单扩展: wo_repair_detail(维修明细，含维修费用)

**广告位经营 (asset_advertising)**
- 核心字段: advertising_type(INDOOR/OUTDOOR/ELEVATOR/COMMON_AREA), display_type(STATIC/DIGITAL/LED), width, height, area, rentable_area, monthly_fee, status, building_id, floor_id
- 状态: AVAILABLE(可租), RENTED(已租), MAINTENANCE(维护中), RESERVED(预留)
- 支持按楼栋、楼层筛选

### 1.2 已有报表结构参考
- 报表父菜单: 60(综合报表) → 6020(招商报表), 6030(财务报表), 6040(运营报表)
- Phase2 已完成: 意向转化漏斗, 品牌与业态结构, 销售额统计, 开业筹备进度
- 筛选器: ReportFilter 组件，支持 buildingId/floorId/businessType + dateRange

---

## 2. 需求理解确认

### 2.1 第三阶段报表清单

| 序号 | 报表名称 | 英文Key | 父菜单 | 说明 |
|------|---------|--------|--------|------|
| T11 | 物业工单统计 | work-order-statistics | 6050 | KPI总览: 工单总量、待处理、处理中、已完成、平均处理时长 |
| T12 | 工单分布分析 | work-order-distribution | 6050 | 按优先级、类型、来源、楼栋分布的柱状/饼图 |
| T13 | 工单效率分析 | work-order-efficiency | 6050 | 响应时效(派单到接单)、处理时效(接单到完成)、关闭率 |
| T14 | 广告位经营概览 | advertising-overview | 6060 | KPI: 广告位总数、总面积、总月租、可用率 |
| T15 | 广告位经营分析 | advertising-analysis | 6060 | 按类型/展示形式分布、月租收入TOP、楼层分布 |

### 2.2 菜单规划

```
6050 - 物业工单报表 (new, parent)
  6051 - 工单统计 (work-order-statistics)
  6052 - 工单分布 (work-order-distribution)
  6053 - 工单效率 (work-order-efficiency)

6060 - 广告位经营报表 (new, parent)
  6061 - 经营概览 (advertising-overview)
  6062 - 经营分析 (advertising-analysis)
```

### 2.3 筛选器支持
- 工单报表: buildingId(楼栋) + floorId(楼层) + dateRange(日期范围)
- 广告位报表: buildingId(楼栋) + floorId(楼层)

---

## 3. 关键技术决策

### 3.1 后端架构
- **VO**: 每个报表一个 VO，含内部类(Nested Classes for breakdown data)
- **Mapper XML**: 在 ReportMapper.xml 中新增 10+ SQL 查询
- **Service**: IReportService 接口新增 4 个方法，ReportServiceImpl 实现
- **Controller**: ReportController 新增 4 个端点

### 3.2 前端架构
- **组件文件**: views/report/property/WorkOrderStatistics.vue, WorkOrderDistribution.vue, WorkOrderEfficiency.vue, AdvertisingOverview.vue, AdvertisingAnalysis.vue
- **API**: api/report/index.js 新增 4 个导出函数
- **i18n**: locales/zh-CN/report.js + en-US/report.js 新增 property / advertising sections
- **主题**: 严格使用 CSS 变量(var(--bg-card)/var(--text-primary)等)，**不使用** :deep(.dark) 块
- **ECharts**: tooltip/legend 背景色必须随主题自适应，itemStyle borderColor 动态
- **筛选器**: ReportFilter + handleChange() 自动触发搜索（已修复）

### 3.3 筛选器参数命名规范（与后端一致）
```
工单报表:
  - buildingId: 楼栋ID
  - floorId: 楼层ID
  - startDate/endDate: 日期范围（创建时间）

广告位报表:
  - buildingId: 楼栋ID
  - floorId: 楼层ID
```

### 3.4 KPI 设计

**工单统计 (T11)**
- 工单总量 (total)
- 待处理数 (pending, status=PENDING+ASSIGNED)
- 处理中数 (inProgress, status=IN_PROGRESS)
- 已完成数 (completed, status=COMPLETED+CLOSED)
- 平均处理时长(小时) (avgHandlingHours，从 accepted_at 到 completed_at)
- 按时完成率 (onTimeRate)

**工单分布 (T12)**
- 按状态分布饼图 (PENDING/ASSIGNED/IN_PROGRESS/COMPLETED/CLOSED/CANCELLED)
- 按优先级分布柱状图 (URGENT/HIGH/NORMAL/LOW)
- 按类型分布 (REPAIR/INSPECTION/OTHER)
- 按来源分布 (INTERNAL/MERCHANT/PUBLIC)
- 按楼栋分布柱状图

**工单效率 (T13)**
- 平均响应时长(分钟) (assigned_at - create_time)
- 平均处理时长(小时) (completed_at - accepted_at)
- 响应率 (已接单工单 / 已派单工单)
- 完成率 (已完成工单 / 总工单)
- 超时工单数 (deadline < completed_at)
- 工单趋势折线图(近30天每日创建量)

**广告位经营概览 (T14)**
- 广告位总数 (totalCount)
- 总面积(m²) (totalArea)
- 总月租(元) (totalMonthlyRent)
- 可用率 (AVAILABLE占比, openingRate语义复用)
- 已租率 (RENTED占比)

**广告位经营分析 (T15)**
- 按类型分布饼图 (INDOOR/OUTDOOR/ELEVATOR/COMMON_AREA)
- 按展示形式分布饼图 (STATIC/DIGITAL/LED)
- 月租收入TOP10铺位表格
- 按楼栋分布柱状图

---

## 4. 边界确认

- 广告位数据需确认 asset_advertising 表是否有数据，如无则制造测试数据
- 工单同理，需确认 wo_work_order 是否有数据
- 不涉及新表创建，全部复用现有表
- 权限暂不实现(前端已有 hasAuthority 指令但后端 @PreAuthorize 暂时放行或用已有权限)
