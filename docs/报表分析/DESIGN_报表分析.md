# 资产管理与招商管理 — 报表与数据分析设计方案

> **版本**：v1.0
> **日期**：2026-02-28
> **状态**：待审批

---

## 一、设计背景

当前系统已具备资产管理（楼栋/楼层/铺位）、招商管理（意向/合同/落位）、运营管理（装修筹备/销售上报）的基础功能。工作台已有楼层级别的面积统计、进度分布、业态分布、出租率图表，但缺少**项目全局级别**的综合报表和**多维度数据分析**能力。

### 现有统计能力

| 已有功能 | 所在模块 | 局限性 |
|---------|---------|--------|
| 面积统计（总/已租/空置） | 工作台 | 仅按单楼层 |
| 招商进度分布 | 工作台 | 仅按单楼层 |
| 业态分布 | 工作台 | 仅按单楼层 |
| 各楼层出租率 | 工作台 | 仅看出租率一个维度 |
| 单合同收付计划汇总 | 账单管理 | 仅单合同视角 |
| 全局逾期汇总 | 账单管理 | 缺少趋势和分维度分析 |
| 开业筹备状态统计 | 运营管理 | 仅各状态数量 |
| 销售上报统计 | 运营管理 | 仅各状态数量 |

### 设计目标

基于现有数据模型，新增**项目全局级别**的查询报表和数据分析看板，覆盖资产、招商、财务三大核心维度，为管理层决策提供数据支撑。

---

## 二、报表总览

根据行业实践和系统现有数据模型，设计以下报表模块：

```
报表中心
├── 1. 资产总览报表
│   ├── 1.1 铺位台账总览
│   ├── 1.2 出租率分析
│   └── 1.3 合同到期预警
├── 2. 招商分析报表
│   ├── 2.1 招商进度总览
│   ├── 2.2 意向转化漏斗
│   └── 2.3 品牌与业态结构
├── 3. 财务收入报表
│   ├── 3.1 租金收入月报
│   ├── 3.2 收缴率与欠租预警
│   └── 3.3 坪效分析
└── 4. 运营管理报表
    ├── 4.1 销售额统计
    └── 4.2 开业筹备进度
```

### 优先级与实现难度

| 序号 | 报表名称 | 优先级 | 难度 | 数据就绪度 | 说明 |
|------|---------|--------|------|-----------|------|
| 1.1 | 铺位台账总览 | P0 | 低 | 完全就绪 | 核心基础报表 |
| 1.2 | 出租率分析 | P0 | 低 | 完全就绪 | 扩展现有统计到项目级 |
| 1.3 | 合同到期预警 | P0 | 低 | 完全就绪 | 风控必备 |
| 2.1 | 招商进度总览 | P0 | 中 | 完全就绪 | 扩展到项目级 |
| 2.2 | 意向转化漏斗 | P1 | 中 | 完全就绪 | 意向+合同关联 |
| 2.3 | 品牌与业态结构 | P1 | 低 | 完全就绪 | 品牌表+合同表 |
| 3.1 | 租金收入月报 | P0 | 中 | 完全就绪 | 基于月度费用分解表 |
| 3.2 | 收缴率与欠租预警 | P0 | 中 | 完全就绪 | 基于应收计划表 |
| 3.3 | 坪效分析 | P1 | 中 | 部分就绪 | 需销售数据上报 |
| 4.1 | 销售额统计 | P1 | 低 | 部分就绪 | 基于销售上报表 |
| 4.2 | 开业筹备进度 | P1 | 低 | 完全就绪 | 扩展现有统计 |

> **P0** = 必须首批实现；**P1** = 第二批实现

---

## 三、报表详细设计

### 3.1 铺位台账总览

**用途**：管理层一览全项目铺位资产全貌，替代 Excel 手工台账。

**页面形式**：顶部统计卡片 + 下方明细表格（vxe-table，支持导出/打印）

#### 顶部统计卡片

| 指标 | 计算方式 | 数据来源 |
|------|---------|---------|
| 铺位总数 | COUNT(asset_shop) | asset_shop |
| 可租总面积(GLA) | SUM(rentable_area) | asset_shop |
| 已租面积 | SUM(rentable_area) WHERE status='RENTED' | asset_shop |
| 空置面积 | GLA - 已租面积 | 计算字段 |
| 出租率 | 已租面积 / GLA × 100% | 计算字段 |
| 平均租金单价 | 在租合同总月租 / 已租面积 | merchant_contract |

#### 明细表格

| 列 | 字段来源 | 说明 |
|----|---------|------|
| 楼栋 | asset_building.name | - |
| 楼层 | asset_floor.name | - |
| 铺位编码 | asset_shop.shop_code | - |
| 铺位名称 | asset_shop.shop_name | - |
| 面积(㎡) | asset_shop.area | 右对齐 |
| 可租面积(㎡) | asset_shop.rentable_area | 右对齐 |
| 规划业态 | base_business_type.type_name | 关联 |
| 铺位状态 | asset_shop.status | Tag |
| 商户 | merchant_info.merchant_name | 合同关联 |
| 品牌 | merchant_brand.brand_name | 合同关联 |
| 合同编号 | merchant_contract.contract_no | 最新生效合同 |
| 合同起止 | contract_start ~ contract_end | - |
| 月租金 | contract_monthly_fee汇总 | 当月实际租金 |
| 招商状态 | progressStatus计算值 | Tag |

**筛选条件**：楼栋、楼层、业态、铺位状态、招商状态

**交互**：支持导出 Excel、打印

---

### 3.2 出租率分析

**用途**：多维度分析出租率，识别空置风险区域。

**页面形式**：统计卡片 + 图表区 + 明细表

#### 图表

1. **各楼层出租率柱状图**（已有，升级为项目级）
   - X轴：楼层名称；Y轴：出租率(%)
   - 添加目标线（如90%）

2. **各业态出租率饼图**
   - 按业态分组，统计各业态的出租面积占比

3. **出租率趋势折线图**（按月）
   - X轴：月份；Y轴：出租率(%)
   - 需按月快照或从合同起止日期推算

#### SQL核心逻辑

```sql
-- 各楼层出租率（项目级，含楼栋维度）
SELECT
  b.building_name, f.floor_name,
  COUNT(*) as total_shops,
  SUM(CASE WHEN a.status = 'RENTED' THEN 1 ELSE 0 END) as rented_shops,
  SUM(a.rentable_area) as total_area,
  SUM(CASE WHEN a.status = 'RENTED' THEN a.rentable_area ELSE 0 END) as rented_area,
  ROUND(SUM(CASE WHEN a.status='RENTED' THEN a.rentable_area ELSE 0 END)
    / NULLIF(SUM(a.rentable_area), 0) * 100, 1) as lease_rate
FROM asset_shop a
JOIN asset_floor f ON a.floor_id = f.id
JOIN asset_building b ON f.building_id = b.id
WHERE a.deleted = 0
GROUP BY b.id, f.id
ORDER BY b.sort_order, f.sort_order
```

---

### 3.3 合同到期预警

**用途**：提前预警即将到期合同，支持续租决策。

**页面形式**：预警统计卡片 + 到期时间分布图 + 明细列表

#### 统计卡片

| 指标 | 计算方式 |
|------|---------|
| 30天内到期 | contract_end BETWEEN NOW() AND NOW()+30 |
| 90天内到期 | contract_end BETWEEN NOW() AND NOW()+90 |
| 180天内到期 | contract_end BETWEEN NOW() AND NOW()+180 |
| 1年内到期 | contract_end BETWEEN NOW() AND NOW()+365 |

#### 明细表格

| 列 | 说明 |
|----|------|
| 合同编号 | 可点击查看合同详情 |
| 商户名称 | - |
| 品牌 | - |
| 铺位 | 铺位名称 |
| 楼层 | - |
| 业态 | - |
| 租赁面积 | ㎡ |
| 月租金 | 元 |
| 合同开始 | - |
| 合同到期 | - |
| 剩余天数 | 颜色预警：红(<30) / 橙(<90) / 黄(<180) |
| 合同状态 | Tag |

**筛选条件**：到期时间范围、楼栋、楼层、业态

---

### 3.4 招商进度总览

**用途**：项目全局视角的招商进度看板。

**页面形式**：KPI卡片行 + 图表区

#### KPI卡片

| 指标 | 计算方式 | 说明 |
|------|---------|------|
| 签约率 | 已签约面积 / GLA × 100% | 核心指标 |
| 开业率 | 已开业面积 / GLA × 100% | 目标≥80% |
| 在谈意向数 | intention.status='ACTIVE' | 当前活跃意向 |
| 本月新签约 | 本月新增ACTIVE合同数 | 招商效率 |

#### 图表

1. **招商进度分布（项目级）**
   - 与工作台类似，但汇总全项目所有铺位
   - 状态：空置/洽谈中/有意向/已签约/装修中/已入驻

2. **各楼层签约率对比柱状图**
   - X轴：楼层；Y轴：签约率(%)

3. **各业态签约情况堆叠图**
   - 每个业态：已签约数 vs 未签约数

#### SQL核心逻辑

```sql
-- 项目级招商进度统计
SELECT
  SUM(CASE WHEN progressStatus = 'ENTERED' THEN 1 ELSE 0 END) as entered,
  SUM(CASE WHEN progressStatus = 'RENOVATING' THEN 1 ELSE 0 END) as renovating,
  SUM(CASE WHEN progressStatus = 'SIGNED' THEN 1 ELSE 0 END) as signed,
  SUM(CASE WHEN progressStatus = 'ACTIVE' THEN 1 ELSE 0 END) as hasIntention,
  SUM(CASE WHEN progressStatus = 'NEGOTIATING' THEN 1 ELSE 0 END) as negotiating,
  SUM(CASE WHEN progressStatus = 'VACANT' THEN 1 ELSE 0 END) as vacant,
  COUNT(*) as total
FROM (
  -- 复用工作台 progressStatus 计算逻辑，去掉 floor_id 过滤
  ...
) sub
```

---

### 3.5 意向转化漏斗

**用途**：分析从意向到签约的转化效率，发现流失环节。

**页面形式**：漏斗图 + 转化率指标 + 明细

#### 漏斗阶段

```
洽谈记录数 (merchant_negotiation)
    ↓ 转化率 A
意向总数 (merchant_intention，全部状态)
    ↓ 转化率 B
有效意向数 (intention_status = 'ACTIVE')
    ↓ 转化率 C
已转化签约 (intention_status = 'CONVERTED')
    ↓ 转化率 D
合同生效 (contract_status = 'ACTIVE')
```

#### 关键指标

| 指标 | 计算方式 |
|------|---------|
| 整体转化率 | 已签约合同数 / 意向总数 × 100% |
| 意向→签约平均周期 | AVG(contract.create_time - intention.intention_date) |
| 意向流失率 | (CANCELLED + EXPIRED) / 意向总数 × 100% |
| 意向金收取率 | deposit_paid_amount > 0的意向数 / 有效意向数 |

**筛选条件**：时间范围、业态、楼层

---

### 3.6 品牌与业态结构

**用途**：分析当前品牌组合和业态配比是否合理。

**页面形式**：业态饼图 + 品牌等级分布 + 明细

#### 图表

1. **业态面积占比环形图**
   - 按一级业态分组（零售/餐饮/娱乐/服务/其他）
   - 显示面积和占比

2. **品牌等级分布柱状图**
   - 国际品牌 / 全国品牌 / 普通品牌 的数量和面积

3. **品牌类型分布**
   - 主力店 / 次主力 / 标准铺 的面积占比

#### SQL核心逻辑

```sql
-- 在租品牌的业态面积分布
SELECT
  bt.type_name as business_type,
  COUNT(DISTINCT c.id) as contract_count,
  SUM(c.lease_area) as total_area,
  ROUND(SUM(c.lease_area) / (SELECT SUM(rentable_area) FROM asset_shop WHERE deleted=0) * 100, 1) as area_ratio
FROM merchant_contract c
JOIN sys_dict_data bt ON c.business_type = bt.dict_value AND bt.dict_type = 'business_type'
WHERE c.deleted = 0 AND c.contract_status = 'ACTIVE'
GROUP BY c.business_type
ORDER BY total_area DESC
```

---

### 3.7 租金收入月报

**用途**：按月展示租金收入构成和趋势。

**页面形式**：月度收入卡片 + 趋势图 + 费用分项表

#### KPI卡片（当月）

| 指标 | 计算方式 | 数据来源 |
|------|---------|---------|
| 应收总额 | SUM(actual_amount) WHERE year_month=当月 | contract_monthly_fee |
| 已收金额 | SUM(paid_amount) WHERE year_month=当月 | contract_monthly_fee |
| 欠收金额 | 应收 - 已收 | 计算字段 |
| 收缴率 | 已收 / 应收 × 100% | 计算字段 |

#### 图表

1. **月度收入趋势（近12个月）**
   - X轴：月份；Y轴：金额(元)
   - 双线：应收 vs 实收

2. **费用项目构成饼图**
   - 按 fee_item_name 分组（固定租金/物业费/推广基金/其他）

3. **各楼层收入对比柱状图**

#### SQL核心逻辑

```sql
-- 按月汇总收入
SELECT
  f.year_month,
  SUM(f.actual_amount) as total_receivable,
  SUM(f.paid_amount) as total_received,
  SUM(f.actual_amount) - SUM(f.paid_amount) as outstanding
FROM contract_monthly_fee f
WHERE f.deleted = 0
  AND f.year_month BETWEEN #{startMonth} AND #{endMonth}
  AND f.status != 'CANCELLED'
GROUP BY f.year_month
ORDER BY f.year_month
```

---

### 3.8 收缴率与欠租预警

**用途**：监控账单收缴情况，预警欠租风险。

**页面形式**：统计卡片 + 欠租分布图 + 逾期明细表

#### KPI卡片

| 指标 | 计算方式 |
|------|---------|
| 总应收 | SUM(plan_amount) WHERE status != 'CANCELLED' |
| 已收 | SUM(paid_amount) |
| 逾期金额 | SUM(plan_amount - paid_amount) WHERE status='OVERDUE' |
| 逾期账单数 | COUNT(*) WHERE status='OVERDUE' |
| 平均逾期天数 | AVG(overdue_days) WHERE status='OVERDUE' |

#### 图表

1. **逾期天数分布**
   - 分段：1-30天 / 31-60天 / 61-90天 / 90天以上
   - 各段逾期金额和账单数

2. **各业态收缴率对比**

#### 逾期明细表（vxe-table，导出/打印）

| 列 | 说明 |
|----|------|
| 账单编号 | bill_no |
| 合同编号 | contract_no |
| 商户名称 | merchant_name |
| 铺位 | asset_name |
| 费用周期 | period_start ~ period_end |
| 应收金额 | plan_amount |
| 已付金额 | paid_amount |
| 欠收金额 | 应收 - 已付 |
| 逾期天数 | overdue_days，红色高亮 |
| 状态 | Tag |

---

### 3.9 坪效分析

**用途**：衡量每平米的产出效率，辅助租金定价和品牌调整。

**页面形式**：坪效卡片 + 排行表 + 趋势图

**前提条件**：需要商户销售数据上报（merchant_sales_report）

#### KPI卡片

| 指标 | 计算方式 |
|------|---------|
| 项目整体坪效 | 当月总销售额 / 可租总面积 |
| 租金坪效 | 当月租金收入 / 已租面积 |
| 销售坪效 | 当月销售额 / 已租面积 |
| 租售比 | 月租金 / 月销售额 × 100%（健康值15%-20%） |

#### 图表

1. **各业态坪效排行（横向柱状图）**
   - 按业态分组，展示 元/㎡/月

2. **坪效TOP10/BOTTOM10铺位**
   - 高坪效 = 可提租空间；低坪效 = 需调整品牌

#### SQL核心逻辑

```sql
-- 各铺位坪效（按月）
SELECT
  a.shop_name, a.shop_code, a.rentable_area,
  bt.dict_label as business_type,
  SUM(s.sales_amount) as monthly_sales,
  ROUND(SUM(s.sales_amount) / NULLIF(a.rentable_area, 0), 2) as sales_efficiency
FROM merchant_sales_report s
JOIN asset_shop a ON s.shop_id = a.id
LEFT JOIN sys_dict_data bt ON a.business_type_id = bt.id
WHERE s.report_month = #{month} AND s.deleted = 0 AND s.status = 'APPROVED'
GROUP BY s.shop_id
ORDER BY sales_efficiency DESC
```

---

### 3.10 销售额统计

**用途**：汇总分析各铺位/业态的销售数据。

**页面形式**：月度总额卡片 + 趋势图 + 排行 + 明细

#### 图表

1. **月度销售额趋势（近12个月）**
2. **各业态销售额占比饼图**
3. **销售额TOP10铺位/品牌**

#### SQL核心逻辑

```sql
-- 按月汇总销售额
SELECT
  s.report_month,
  SUM(s.sales_amount) as total_sales,
  COUNT(DISTINCT s.shop_id) as report_count
FROM merchant_sales_report s
WHERE s.deleted = 0 AND s.status = 'APPROVED'
  AND s.report_month BETWEEN #{startMonth} AND #{endMonth}
GROUP BY s.report_month
ORDER BY s.report_month
```

---

### 3.11 开业筹备进度

**用途**：跟踪装修和开业进展，确保按期开业。

**页面形式**：进度统计卡片 + 甘特图/表格

#### KPI卡片

| 指标 | 计算方式 |
|------|---------|
| 总筹备数 | COUNT(merchant_renovation) |
| 装修中 | status = 'RENOVATING' |
| 待验收 | status = 'PENDING_ACCEPTANCE' |
| 待开业 | status = 'PENDING_OPENING' |
| 已开业 | status = 'OPENED' |
| 开业率 | 已开业数 / 总数 × 100% |

#### 明细表

| 列 | 说明 |
|----|------|
| 铺位 | shop_name |
| 商户 | merchant_name |
| 品牌 | brand_name |
| 装修类型 | renovation_type |
| 计划开工 | planned_start_date |
| 计划竣工 | planned_end_date |
| 实际开工 | actual_start_date |
| 实际竣工 | actual_end_date |
| 计划开业 | opening_date |
| 工期偏差(天) | 实际竣工 - 计划竣工 |
| 状态 | Tag |

---

## 四、技术架构

### 前端

```
frontend/src/views/report/
├── index.vue                    # 报表中心主页（菜单导航）
├── asset/
│   ├── ShopLedger.vue          # 1.1 铺位台账
│   ├── LeaseRateAnalysis.vue   # 1.2 出租率分析
│   └── ContractExpiry.vue      # 1.3 合同到期预警
├── leasing/
│   ├── ProgressOverview.vue    # 2.1 招商进度总览
│   ├── ConversionFunnel.vue    # 2.2 意向转化漏斗
│   └── BrandStructure.vue      # 2.3 品牌与业态结构
├── finance/
│   ├── RevenueMonthly.vue      # 3.1 租金收入月报
│   ├── CollectionAlert.vue     # 3.2 收缴率与欠租预警
│   └── SpaceEfficiency.vue     # 3.3 坪效分析
└── operation/
    ├── SalesStatistics.vue     # 4.1 销售额统计
    └── OpeningProgress.vue     # 4.2 开业筹备进度
```

- 表格组件：**vxe-table**（需导出/打印功能）
- 图表组件：**ECharts**（已集成）
- 路由：`/report/asset/shop-ledger`、`/report/leasing/progress` 等

### 后端

```
backend/src/main/java/com/mallmanagesystem/
├── controller/ReportController.java     # 报表统一接口
├── service/IReportService.java          # 报表服务接口
├── service/impl/ReportServiceImpl.java  # 报表服务实现
├── vo/report/
│   ├── ShopLedgerVO.java               # 铺位台账VO
│   ├── LeaseRateVO.java                # 出租率VO
│   ├── ContractExpiryVO.java           # 到期预警VO
│   ├── LeasingProgressVO.java          # 招商进度VO
│   ├── ConversionFunnelVO.java         # 转化漏斗VO
│   ├── BrandStructureVO.java           # 品牌结构VO
│   ├── RevenueMonthlyVO.java           # 收入月报VO
│   ├── CollectionAlertVO.java          # 收缴预警VO
│   ├── SpaceEfficiencyVO.java          # 坪效VO
│   └── SalesStatisticsVO.java          # 销售统计VO
└── mapper/ReportMapper.java + ReportMapper.xml  # 报表专用SQL
```

### API接口规划

| 接口 | 方法 | 说明 |
|------|------|------|
| GET `/report/asset/shop-ledger` | 铺位台账 | 分页，支持筛选 |
| GET `/report/asset/lease-rate` | 出租率分析 | 各楼层/业态维度 |
| GET `/report/asset/contract-expiry` | 合同到期预警 | 分页+统计 |
| GET `/report/leasing/progress` | 招商进度统计 | 项目级汇总 |
| GET `/report/leasing/conversion-funnel` | 转化漏斗 | 各阶段数量 |
| GET `/report/leasing/brand-structure` | 品牌业态结构 | 多维度分组 |
| GET `/report/finance/revenue-monthly` | 租金收入月报 | 按月汇总 |
| GET `/report/finance/collection-alert` | 收缴与欠租 | 分页+统计 |
| GET `/report/finance/space-efficiency` | 坪效分析 | 按铺位/业态 |
| GET `/report/operation/sales` | 销售额统计 | 按月/业态 |
| GET `/report/operation/opening-progress` | 开业进度 | 各状态统计 |

---

## 五、菜单结构

```sql
-- 一级菜单：报表中心
报表中心 (report)
├── 资产报表 (report:asset)
│   ├── 铺位台账 (report:asset:ledger)
│   ├── 出租率分析 (report:asset:leaseRate)
│   └── 到期预警 (report:asset:expiry)
├── 招商报表 (report:leasing)
│   ├── 招商进度 (report:leasing:progress)
│   ├── 转化漏斗 (report:leasing:funnel)
│   └── 品牌结构 (report:leasing:brand)
├── 财务报表 (report:finance)
│   ├── 收入月报 (report:finance:revenue)
│   ├── 收缴预警 (report:finance:collection)
│   └── 坪效分析 (report:finance:efficiency)
└── 运营报表 (report:operation)
    ├── 销售统计 (report:operation:sales)
    └── 开业进度 (report:operation:opening)
```

---

## 六、实施计划

### 第一批（P0，预计5-7个工作日）

| 序号 | 任务 | 前后端 | 预计工时 |
|------|------|--------|---------|
| 1 | 后端：ReportMapper + ReportService 基础框架 | 后端 | 0.5天 |
| 2 | 铺位台账总览（前+后端） | 全栈 | 1天 |
| 3 | 出租率分析（前+后端） | 全栈 | 1天 |
| 4 | 合同到期预警（前+后端） | 全栈 | 1天 |
| 5 | 招商进度总览（前+后端） | 全栈 | 1天 |
| 6 | 租金收入月报（前+后端） | 全栈 | 1天 |
| 7 | 收缴率与欠租预警（前+后端） | 全栈 | 1天 |

### 第二批（P1，预计3-4个工作日）

| 序号 | 任务 | 前后端 | 预计工时 |
|------|------|--------|---------|
| 8 | 意向转化漏斗（前+后端） | 全栈 | 1天 |
| 9 | 品牌与业态结构（前+后端） | 全栈 | 0.5天 |
| 10 | 坪效分析（前+后端） | 全栈 | 1天 |
| 11 | 销售额统计（前+后端） | 全栈 | 0.5天 |
| 12 | 开业筹备进度（前+后端） | 全栈 | 0.5天 |

---

## 七、数据依赖与注意事项

1. **坪效分析和销售统计**依赖 `merchant_sales_report` 有足够数据上报，初期可能数据量少。
2. **出租率趋势**需按月快照，建议后续考虑增加月度快照定时任务，当前先基于合同起止日期推算。
3. **所有报表SQL**应添加 `deleted = 0` 条件和组织权限过滤（`org_id`）。
4. **导出Excel**使用 vxe-table 内置导出功能，无需额外依赖。
5. **打印功能**对于报表明细表用 vxe-table 内置打印，对于统计图表用 vue-print-next。

---

## 八、不包含在本期范围

以下报表涉及外部系统数据或当前系统尚未覆盖的业务，暂不实现：

| 报表 | 原因 |
|------|------|
| 客流分析 | 需要客流统计硬件设备和系统对接 |
| 会员运营报表 | 需要CRM/会员系统 |
| 营销活动效果 | 需要企划活动管理模块 |
| 预算执行对比 | 需要预算管理模块 |
| 能耗分析 | 需要物业管理/能耗监测系统 |

---

> **请审阅本方案，确认后我将按照实施计划开始开发。**
