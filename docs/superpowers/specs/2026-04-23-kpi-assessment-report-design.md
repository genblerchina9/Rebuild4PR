# KPI考核报表设计文档

> 购物中心岗位角色职能 KPI 考核指标报表

## 1. 概述

### 1.1 目标

为购物中心管理系统的招商经理、运营经理、财务经理、物业人员四个角色，提供个人 KPI 考核数据查看与团队排名对比功能。管理层（admin）可查看管理层总览，跨角色对比各团队 KPI 达成情况。

### 1.2 覆盖角色

| 角色 | 角色Key | 说明 |
|------|---------|------|
| 招商经理 | `recruitment_manager` | 招商意向、洽谈、签约相关 |
| 运营经理 | `operation_manager` | 销售、坪效、异动监控 |
| 财务经理 | `finance_manager` | 收缴、费用、收入 |
| 物业 | `property`（需确认实际key） | 工单处理、响应时效 |

> 企划角色后期扩展，本期不纳入。

### 1.3 考核周期

月度 + 季度双周期：
- **月度**：按自然月统计，选择年+月
- **季度**：按季度汇总（Q1=1-3月，Q2=4-6月，Q3=7-9月，Q4=10-12月），选择年+季度

### 1.4 报表定位

个人 KPI 详情 + 团队排名组合。选择具体人员时展示该人的 KPI 卡片和明细表；同时始终展示团队排名供对比。

---

## 2. 权限设计

### 2.1 角色权限矩阵

| 角色 | 角色Tab可见范围 | 管理层总览 | 人员范围 |
|------|----------------|-----------|---------|
| admin | 4个角色Tab全部 + 总览Tab | 可见 | 全部人员 |
| 招商经理 | 仅"招商经理"Tab | 不可见 | 同角色同事 |
| 运营经理 | 仅"运营经理"Tab | 不可见 | 同角色同事 |
| 财务经理 | 仅"财务经理"Tab | 不可见 | 同角色同事 |
| 物业 | 仅"物业"Tab | 不可见 | 同角色同事 |

### 2.2 权限码

- `report:kpi:list` — 访问 KPI 考核报表页面
- `report:kpi:export` — 导出 KPI 报表

### 2.3 后端过滤逻辑

非 admin 用户调用 API 时，自动按 `sys_user.role_id` 限定 `roleKey`，忽略前端传入的 `roleKey` 参数。

---

## 3. KPI 指标体系

### 3.1 招商经理（8项指标）

| 指标Key | 名称 | 计算逻辑 | 单位 |
|---------|------|---------|------|
| `new_intention_count` | 新增意向数 | `COUNT(*) FROM merchant_intention WHERE create_by={userId} AND intention_date IN period` | 个 |
| `negotiation_count` | 洽谈带看次数 | `COUNT(*) FROM merchant_negotiation WHERE negotiator={userId} AND negotiation_date IN period` | 次 |
| `contract_count` | 签约数量 | `COUNT(*) FROM merchant_contract WHERE sign_person_id={userId} AND create_time IN period AND approval_status='APPROVED'` | 个 |
| `conversion_rate` | 意向转化率 | 已签约意向数 / 总跟进意向数 × 100 | % |
| `contract_area` | 签约面积 | `SUM(area)` from merchant_contract JOIN asset_shop WHERE sign_person_id={userId} | ㎡ |
| `contract_rent` | 签约租金总额 | `SUM(standard_rent) FROM merchant_contract WHERE sign_person_id={userId}` | 元 |
| `brand_introduced` | 品牌引进数 | `COUNT(DISTINCT brand_id) FROM merchant_contract WHERE sign_person_id={userId}` | 个 |
| `overall_achievement` | 综合达成率 | 上述7项达成率的算术平均值 | % |

### 3.2 运营经理（6项指标）

| 指标Key | 名称 | 计算逻辑 | 单位 |
|---------|------|---------|------|
| `sales_compliance_rate` | 销售达标率 | 销售额达标商户数 / 负责范围内总商户数 × 100 | % |
| `avg_efficiency` | 坪效均值 | `AVG(total_amount / rentable_area)` from merchant_sales_report JOIN asset_shop | 元/㎡ |
| `sales_growth_rate` | 销售环比增长率 | (本月销售额 - 上月销售额) / 上月销售额 × 100 | % |
| `anomaly_handling_rate` | 异动处理率 | 已处理异动商户数 / 总异动商户数 × 100 | % |
| `opening_completion_rate` | 开业完成率 | 已完成筹备数 / 总筹备数 × 100（from merchant_renovation） | % |
| `overall_achievement` | 综合达成率 | 上述5项达成率的算术平均值 | % |

### 3.3 财务经理（6项指标）

| 指标Key | 名称 | 计算逻辑 | 单位 |
|---------|------|---------|------|
| `collection_rate` | 收缴率 | `SUM(paid_amount) / SUM(plan_amount) FROM contract_payment_plan IN period` | % |
| `overdue_handling_rate` | 欠租处理率 | 已收款的逾期账单数 / 总逾期账单数 × 100 | % |
| `fee_generation_rate` | 费用生成及时率 | 按时生成的 contract_monthly_fee 数 / 应生成总数 × 100 | % |
| `revenue_achievement` | 租金收入达成率 | 实际收入 / 目标收入 × 100 | % |
| `deposit_collection_rate` | 保证金收缴率 | `SUM(received) / SUM(required) FROM merchant_deposit IN period` | % |
| `overall_achievement` | 综合达成率 | 上述5项达成率的算术平均值 | % |

### 3.4 物业（6项指标）

| 指标Key | 名称 | 计算逻辑 | 单位 |
|---------|------|---------|------|
| `workorder_completed` | 工单完成数 | `COUNT(*) FROM wo_work_order WHERE assigned_to={userId} AND status='COMPLETED' IN period` | 个 |
| `workorder_completion_rate` | 工单完成率 | 已完成数 / 已分配数 × 100 | % |
| `avg_response_time` | 平均响应时长 | `AVG(TIMESTAMPDIFF(MINUTE, assigned_at, accepted_at))` | 分钟 |
| `avg_handle_time` | 平均处理时长 | `AVG(TIMESTAMPDIFF(HOUR, accepted_at, completed_at))` | 小时 |
| `urgent_completion_rate` | 急单处理率 | 紧急工单按时完成数 / 总紧急工单 × 100 | % |
| `overall_achievement` | 综合达成率 | 上述5项达成率的算术平均值 | % |

---

## 4. 计算规则

### 4.1 达成率通用公式

```
正向指标（越大越好）：达成率 = (实际值 / 目标值) × 100%
反向指标（越小越好，如响应时长）：达成率 = (目标值 / 实际值) × 100%，上限封顶 150%
```

### 4.2 状态判定

| 状态 | 条件 | 颜色 | CSS变量 |
|------|------|------|---------|
| GREEN | 达成率 ≥ 100% | 绿色 | `var(--success)` |
| YELLOW | 达成率 ≥ 80% 且 < 100% | 黄色 | `var(--warning)` |
| RED | 达成率 < 80% | 红色 | `var(--danger)` |

### 4.3 季度聚合规则

| 指标类型 | 聚合方式 | 示例 |
|---------|---------|------|
| 计数类（意向数、签约数、工单数） | 3个月 SUM | Q1意向数 = 1月+2月+3月 |
| 比率类（转化率、完成率、收缴率） | 3个月分子/分母分别SUM后再算比率 | Q1收缴率 = Q1实收总额 / Q1应收总额 |
| 时长类（响应时长、处理时长） | 3个月整体 AVG | Q1平均响应 = 3个月所有工单的总响应时间 / 总工单数 |

### 4.4 综合达成率

初期使用等权算术平均。后续可通过 `plan_indicator.weight` 字段支持加权计算。

---

## 5. API 设计

### 5.1 个人 KPI

```
GET /report/kpi/personal
```

**请求参数：**

| 参数 | 类型 | 必填 | 说明 |
|------|------|-----|------|
| `roleKey` | String | 是 | `recruitment_manager` / `operation_manager` / `finance_manager` / `property` |
| `userId` | Long | 否 | 为空则查当前登录用户 |
| `periodType` | String | 是 | `MONTH` / `QUARTER` |
| `year` | Integer | 是 | 年份 |
| `month` | Integer | 条件必填 | 月度必填，季度传 1/4/7/10 |

**响应结构：**

```json
{
  "code": 200,
  "data": {
    "userId": 1001,
    "userName": "张三",
    "roleName": "招商经理",
    "period": "2026-04",
    "periodType": "MONTH",
    "overallRate": 85.1,
    "indicators": [
      {
        "indicatorKey": "new_intention_count",
        "indicatorName": "新增意向数",
        "targetValue": 15,
        "actualValue": 12,
        "achievementRate": 80.0,
        "unit": "个",
        "status": "WARNING",
        "dataSource": "merchant_intention"
      }
    ]
  }
}
```

### 5.2 团队排名

```
GET /report/kpi/ranking
```

**请求参数：** 同个人KPI（无需 `userId`）

**响应结构：**

```json
{
  "code": 200,
  "data": {
    "roleKey": "recruitment_manager",
    "period": "2026-04",
    "periodType": "MONTH",
    "rankingList": [
      {
        "rank": 1,
        "userId": 1002,
        "userName": "李四",
        "overallRate": 96.2,
        "coreIndicatorValue": 7,
        "coreIndicatorName": "签约数量"
      }
    ]
  }
}
```

### 5.3 管理层总览

```
GET /report/kpi/overview
```

**请求参数：** `periodType`, `year`, `month`（无 `roleKey` 和 `userId`）

**响应结构：**

```json
{
  "code": 200,
  "data": {
    "period": "2026-04",
    "periodType": "MONTH",
    "roleSummaries": [
      {
        "roleKey": "recruitment_manager",
        "roleName": "招商经理",
        "overallRate": 85.1,
        "coreIndicators": [
          { "name": "签约数量", "value": 12, "unit": "个" },
          { "name": "转化率", "value": 42.0, "unit": "%" }
        ],
        "teamSize": 8,
        "teamPassed": 5,
        "bestPerformer": "李四",
        "bestRate": 96.2
      }
    ]
  }
}
```

### 5.4 导出

```
GET /report/kpi/export
```

参数同个人KPI，返回 Excel 文件流。

---

## 6. 前端 UI 设计

### 6.1 路由与菜单

```
路由: /report/kpi-assessment
组件: views/report/kpi/index.vue
菜单: 报表分析 → KPI考核报表
```

### 6.2 组件结构

```
views/report/kpi/
├── index.vue                  — 主页面
├── components/
│   ├── KpiFilter.vue          — 筛选栏（角色Tab + 人员 + 周期）
│   ├── KpiOverviewGrid.vue    — 管理层总览卡片网格（admin专属）
│   ├── KpiOverviewTable.vue   — 管理层总览汇总表（admin专属）
│   ├── KpiCardGrid.vue        — KPI指标卡片网格
│   ├── KpiCard.vue            — 单个KPI卡片
│   ├── KpiDetailTable.vue     — 指标明细表格
│   └── KpiRankingTable.vue    — 团队排名表格
```

### 6.3 页面布局（个人KPI视图）

自上而下：

1. **KpiFilter** — 角色 Tab 栏 + 筛选条件
2. **KpiCardGrid** — 2行 × 4列（或按实际指标数自适应）KPI 卡片
3. **左右双栏** — 左侧 KpiDetailTable（60%）+ 右侧 KpiRankingTable（40%）

### 6.4 页面布局（管理层总览视图，admin专属）

1. **KpiFilter** — 周期筛选（无角色Tab、无人员下拉）
2. **KpiOverviewGrid** — 2×2 网格，每格一个角色的核心KPI摘要
3. **KpiOverviewTable** — 各角色团队排名汇总表

### 6.5 KpiFilter 交互

- **角色 Tab**：admin 可见"总览 + 4个角色"，其他角色仅可见自己
- **人员下拉**：默认"全部"（显示排名视图），选择具体人时显示该人KPI详情 + 排名高亮
- **周期切换**：月度/季度互斥按钮；月度显示年月选择器，季度显示年份+Q1-Q4选择器
- **导出按钮**：调用 `/report/kpi/export` 下载 Excel

### 6.6 KpiCard 单卡片结构

```
┌──────────────┐
│ 新增意向数     │  ← 指标名称（font-size: 13px, color: text-secondary）
│    12        │  ← 实际值（font-size: 28px, font-weight: 700）
│ 目标: 15     │  ← 目标值（font-size: 12px, color: text-placeholder）
│ ████████░░   │  ← 进度条（颜色随达成率变化）
│ 达成 80.0%   │  ← 达成率（font-size: 12px）
└──────────────┘
```

进度条颜色：GREEN(≥100%) → `var(--success)`, YELLOW(≥80%) → `var(--warning)`, RED(<80%) → `var(--danger)`

---

## 7. 后端架构

### 7.1 分层结构

```
ReportController
  └── IReportService
        └── ReportServiceImpl
              ├── KpiCalculatorFactory        — 按roleKey获取对应计算器
              │    ├── RecruitmentKpiCalculator
              │    ├── OperationKpiCalculator
              │    ├── FinanceKpiCalculator
              │    └── PropertyKpiCalculator
              ├── ReportMapper                 — 复用现有Mapper，新增KPI查询方法
              └── PlanDeptTarget 关联          — 读取目标值
```

### 7.2 KpiCalculator 接口

```java
public interface KpiCalculator {
    String getRoleKey();
    List<KpiIndicatorVO> calculate(Long userId, String periodType, Integer year, Integer month);
}
```

每个实现类负责：
1. 根据 `userId` + 时间范围聚合各指标实际值
2. 从 `plan_dept_target` 读取对应目标值
3. 计算达成率并判定状态

### 7.3 VO 定义

```java
// 个人KPI响应
KpiPersonalVO {
    Long userId;
    String userName;
    String roleName;
    String period;
    String periodType;
    Double overallRate;
    List<KpiIndicatorVO> indicators;
}

// 单项指标
KpiIndicatorVO {
    String indicatorKey;
    String indicatorName;
    BigDecimal targetValue;
    BigDecimal actualValue;
    Double achievementRate;
    String unit;
    String status;       // GREEN / WARNING / RED
    String dataSource;
}

// 排名项
KpiRankingVO {
    Integer rank;
    Long userId;
    String userName;
    Double overallRate;
    BigDecimal coreIndicatorValue;
    String coreIndicatorName;
}

// 总览摘要
KpiOverviewVO {
    String period;
    String periodType;
    List<KpiRoleSummaryVO> roleSummaries;
}

KpiRoleSummaryVO {
    String roleKey;
    String roleName;
    Double overallRate;
    List<KpiCoreIndicatorVO> coreIndicators;
    Integer teamSize;
    Integer teamPassed;
    String bestPerformer;
    Double bestRate;
}
```

---

## 8. 导出规格

- **格式**：Excel（.xlsx）
- **文件名**：`KPI考核报表_{角色名}_{年月}.xlsx`
- **Sheet 结构**：
  - Sheet1：个人KPI明细（指标、目标、实际、达成率、状态）
  - Sheet2：团队排名（排名、姓名、各核心指标、综合达成率）

---

## 9. 边界与异常处理

| 场景 | 处理方式 |
|------|---------|
| 目标值未配置 | 卡片显示实际值，目标值显示"—"，达成率显示"—"，不纳入综合达成率 |
| 实际值为 0 | 正常显示 0，达成率 0%，状态 RED |
| 反向指标实际值为 0（如响应时长） | 达成率封顶 150%，避免除零 |
| 当月无数据 | 卡片全部显示 0，明细表提示"本月暂无数据" |
| 季度中某月无数据 | 有数据的月份正常参与聚合 |
| 团队仅 1 人 | 排名表正常显示排名 1 |
| 新员工无历史数据 | 所有指标为 0，正常展示 |

---

## 10. 菜单注册 SQL

```sql
-- 报表分析目录下新增子菜单
INSERT INTO sys_menu (parent_id, menu_name, path, component, menu_type, perms, visible, status, sort)
VALUES (
  {报表分析目录ID},
  'KPI考核报表',
  'kpi-assessment',
  'report/kpi/index',
  'C',
  'report:kpi:list',
  1,
  1,
  60
);
```

---

## 11. 开发前 TODO

1. **`plan_dept_target` 表数据**：确认是否已为各角色录入目标数据。若未录入，报表以"纯数据模式"运行（只显示实际值），待目标数据录入后自动切换为完整考核模式。
2. **物业角色 Key**：确认物业人员在系统中的实际角色标识（`property` / `property_manager` 或其他），以便正确关联用户与 KPI 计算器。
3. **运营经理"负责范围"定义**：运营经理的"销售达标率""坪效均值"等指标需要明确其负责的商户范围界定逻辑（按楼层？按业态？按部门？）。
