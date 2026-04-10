# 通知系统优化 — ALIGNMENT

> 阶段1：Align（对齐）— 模糊需求转化为精确规范
> 日期：2026-04-09
> 作者：Claude（Opus 4.6）

## 1. 原始需求

用户请求："检查一下当前系统的消息通知功能的实现和处理逻辑，看是否有不够完善和需要优化的地方，给出说明" → 并补充阅读 `docs/SSE消息改造/` 了解来龙去脉 → 最终指示 "按你的建议依次执行 1234 步骤"（其中第 3 步为"创建 OPTIMIZATION 文档，按 6A Align→Architect 流程"）。

**任务范围**：对现有通知系统做**审计 + 梳理 + 分级优化计划**，不涉及业务功能变更。

## 2. 现状理解（基于代码审阅）

### 2.1 模块布局

```
backend/src/main/java/com/mallmanagesystem/
├── notification/                       ← 通知核心模块（2506 行）
│   ├── NotificationHelper.java         ← 业务唯一入口（6 个重载）
│   ├── NotificationTemplate.java       ← 模板 POJO
│   ├── NotificationTemplateRegistry.java ← 模板注册中心（从 DB 加载）
│   ├── NotificationChannel.java        ← 渠道接口
│   ├── InAppNotificationChannel.java   ← 站内信渠道实现
│   ├── NotificationChannelDispatcher.java ← 渠道分发器
│   ├── NotificationCenter.java         ← （备用入口，仅工作流使用）
│   ├── DefaultNotificationCenter.java  ← Center 默认实现
│   └── RecipientResolver.java          ← 收件人解析（支持 7 种类型）
├── event/
│   ├── NotificationEvent.java          ← Spring Event
│   └── NotificationEventListener.java  ← @Async @EventListener
├── sse/                                 ← SSE 模块（SSE 改造新增）
│   ├── SseEmitterManager.java
│   ├── SseController.java
│   ├── SseRedisSubscriber.java
│   └── SseRedisConfig.java
├── service/impl/
│   ├── NotificationServiceImpl.java    ← 持久化 + 推送
│   └── ScheduledNotificationService.java ← 定时任务（逾期/到期检测）
├── websocket/                           ← WebSocket 模块（小程序用）
└── controller/
    └── NotificationController.java     ← REST API
```

### 2.2 调用链

```
业务Service
  ↓ notificationHelper.notify(...)
NotificationHelper
  ↓ eventPublisher.publishEvent(new NotificationEvent(...))
NotificationEventListener  (@Async, shared auditLogExecutor)
  ↓ channelDispatcher.dispatch(...)
NotificationChannelDispatcher
  ↓ 遍历所有 enabled channel
InAppNotificationChannel
  ↓ notificationService.batchSendNotification(...)
NotificationServiceImpl.pushToUser
  ↓ 同时推送到：
  ├─ WebSocket (MenuWebSocketHandler) - 小程序
  ├─ SSE (SseEmitterManager)         - 管理后台
  └─ Redis Pub/Sub (sse:notify)       - 跨实例
```

### 2.3 并行入口（设计偏离）

`DESIGN_SSE消息改造.md` 原设计：NotificationHelper 封装 NotificationCenter 调用。
**实际**：二者是**并行**的入口：
- `NotificationHelper.notify(...)` 走 `ApplicationEventPublisher`
- `DefaultNotificationCenter.send(...)` 直接调 `channelDispatcher.dispatch(...)`，**绕过** Event/async listener

业务层绝大多数调用用 Helper（~50 处），仅工作流使用 Center（~3 处）。这是已偏离原设计的现状。

## 3. 已识别问题清单（22 项）

### 3.1 P0 — 核心功能性缺陷

| # | 问题 | 影响 |
|---|------|------|
| **#1** | `NotificationHelper` 所有 5 处 `publishEvent` 都用**9 参构造**，从未传 `template.getChannels()`，导致 `NotificationEvent.channels=null` → `ChannelDispatcher` 走"广播到所有 enabled 渠道"分支。**模板的 `channels` 字段配置是死代码。** | 渠道配置完全无效；后续新增 SMS/Email 渠道后，无法按模板精细控制 |
| **#4** | 幂等/去重策略**三套不一致**：<br>① `NotificationHelper.notifyUsers(4参)` 有 60 秒内存去重<br>② `ScheduledNotificationService` 用 `countByBizAndType` 做 24 小时 DB 去重<br>③ 其余 5 个重载**完全无去重**<br>**跨实例无效**（内存 Map 不共享） | 多实例部署会出现重复通知；业务调用不同重载得到不同语义 |

### 3.2 P1 — 架构/性能/安全隐患

| # | 问题 | 影响 |
|---|------|------|
| **#2** | 两套并行入口 Helper / Center，`DESIGN_SSE消息改造.md` 的"Helper 封装 Center"承诺未兑现；Helper 中角色解析、占位符替换逻辑与 `RecipientResolver` 重复约 60 行 | 代码腐化；新增收件人类型时容易只改一处 |
| **#5** | `NotificationEventListener` 的 `@Async` 没有指定 executor 名称，共享 `AsyncConfig.auditLogExecutor`（core=2, max=5, queue=100），与审计日志争抢线程 | 通知堆积 → 审计日志延迟；或反之 |
| **#7** | `NotificationBell` 前端组件本地弹出 popover 时才 `loadList`，未订阅 SSE 的实时刷新；`App.vue` 收到 SSE `NOTIFICATION` 事件后只播放声音 + 增加未读数，**列表不自动刷新** | 用户点开铃铛才看到新通知，体验滞后 |
| **#17** | `SseEmitterManager.startHeartbeat` 对**每个连接**调用 `new Thread()` 执行 25s 循环 sleep | 每个在线用户消耗 1 个线程；100 个用户就是 100 个 sleep 线程。应改用单个 `ScheduledExecutorService` |
| **#18** | `/sse/subscribe?token=xxx` 把 token 放在 **URL 查询串**，会被 Nginx access.log、浏览器 history、代理日志**持久化** | 安全风险：token 外泄 |
| **#19** | `NotificationCenter` + `DefaultNotificationCenter` + `RecipientResolver` 共 **663 行代码**只被工作流使用，维护成本高 | 可下沉为 Helper 的一个 `notifyByBusinessContext(...)` 方法 |

### 3.3 P2 — 性能/可维护性

| # | 问题 | 影响 |
|---|------|------|
| **#3** | `InAppNotificationChannel` → `batchSendNotification` 是 **N+1 循环 insert**，未批量 | 一次通知 100 人就是 100 次 SQL |
| **#6** | 角色解析每次都查 DB（`SysRoleMapper.selectRoleByKey` + `SysUserMapper.selectUsersByRoleId`），无缓存 | 一次通知按角色发送，至少 2 次 DB 查询/角色 |
| **#9** | `.claude/rules/50-notification-dev-spec.md` 已过时："在 `init()` 中注册模板" 的说法与当前 DB 加载的实现不符 | 新人按规范写会找不到 `init()` 方法 |

### 3.4 P3 — 清理项

| # | 问题 | 影响 |
|---|------|------|
| **#8** | 通知未归档策略：`sys_notification` 表会无限增长，无定期归档/清理 | 长期可达百万级 |
| **#10** | `linkPattern` 在前端路由改版后可能失效，无校验 | 通知点击 404 |
| **#11** | `NotificationController.getPage` 硬编码 `merchantBizTypes="WORK_ORDER,BILLING,RENOVATION"` 过滤商户通知类型 | 硬编码业务枚举 |
| **#12** | 分页参数没有最大值限制（`size` 可传 10000） | 潜在性能风险 |
| **#13** | 很多 `log.info` 应降为 `log.debug`（如模板渲染细节） | 日志噪声 |
| **#14** | 没有用户通知偏好（用户无法关闭某类通知） | 功能缺失 |
| **#15** | 模板"多语言"未支持，标题/内容均为中文硬编码 | 国际化缺失 |
| **#16** | `SseRedisConfig` 对 `SseRedisSubscriber` 冗余包装 `MessageListenerAdapter`。**经字节码验证：功能正确，仅代码冗余**（见 `docs/SSE消息改造/ACCEPTANCE_SSE消息改造.md`） | 代码误导 |
| **#20** | ~~前端 `SseClient.manualClose` 字段赋值但从未读取~~ **复核驳回**：该字段在 `onerror` 的自动重连路径（`sse.js:123/126`）被读取，用于禁止 `disconnect()` 后自动重连，非死代码 | 已核实 |
| **#21** | `NotificationHelper.GLOBAL_DEDUP` 无淘汰机制严格把控，仅在 size>1000 时清理 | 长期运行潜在泄漏 |
| **#22** | 通知推送失败后无重试、无 DLQ | 消息可靠性 |

## 4. 边界与范围

**本轮优化在范围内**：
- P0 两项（#1、#4）的最小修复 PR
- 优化设计文档（本文档 + CONSENSUS + DESIGN）

**本轮优化不在范围内**（推迟到后续迭代）：
- P1/P2/P3 全部不纳入本次 PR，仅在文档中规划
- 业务功能新增（如用户偏好、多语言）
- 数据迁移（归档表、索引调优）

## 5. 疑问澄清

| 疑问 | 决策（基于代码/项目惯例） |
|------|-----------------------|
| 模板 `channels` 字段当前数据库中是否有非空值？ | 待查。如全为 null/空，修复 #1 行为等价；如有配置，修复 #1 会改变现有线上行为，需要灰度 |
| `NotificationCenter` 是否可以退役？ | 工作流仍在用，短期保留；长期合并进 Helper（#19，P1） |
| 跨实例去重是否需要 Redis？ | 是；但本次 P0 修复仅统一现有策略（统一用 DB `countByBizAndType` 方式），不引入 Redis 分布式锁 |
| 现有多实例是否已部署？ | 根据内存记录"生产单实例部署"，暂未多实例 → #16 非紧急 |

## 6. 验收标准

- ✅ P0 修复后，`NotificationEvent.channels` 非 null 时 Dispatcher 走精确分发分支；现有行为（模板 channels 未配置）保持不变
- ✅ P0 修复后，所有 Helper 重载都走统一的去重路径，行为一致
- ✅ `mvn compile -q` 通过
- ✅ 现有通知场景（合同审批、账单生成等）手工冒烟后仍能正常收到通知
- ✅ 本 ALIGNMENT + CONSENSUS + DESIGN 文档完整
