# TODO — 通知系统优化留存事项

> 本轮（2026-04-10）通知系统优化（C+D+B+#13）已完成，本文档归档未做的事项供后续规划。
>
> 当前状态：**单实例部署下功能完整、代码整洁**。以下事项均为面向未来的增强，非紧急。

---

## P1 — 多实例部署前必须处理

### #4 分布式去重（Redis 化 GLOBAL_DEDUP）

**现状**：
- `NotificationHelper.GLOBAL_DEDUP` 是进程内 `ConcurrentHashMap<String, Long>`
- 单实例运行正常，配合 `@Scheduled(fixedDelay=60s)` 定时淘汰 + 安全阈值紧急清理
- **多实例场景下每个 JVM 各一套本地缓存**，同一 `(templateKey, bizId)` 事件会在 N 个节点各触发一次去重判断 → 去重完全失效 → 用户收到 N 条重复通知

**触发条件**：项目从单实例部署扩展为 2+ 实例时（水平扩容、K8s 多 Pod）

**建议方案**：
- 用 Redis `SET key value NX PX <ttl>` 实现分布式 SETNX
- Key 格式：`notify:dedup:{templateKey}:{bizId}`
- TTL：与当前 `dedupWindowMs` 一致（默认 60s，配置项 `notification.dedup.window-ms`）
- 改造点：`shouldSkipByDedup()` / `markDedup()` 改为调用 `StringRedisTemplate.opsForValue().setIfAbsent(...)`
- 保留本地 `GLOBAL_DEDUP` 作为 Redis 降级 fallback（可选）

**预估工作量**：1-2 小时（含测试）

**验收标准**：
- 两个后端实例同时处理同一事件，只有 1 条通知被广播
- Redis 不可用时降级到本地去重，不影响主流程

---

## P2 — 可靠性增强（需评估 ROI）

### #22 推送失败重试 / 死信队列

**现状**：
- `NotificationServiceImpl.pushToUser()` 是 fire-and-forget
- SSE/InApp/SMS/Email 任一渠道推送失败后没有重试、没有队列、没有死信记录
- 数据库中 `sys_notification` 记录会保留，但**实时推送丢失**后用户要等下次主动刷新才能看到

**触发条件**：
- 线上出现明显的 SSE 丢消息投诉
- 或接入短信/邮件渠道后，网关抖动导致关键通知丢失

**建议方案（需评估后再选）**：
- 方案 A（轻量）：Spring Retry + 指数退避，3 次内重试，失败则 `log.error`
- 方案 B（完整）：新建 `sys_notification_push_log` 失败表 + 定时补偿扫描 + 人工告警
- 方案 C（重型）：引入 RabbitMQ/Redis Stream 做异步消息队列

**预估工作量**：方案 A 半天，方案 B 1-2 天，方案 C 3-5 天

**前置任务**：
- 先上埋点监控实际 SSE 丢失率（比如推送成功率 Grafana 看板）
- 低于阈值（如 99%）再启动该项

---

## P3 — 功能增强（远期规划）

### #10 linkPattern 有效性校验

**现状**：模板的 `link_pattern` 字段是硬编码前端路由，前端路由调整后可能 404。

**建议**：
- 单元测试：启动时校验所有模板的 `linkPattern` 是否能匹配到前端路由表（需要前后端路由同步机制）
- 或：后端暴露路由白名单接口，前端编译时校验

### #14 用户通知偏好

**现状**：所有用户接收所有已订阅模板的通知，无法个性化关闭。

**建议**：
- 新增 `sys_user_notification_preference` 表（user_id, template_key, channel, enabled）
- `NotificationChannelDispatcher` 派发前按用户偏好过滤
- 前端「个人中心 → 消息设置」提供开关

**预估工作量**：2-3 天（含前端）

### #15 模板 i18n

**现状**：`sys_notification_template` 表的 `title_pattern / content_pattern` 硬编码中文。

**建议**：
- 新增 `sys_notification_template_i18n` 表（template_key, locale, title_pattern, content_pattern）
- 按接收人的 `locale` 字段匹配
- 兜底回退到 `zh-CN`

**预估工作量**：1-2 天（含迁移历史数据）

---

## 本轮已完成项（供对照）

- ✅ C-1 角色缓存（`RoleUserCache`，5 分钟 TTL）
- ✅ C-2 批量插入（`IService#saveBatch`）
- ✅ D-1 ALIGNMENT 文档 stale 问题复核（SseClient.manualClose 确认在用，驳回删除提案）
- ✅ D-2 去重表定时淘汰（`@Scheduled` + 安全阈值）
- ✅ D-3 已读通知归档（`DashboardScheduler` 每日删除 90 天前已读通知）
- ✅ D-4 规范文档更新（50-notification-dev-spec.md 改为 DB 驱动）
- ✅ B-1 `NotificationHelper.notifyByContext()` 新入口
- ✅ B-2 `WorkflowNodeNotificationHandler` 迁移到 Helper
- ✅ B-3 删除 `NotificationCenter` / `DefaultNotificationCenter` / `RecipientResolver`（~663 行）
- ✅ B-4 `NotificationBell` 已接入 `dashboardStore.notificationVersion`（原生已实现）
- ✅ B-5 编译验证通过
- ✅ #13 日志降级（`NotificationHelper:284, 353` info → debug）

---

**维护**：后续动手做上述任何一项时，将该条从本文档移除，并在对应模块补充 ACCEPTANCE 记录。
