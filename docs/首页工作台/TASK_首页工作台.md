# TASK - 首页通用个人工作台 任务拆分

## 任务依赖图

```mermaid
graph TB
    T1[T1: 数据库建表 + 菜单权限]
    T2[T2: 后端-通知实体+Mapper]
    T3[T3: 后端-工作台聚合API]
    T4[T4: 后端-通知消息API]
    T5[T5: 后端-定时任务+事件监听]
    T6[T6: 后端-WebSocket扩展]
    T7[T7: 前端-配置层+数据层]
    T8[T8: 前端-工作台页面组件]
    T9[T9: 前端-消息通知组件]
    T10[T10: 集成联调 + 验收]

    T1 --> T2
    T1 --> T3
    T2 --> T4
    T2 --> T5
    T2 --> T6
    T3 --> T7
    T4 --> T7
    T7 --> T8
    T7 --> T9
    T6 --> T9
    T8 --> T10
    T9 --> T10
```

---

## T1: 数据库建表 + 菜单权限

**输入契约**：无前置依赖
**输出契约**：
- `sys_notification` 表创建完成
- 相关菜单权限配置完成

**实现内容**：
- 创建 `sql/31_dashboard_notification.sql`
- 建表 `sys_notification`（字段见DESIGN文档5.4节）
- 添加索引：user_id+read_status、user_id+type、create_time

**验收标准**：SQL脚本可重复执行无报错

---

## T2: 后端 - 通知实体 + Mapper

**输入契约**：T1完成（表结构就绪）
**输出契约**：
- `SysNotification.java` 实体类
- `SysNotificationMapper.java` + `.xml`
- `INotificationService.java` 接口
- `NotificationServiceImpl.java` 实现

**实现内容**：
- 实体类对应 sys_notification 表
- Mapper支持：按用户查询（分页/筛选类型/已读状态）、未读计数（按类型分组）、标记已读（单条/批量/全部）、新增通知
- Service：创建通知+推送（调用WebSocket）、查询我的通知、标记已读、未读计数

**验收标准**：
- Mapper XML语法正确
- 编译通过

---

## T3: 后端 - 工作台聚合API

**输入契约**：T1完成
**输出契约**：
- `DashboardController.java`
- `IDashboardService.java` + `DashboardServiceImpl.java`
- `DashboardMapper.java` + `.xml`
- `DashboardOverviewVO.java`、`TodoItemVO.java`、`TodoSummaryVO.java`

**实现内容**：
- `GET /dashboard/overview`：根据角色聚合KPI + 图表数据
  - Admin：全局统计
  - 招商：签约率、活跃意向、新签合同、空置铺位、进度分布
  - 运营：在营商户、装修中、销售额、开业率、销售趋势
  - 财务：应收、已收、收缴率、逾期金额、收缴趋势
  - 员工：个人任务统计
- `GET /dashboard/todos?category=&page=&size=`：聚合各模块待办
  - 按角色过滤可见待办类别
  - 合同到期、意向跟进、逾期账单、待审批、逾期任务、装修验收
  - 返回 summary（各分类计数）+ 分页列表
- 复用已有 Mapper 查询，DashboardMapper 做补充统计
- SecurityConfig 放行 `/dashboard/**`（需登录，不需特定权限）

**验收标准**：
- 编译通过
- 不同角色返回差异化数据

---

## T4: 后端 - 通知消息API

**输入契约**：T2完成
**输出契约**：
- `NotificationController.java`
- `NotificationVO.java`

**实现内容**：
- `GET /notification/list?type=&readStatus=&page=&size=`：消息列表
- `GET /notification/unread-count`：未读计数（按类型分组）
- `PUT /notification/read/{id}`：单条标记已读
- `PUT /notification/read-batch`：批量标记已读（body传id数组）
- `PUT /notification/read-all`：全部标记已读
- SecurityConfig 放行 `/notification/**`

**验收标准**：
- 编译通过
- CRUD功能完整

---

## T5: 后端 - 定时任务 + 事件监听

**输入契约**：T2完成
**输出契约**：
- `DashboardScheduler.java`
- `NotificationEventListener.java`

**实现内容**：
- 定时任务（每日凌晨 0:00 执行）：
  - 扫描即将到期合同（30天内）→ 生成通知
  - 扫描逾期账单 → 生成通知
  - 扫描逾期任务 → 生成通知
  - 避免重复生成（同一 bizType+bizId 当天不重复推送）
- 事件监听：
  - 合同提交审批 → 通知有审批权限的人
  - 合同审批结果 → 通知合同创建人
  - （其他业务事件按需扩展）

**验收标准**：
- 定时任务注解配置正确
- 事件监听可触发
- 不产生重复通知

---

## T6: 后端 - WebSocket扩展

**输入契约**：T2完成
**输出契约**：
- `MenuWebSocketHandler.java` 修改（支持NOTIFICATION类型消息推送）

**实现内容**：
- 在现有 WebSocket Handler 中新增 `NOTIFICATION` 消息类型处理
- 新增 `sendNotification(userId, notification)` 方法
- NotificationServiceImpl 创建通知后调用 WebSocket 推送
- 如果用户不在线，仅存DB（用户登录后拉取）

**验收标准**：
- 原有 MENU_UPDATE 功能不受影响
- 新增类型推送正常

---

## T7: 前端 - 配置层 + 数据层

**输入契约**：T3、T4完成（后端API就绪）
**输出契约**：
- `config/workbenchConfig.js` 角色配置
- `stores/dashboard.js` 工作台Store
- `stores/notification.js` 通知Store
- `api/dashboard.js` 工作台API
- `api/notification.js` 通知API
- `locales/zh-CN/dashboard.js` 中文
- `locales/en-US/dashboard.js` 英文
- `locales/*/index.js` 注册

**实现内容**：
- 角色配置表：5个角色的KPI、待办类别、快捷操作、图表配置
- dashboard Store：fetchOverview()、fetchTodos()、refreshAll()
- notification Store：fetchUnreadCount()、fetchList()、markRead()、markReadBatch()、markReadAll()
- API封装对应后端接口
- i18n语言包覆盖所有工作台文本

**验收标准**：
- 配置结构完整覆盖5个角色
- Store actions 可正常调用API
- 双语key同步

---

## T8: 前端 - 工作台页面组件

**输入契约**：T7完成
**输出契约**：
- `views/dashboard/index.vue` 重写
- `views/dashboard/components/GreetingBar.vue`
- `views/dashboard/components/TodoPanel.vue`
- `views/dashboard/components/KpiCards.vue`
- `views/dashboard/components/QuickActions.vue`
- `views/dashboard/components/WorkbenchChart.vue`

**实现内容**：
- **index.vue**：骨架布局、角色判断、数据加载编排、手动刷新、onActivated自动刷新待办
- **GreetingBar**：头像+姓名+角色标签+日期+组织名
- **TodoPanel**：分类Tab（全部/逾期/即将到期/待审批/任务）+ 列表 + "去处理"跳转 + 逾期红色标识 + "查看全部"
- **KpiCards**：4个KPI卡片，配置驱动（icon+数值+标签+颜色）
- **QuickActions**：快捷操作网格，按权限过滤
- **WorkbenchChart**：ECharts图表，支持饼图/折线图/柱状图（配置驱动）

**验收标准**：
- 5个角色切换展示差异化内容
- 待办点击可跳转
- 逾期项红色标识
- 手动刷新按钮有效
- 返回首页自动刷新待办
- i18n文本全部使用t()
- Lucide图标（不用Element Plus Icons）

---

## T9: 前端 - 消息通知组件

**输入契约**：T7完成、T6完成
**输出契约**：
- `layouts/components/NotificationBell.vue`
- `utils/websocket.js` 修改
- `layouts/components/Navbar.vue` 修改

**实现内容**：
- **NotificationBell**：
  - 铃铛图标+未读数角标
  - 点击展开下拉面板
  - 三个Tab（业务/审批/系统）
  - 消息列表（标题+时间+已读状态）
  - 点击消息：标记已读 + 跳转link
  - 底部：全部标为已读 + 查看全部
- **websocket.js 扩展**：
  - 处理 NOTIFICATION 类型消息
  - 收到推送后更新 notificationStore 未读计数
  - ElNotification 弹出提示
- **Navbar.vue**：
  - 在右侧区域嵌入 NotificationBell 组件

**验收标准**：
- 未读角标实时更新
- 消息分类Tab切换正常
- 点击消息跳转+标记已读
- WebSocket推送触发角标更新
- 全部标为已读功能正常

---

## T10: 集成联调 + 验收

**输入契约**：T8、T9完成
**输出契约**：
- `ACCEPTANCE_首页工作台.md` 验收记录

**实现内容**：
- 前后端联调测试
- 各角色登录验证差异化内容
- 待办跳转→处理→返回刷新流程验证
- 消息通知推送→展示→标记已读流程验证
- 边界测试：无数据场景、大量数据场景
- 多语言切换验证
- 更新验收文档

**验收标准**：
- 所有CONSENSUS验收标准全部通过
- 无控制台报错
- i18n双语完整
- 手动刷新正常

---

## 复杂度评估

| 任务 | 复杂度 | 预估工作量 |
|------|--------|-----------|
| T1 | 低 | SQL脚本 |
| T2 | 中 | 实体+Mapper+Service |
| T3 | **高** | 多模块数据聚合，最核心 |
| T4 | 中 | 标准CRUD |
| T5 | 中 | 定时任务+事件 |
| T6 | 低 | 扩展已有WebSocket |
| T7 | 中 | 配置+Store+API+i18n |
| T8 | **高** | 5个组件，核心页面 |
| T9 | 中 | 通知组件+WS集成 |
| T10 | 中 | 联调测试 |
