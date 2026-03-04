# DESIGN - 首页通用个人工作台

## 1. 产品定位

系统首页采用「通用个人工作台」模式：
- 以 **"个人待办"** 为核心 → 登录即知道要做什么
- 以 **"个人进度"** 为辅助 → 掌握自己负责的业务状态
- 以 **"快捷入口"** 为效率 → 一键进入高频功能
- 一套界面适配全角色，权限驱动内容，简洁、通用、好用

**价值**：员工不用到处找菜单、不用查进度，登录首页 = 一天工作全部安排清楚。

## 2. 系统实现规则

1. 首页不写死内容，全部通过 **当前登录人角色 + 权限** 自动加载
2. 待办任务统一由各业务模块推送（招商 / 营运 / 财务自动推送到首页）
3. 点击待办直接跳转业务页，办理后自动刷新待办
4. 每日凌晨自动更新统计数据，也支持手动刷新
5. 红色预警只显示 "逾期"，不做过多颜色干扰

---

## 3. 整体架构

```mermaid
graph TB
    subgraph "前端 - 工作台页面"
        Dashboard[Dashboard 主页面]
        Dashboard --> Greeting[问候栏]
        Dashboard --> TodoCenter[待办中心 - 核心]
        Dashboard --> KPI[个人进度KPI]
        Dashboard --> QuickNav[快捷入口]
        Dashboard --> Charts[业务图表]
    end

    subgraph "前端 - 消息通知"
        MsgBell[顶栏消息铃铛]
        MsgBell --> MsgDropdown[消息下拉面板]
        MsgDropdown --> BizMsg[业务通知]
        MsgDropdown --> ApprovalMsg[审批通知]
        MsgDropdown --> SysMsg[系统通知]
    end

    subgraph "后端 - 聚合API"
        DashAPI[DashboardController]
        DashAPI --> OverviewAPI[GET /dashboard/overview]
        DashAPI --> TodoAPI[GET /dashboard/todos]
        MsgAPI[NotificationController]
        MsgAPI --> MsgListAPI[GET /notification/list]
        MsgAPI --> MsgReadAPI[PUT /notification/read]
        MsgAPI --> UnreadAPI[GET /notification/unread-count]
    end

    subgraph "后端 - 消息推送"
        BizEvents[业务事件监听器]
        BizEvents --> |合同到期/账单逾期/任务逾期| MsgService[NotificationService]
        MsgService --> MsgTable[(sys_notification)]
        MsgService --> WS[WebSocket推送]
        Scheduler[定时任务] --> MsgService
    end

    TodoCenter --> TodoAPI
    KPI --> OverviewAPI
    Charts --> OverviewAPI
    MsgBell --> UnreadAPI
    MsgDropdown --> MsgListAPI
    WS --> MsgBell
```

## 4. 页面布局设计

```
┌──────────────────────────────────────────────────────────┐
│ 问候栏                                                    │
│ 👤 早上好，张经理     招商经理    2026-02-28 周六          │
│     XX购物中心                                             │
├──────────────────────────────────────────────────────────┤
│                                                          │
│ ┌────────────────────────────────────────────────────┐   │
│ │ 📋 我的待办                              手动刷新 ↻ │   │
│ │                                                    │   │
│ │  全部(18)  逾期(3)  即将到期(5)  待审批(4)  任务(6) │   │
│ │ ─────────────────────────────────────────────────── │   │
│ │ 🔴 星巴克合同即将到期          剩余15天   去处理 → │   │
│ │    合同到期 · 2026-03-15                            │   │
│ │                                                    │   │
│ │    海底捞意向待跟进            7天未跟进   去处理 → │   │
│ │    意向跟进 · 最后跟进 2026-02-21                   │   │
│ │                                                    │   │
│ │ 🔴 XX品牌装修费逾期            逾期12天   去处理 → │   │
│ │    逾期账单 · 应收 ¥45,000                         │   │
│ │                                                    │   │
│ │    合同审批 - 优衣库            待审批     去处理 → │   │
│ │    审批通知 · 提交人：李经理                        │   │
│ │                                                    │   │
│ │              查看全部 →                             │   │
│ └────────────────────────────────────────────────────┘   │
│                                                          │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐   │
│  │  签约率   │ │ 活跃意向  │ │ 本月新签  │ │ 空置铺位  │   │
│  │  72%     │ │   15     │ │    3     │ │   28     │   │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘   │
│                                                          │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  ┌─────────────────────┐  ┌────────────────────────┐    │
│  │                     │  │                        │    │
│  │  招商进度分布(饼图)  │  │  快捷入口              │    │
│  │                     │  │                        │    │
│  │   已入驻 65%        │  │  🏢 招商工作台          │    │
│  │   装修中 8%         │  │  📝 新建意向            │    │
│  │   已签约 12%        │  │  📄 合同管理            │    │
│  │   洽谈中 5%         │  │  📊 招商进度报表        │    │
│  │   空置 10%          │  │  📈 出租率分析          │    │
│  │                     │  │  💰 收缴率报表          │    │
│  └─────────────────────┘  └────────────────────────┘    │
│                                                          │
└──────────────────────────────────────────────────────────┘
```

### 颜色规范
| 场景 | 颜色 | 说明 |
|------|------|------|
| 逾期 | `#F56C6C`（红色） | 仅用于逾期标识，唯一红色场景 |
| 正常 | `#303133`（深灰） | 常规文本和标签 |
| 辅助信息 | `#909399`（中灰） | 日期、描述等次要信息 |
| 操作链接 | `#409EFF`（蓝色） | "去处理"按钮 |
| KPI卡片 | 各指标独立色（蓝/绿/橙/灰） | 视觉区分，不用于预警 |

---

## 5. 消息通知系统设计

### 5.1 消息分类

| 类型 | type值 | 来源 | 示例 |
|------|--------|------|------|
| 业务通知 | BUSINESS | 各业务模块自动推送 | 合同到期提醒、账单逾期、装修验收 |
| 审批通知 | APPROVAL | 审批流程触发 | 合同待审批、费用调整待审 |
| 系统通知 | SYSTEM | 管理员或定时任务 | 系统升级、数据更新完成 |

### 5.2 消息入口（顶栏铃铛）

```
顶栏右侧：[🔔 3]  ← 未读消息数角标

点击展开下拉面板：
┌──────────────────────────────┐
│  消息通知                     │
│  业务(2)  审批(1)  系统(0)   │
│ ──────────────────────────── │
│  🔴 XX品牌装修费逾期12天     │
│     2分钟前                   │
│                               │
│  星巴克合同将于15天后到期     │
│     1小时前                   │
│                               │
│  合同审批 - 优衣库 待您审批   │
│     3小时前                   │
│                               │
│  ─── 全部标为已读 ─── 查看全部│
└──────────────────────────────┘
```

### 5.3 WebSocket扩展

基于已有的 `/api/ws/menu` 基础设施扩展：

```
// 消息类型扩展
原有: PING/PONG, MENU_UPDATE
新增: NOTIFICATION (通知推送)

// 推送消息格式
{
  "type": "NOTIFICATION",
  "data": {
    "id": "msg001",
    "notificationType": "BUSINESS",
    "title": "XX品牌装修费逾期",
    "content": "逾期12天，应收¥45,000",
    "link": "/payment/billing?id=123",
    "createdTime": "2026-02-28T09:30:00"
  }
}
```

### 5.4 数据库设计

```sql
-- 系统通知表
CREATE TABLE sys_notification (
  id              BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id         BIGINT NOT NULL COMMENT '接收用户ID',
  type            VARCHAR(20) NOT NULL COMMENT '通知类型: BUSINESS/APPROVAL/SYSTEM',
  title           VARCHAR(200) NOT NULL COMMENT '通知标题',
  content         VARCHAR(500) COMMENT '通知详情',
  link            VARCHAR(500) COMMENT '跳转链接(前端路由)',
  biz_type        VARCHAR(50) COMMENT '关联业务类型: CONTRACT/BILLING/TASK/RENOVATION',
  biz_id          BIGINT COMMENT '关联业务ID',
  read_status     TINYINT DEFAULT 0 COMMENT '0=未读 1=已读',
  priority        VARCHAR(10) DEFAULT 'NORMAL' COMMENT 'HIGH/NORMAL/LOW',
  create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
  read_time       DATETIME COMMENT '阅读时间',
  INDEX idx_user_read (user_id, read_status),
  INDEX idx_user_type (user_id, type),
  INDEX idx_create_time (create_time)
) COMMENT '系统通知表';
```

---

## 6. 各角色内容配置

### 6.1 超级管理员 (admin)

| 区域 | 内容 |
|------|------|
| **KPI** | 铺位总数 · 整体出租率 · 本月收入 · 待处理事项 |
| **待办** | 全局聚合：逾期项 + 各模块待审批（管理员看到所有） |
| **图表** | 近6月收入趋势（折线图） |
| **快捷** | 用户管理 · 角色管理 · 报表中心 · 系统日志 |

### 6.2 招商经理 (recruitment_manager)

| 区域 | 内容 |
|------|------|
| **KPI** | 签约率 · 活跃意向数 · 本月新签 · 空置铺位 |
| **待办** | 待跟进意向 · 即将到期合同 · 待签约审批 · 逾期招商任务 |
| **图表** | 招商进度分布（饼图） |
| **快捷** | 招商工作台 · 新建意向 · 合同管理 · 招商进度报表 · 出租率分析 |

### 6.3 运营经理 (operation_manager)

| 区域 | 内容 |
|------|------|
| **KPI** | 在营商户数 · 装修中 · 本月销售额 · 开业率 |
| **待办** | 装修验收待办 · 开业筹备节点 · 销售数据待审 · 逾期任务 |
| **图表** | 月度销售趋势（折线图） |
| **快捷** | 开业筹备 · 销售数据 · 装修管理 · 营运报表 |

### 6.4 财务经理 (finance_manager)

| 区域 | 内容 |
|------|------|
| **KPI** | 本月应收 · 已收金额 · 收缴率 · 逾期金额 |
| **待办** | 逾期账单催收 · 待确认收款 · 费用调整待审 · 账单生成待审 |
| **图表** | 近6月收缴趋势（折线图） |
| **快捷** | 账单管理 · 费用录入 · 收缴率报表 · 租金月报 |

### 6.5 普通员工 (employee)

| 区域 | 内容 |
|------|------|
| **KPI** | 我的任务数 · 已完成 · 本周截止 · 完成率 |
| **待办** | 我的待办任务（按权限过滤可见业务模块） |
| **图表** | 任务完成趋势（折线图） |
| **快捷** | 根据权限动态展示可访问模块入口 |

---

## 7. 前端组件架构

```mermaid
graph TB
    subgraph "views/dashboard/"
        Index["index.vue<br/>主入口 · 骨架 · 数据编排"]
        Index --> GreetingBar["components/GreetingBar.vue<br/>头像·姓名·角色·日期·组织"]
        Index --> TodoPanel["components/TodoPanel.vue<br/>待办列表·分类Tab·跳转"]
        Index --> KpiCards["components/KpiCards.vue<br/>4个KPI指标卡片"]
        Index --> QuickActions["components/QuickActions.vue<br/>快捷操作入口网格"]
        Index --> WorkbenchChart["components/WorkbenchChart.vue<br/>业务图表(ECharts)"]
    end

    subgraph "layouts/ 顶栏扩展"
        Navbar["Navbar.vue 扩展"]
        Navbar --> NotificationBell["components/NotificationBell.vue<br/>铃铛·角标·下拉面板"]
    end

    subgraph "数据层"
        DashStore["stores/dashboard.js"]
        NotiStore["stores/notification.js"]
        DashAPI["api/dashboard.js"]
        NotiAPI["api/notification.js"]
        DashStore --> DashAPI
        NotiStore --> NotiAPI
    end

    subgraph "配置层"
        Config["config/workbenchConfig.js<br/>角色维度KPI·待办类别·快捷操作·图表配置"]
    end

    Index --> DashStore
    Index --> Config
    NotificationBell --> NotiStore
```

### 7.1 组件设计原则

| 原则 | 说明 |
|------|------|
| 配置驱动 | 角色差异全部在 `workbenchConfig.js` 中定义，组件只接收 props |
| 组件无角色感知 | 子组件不做角色判断，由 index.vue 统一分发 |
| 数据分离 | Store 负责数据获取，组件只负责渲染 |
| i18n 就绪 | 配置文件存 i18n key，组件内 `t(key)` 翻译 |

### 7.2 配置注册表结构

```javascript
// config/workbenchConfig.js
export const ROLE_WORKBENCH = {
  recruitment_manager: {
    kpi: [
      { key: 'dashboard.kpi.signingRate', icon: 'FileSignature',
        color: '#409EFF', format: 'percent', field: 'signingRate' },
      { key: 'dashboard.kpi.activeIntentions', icon: 'Users',
        color: '#67C23A', format: 'number', field: 'activeIntentions' },
      { key: 'dashboard.kpi.newContracts', icon: 'FilePlus',
        color: '#E6A23C', format: 'number', field: 'newContractsThisMonth' },
      { key: 'dashboard.kpi.vacantShops', icon: 'DoorOpen',
        color: '#909399', format: 'number', field: 'vacantShops' },
    ],
    todoCategories: ['all', 'overdue', 'expiring', 'approval', 'task'],
    quickActions: [
      { key: 'dashboard.qa.merchantWorkbench', icon: 'LayoutDashboard',
        path: '/merchant/workbench', permission: 'merchant:workbench:view' },
      // ...
    ],
    chart: { type: 'pie', field: 'progressDistribution',
             titleKey: 'dashboard.chart.progressDist' },
  },
  // ... 其他角色
}
```

---

## 8. 后端API设计

### 8.1 工作台数据接口

```
GET /api/dashboard/overview
```

返回当前用户角色对应的KPI + 图表数据。后端根据 SecurityUtils 获取角色自动聚合。

```json
{
  "code": 200,
  "data": {
    "role": "recruitment_manager",
    "kpi": {
      "signingRate": 0.72,
      "activeIntentions": 15,
      "newContractsThisMonth": 3,
      "vacantShops": 28,
      "totalShops": 156,
      "monthlyReceivable": 850000.00,
      "monthlyReceived": 720000.00,
      "collectionRate": 0.847,
      "overdueAmount": 130000.00,
      "operatingMerchants": 98,
      "renovatingCount": 5,
      "openingRate": 0.85,
      "monthlySales": 2350000.00,
      "myTaskTotal": 12,
      "myTaskCompleted": 8,
      "myTaskDueThisWeek": 3,
      "myCompletionRate": 0.667
    },
    "chartData": {
      "progressDistribution": [
        { "name": "已入驻", "value": 98 },
        { "name": "装修中", "value": 12 },
        { "name": "已签约", "value": 18 },
        { "name": "洽谈中", "value": 8 },
        { "name": "空置", "value": 20 }
      ],
      "monthlyTrend": [
        { "month": "2025-09", "value1": 800000, "value2": 680000 },
        { "month": "2025-10", "value1": 820000, "value2": 710000 }
      ]
    }
  }
}
```

### 8.2 待办事项接口

```
GET /api/dashboard/todos?category=all&page=1&size=20
```

返回当前用户的待办列表。后端根据角色自动聚合各业务模块数据。

```json
{
  "code": 200,
  "data": {
    "summary": {
      "total": 18,
      "overdue": 3,
      "expiring": 5,
      "approval": 4,
      "task": 6
    },
    "list": [
      {
        "id": "todo_contract_123",
        "category": "expiring",
        "title": "星巴克合同即将到期",
        "description": "合同将于2026-03-15到期，剩余15天",
        "isOverdue": false,
        "dueDate": "2026-03-15",
        "link": "/merchant/contract?id=123",
        "bizType": "CONTRACT",
        "bizId": "123",
        "createTime": "2026-02-28T08:00:00"
      },
      {
        "id": "todo_billing_456",
        "category": "overdue",
        "title": "XX品牌装修费逾期",
        "description": "逾期12天，应收¥45,000",
        "isOverdue": true,
        "overdueDays": 12,
        "link": "/payment/billing?id=456",
        "bizType": "BILLING",
        "bizId": "456",
        "createTime": "2026-02-16T00:00:00"
      }
    ],
    "total": 18,
    "page": 1,
    "size": 20
  }
}
```

### 8.3 通知消息接口

```
GET  /api/notification/list?type=ALL&readStatus=0&page=1&size=20   -- 消息列表
GET  /api/notification/unread-count                                 -- 未读数量
PUT  /api/notification/read/{id}                                    -- 单条标记已读
PUT  /api/notification/read-batch                                   -- 批量标记已读
PUT  /api/notification/read-all                                     -- 全部标记已读
```

未读数量返回:
```json
{
  "code": 200,
  "data": {
    "total": 5,
    "business": 2,
    "approval": 2,
    "system": 1
  }
}
```

### 8.4 后端实现架构

```mermaid
graph LR
    subgraph Controller层
        DC[DashboardController]
        NC[NotificationController]
    end

    subgraph Service层
        DS[DashboardServiceImpl]
        NS[NotificationServiceImpl]
        Scheduler[DashboardScheduler<br/>每日凌晨定时任务]
    end

    subgraph 数据聚合
        DS --> AM[AssetShopMapper<br/>铺位统计]
        DS --> CM[MerchantContractMapper<br/>合同统计/到期]
        DS --> BM[ContractPaymentPlanMapper<br/>账单/收缴统计]
        DS --> TM[MerchantTaskMapper<br/>任务查询]
        DS --> RM[RenovationMapper<br/>装修/开业]
        DS --> SM[SalesReportMapper<br/>销售统计]
    end

    subgraph 消息推送
        NS --> NTable[(sys_notification)]
        NS --> WS[WebSocket推送]
        EventListener[业务事件监听] --> NS
    end

    DC --> DS
    NC --> NS
    Scheduler --> DS
    Scheduler --> NS
```

### 8.5 待办数据聚合规则

| 待办类别 | 数据来源表 | 筛选条件 | 适用角色 |
|----------|-----------|----------|---------|
| 即将到期合同 | merchant_contract | end_date在30天内 且 status=ACTIVE | 招商/Admin |
| 待跟进意向 | merchant_intention | status=活跃 且 最近跟进>7天 | 招商/Admin |
| 逾期账单 | contract_payment_plan | due_date<today 且 status≠PAID | 财务/Admin |
| 待审批合同 | merchant_contract | approval_status=PENDING | 有审批权限者 |
| 逾期任务 | merchant_task | deadline<today 且 status∉(COMPLETED,CANCELLED) | 任务负责人 |
| 装修验收 | merchant_renovation | status=待验收 | 运营/Admin |
| 我的任务 | merchant_task | assigned_to=当前用户 且 status≠完成 | 所有角色 |

### 8.6 消息推送触发点

| 触发事件 | 推送类型 | 接收人 | 实现方式 |
|----------|---------|--------|---------|
| 合同提交审批 | APPROVAL | 有审批权限的角色 | 同步（Service中调用） |
| 合同审批通过/拒绝 | APPROVAL | 合同创建人 | 同步 |
| 账单逾期 | BUSINESS | 财务经理 + Admin | 定时任务（每日凌晨） |
| 合同即将到期 | BUSINESS | 招商经理 + Admin | 定时任务（每日凌晨） |
| 任务逾期 | BUSINESS | 任务负责人 | 定时任务（每日凌晨） |
| 装修节点到期 | BUSINESS | 运营经理 | 定时任务 |
| 系统数据更新完成 | SYSTEM | 全部用户 | 定时任务完成后 |

---

## 9. 数据流向

### 9.1 首页加载流程

```mermaid
sequenceDiagram
    participant U as 用户浏览器
    participant P as Dashboard页面
    participant S as Pinia Store
    participant API as 后端API
    participant DB as 数据库

    U->>P: 访问首页 /dashboard
    P->>P: 读取 userStore.roles 判断角色
    P->>P: 从 workbenchConfig 加载角色配置

    par 并行请求
        P->>S: fetchOverview()
        S->>API: GET /dashboard/overview
        API->>API: SecurityUtils获取当前用户角色
        API->>DB: 并行查询各模块统计
        DB-->>API: 统计结果
        API-->>S: 返回KPI+图表数据
    and
        P->>S: fetchTodos()
        S->>API: GET /dashboard/todos
        API->>DB: 聚合各模块待处理
        DB-->>API: 待办列表
        API-->>S: 返回待办数据
    end

    S-->>P: 响应式更新
    P-->>U: 渲染工作台
```

### 9.2 待办处理联动流程

```mermaid
sequenceDiagram
    participant U as 用户
    participant P as Dashboard
    participant Biz as 业务页面
    participant API as 后端

    U->>P: 点击待办"去处理"
    P->>Biz: router.push(todo.link)
    U->>Biz: 完成业务操作(审批/收款/...)
    Biz->>API: 业务操作API
    API-->>Biz: 操作成功
    U->>P: 返回首页(或浏览器后退)
    P->>P: onActivated/路由守卫 → 自动刷新待办
    P->>API: GET /dashboard/todos
    API-->>P: 更新后的待办列表(已处理的不再显示)
```

### 9.3 消息推送流程

```mermaid
sequenceDiagram
    participant Biz as 业务操作/定时任务
    participant NS as NotificationService
    participant DB as sys_notification
    participant WS as WebSocket
    participant U as 用户浏览器

    Biz->>NS: 创建通知(userId, type, title, link)
    NS->>DB: INSERT 通知记录
    NS->>WS: sendToUser(userId, notification)
    alt 用户在线
        WS-->>U: WebSocket推送
        U->>U: 更新铃铛角标 + 弹出提示
    else 用户离线
        Note over WS,U: 通知存于DB，用户登录后加载
    end
```

---

## 10. 文件清单

### 10.1 前端文件

| 文件 | 操作 | 说明 |
|------|------|------|
| `views/dashboard/index.vue` | **重写** | 工作台主页面 |
| `views/dashboard/components/GreetingBar.vue` | 新增 | 问候栏 |
| `views/dashboard/components/TodoPanel.vue` | 新增 | 待办中心（核心） |
| `views/dashboard/components/KpiCards.vue` | 新增 | KPI指标卡片 |
| `views/dashboard/components/QuickActions.vue` | 新增 | 快捷入口 |
| `views/dashboard/components/WorkbenchChart.vue` | 新增 | 业务图表 |
| `layouts/components/NotificationBell.vue` | 新增 | 顶栏消息铃铛+下拉面板 |
| `config/workbenchConfig.js` | 新增 | 角色配置注册表 |
| `stores/dashboard.js` | 新增 | 工作台Store |
| `stores/notification.js` | 新增 | 通知Store |
| `api/dashboard.js` | 新增 | 工作台API |
| `api/notification.js` | 新增 | 通知API |
| `locales/zh-CN/dashboard.js` | 新增 | 中文语言包 |
| `locales/en-US/dashboard.js` | 新增 | 英文语言包 |
| `layouts/components/Navbar.vue` | **修改** | 集成消息铃铛 |
| `utils/websocket.js` | **修改** | 扩展消息类型处理 |
| `locales/zh-CN/index.js` | **修改** | 注册dashboard语言包 |
| `locales/en-US/index.js` | **修改** | 注册dashboard语言包 |

### 10.2 后端文件

| 文件 | 操作 | 说明 |
|------|------|------|
| `controller/DashboardController.java` | 新增 | 工作台聚合API |
| `controller/NotificationController.java` | 新增 | 通知消息API |
| `service/IDashboardService.java` | 新增 | 工作台服务接口 |
| `service/impl/DashboardServiceImpl.java` | 新增 | 工作台聚合实现 |
| `service/INotificationService.java` | 新增 | 通知服务接口 |
| `service/impl/NotificationServiceImpl.java` | 新增 | 通知服务实现 |
| `entity/SysNotification.java` | 新增 | 通知实体 |
| `mapper/SysNotificationMapper.java` | 新增 | 通知Mapper |
| `mapper/SysNotificationMapper.xml` | 新增 | 通知SQL |
| `mapper/DashboardMapper.java` | 新增 | 工作台统计Mapper |
| `mapper/DashboardMapper.xml` | 新增 | 工作台统计SQL |
| `vo/DashboardOverviewVO.java` | 新增 | 工作台返回VO |
| `vo/TodoItemVO.java` | 新增 | 待办事项VO |
| `vo/TodoSummaryVO.java` | 新增 | 待办汇总VO |
| `vo/NotificationVO.java` | 新增 | 通知VO |
| `task/DashboardScheduler.java` | 新增 | 定时任务（每日凌晨） |
| `listener/NotificationEventListener.java` | 新增 | 业务事件→通知监听器 |
| `websocket/MenuWebSocketHandler.java` | **修改** | 扩展通知推送能力 |
| `config/SecurityConfig.java` | **修改** | 放行dashboard/notification接口 |

### 10.3 数据库

| 文件 | 操作 | 说明 |
|------|------|------|
| `sql/31_dashboard_notification.sql` | 新增 | sys_notification 建表 + 菜单权限 |

---

## 11. 接口权限设计

| 接口 | 权限要求 |
|------|----------|
| `GET /dashboard/overview` | 登录即可（内容按角色自动过滤） |
| `GET /dashboard/todos` | 登录即可（内容按角色+用户自动过滤） |
| `GET /notification/*` | 登录即可（仅返回当前用户的通知） |
| `PUT /notification/*` | 登录即可（仅操作当前用户的通知） |

---

## 12. 扩展性预留

以下特性不在第一期实现，但架构设计已预留扩展点：

| 特性 | 扩展方式 |
|------|----------|
| Widget拖拽自定义 | workbenchConfig 支持用户级覆盖 |
| 更多角色 | 在 ROLE_WORKBENCH 中新增配置项即可 |
| 邮件/短信通知 | NotificationService 增加通知渠道 |
| 消息通知偏好设置 | 新增 notification_preference 表 |
| 数据看板模式 | 新增 dashboard 视图模式切换 |
