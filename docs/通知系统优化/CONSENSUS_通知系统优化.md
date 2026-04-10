# 通知系统优化 — CONSENSUS

> 阶段1.5：Align 共识落地
> 日期：2026-04-09

## 1. 明确的需求描述

对通知系统做审计与分级优化，分三步推进：

1. **本次 PR（P0）**：修复 `channels` 配置死代码（#1）+ 统一去重策略（#4）
2. **后续 PR1（P1）**：NotificationCenter 合并、Async executor 拆分、NotificationBell 实时刷新、SSE 心跳重构、token 转 Header、SSE 冗余包装清理
3. **后续 PR2（P2/P3）**：批量 insert、角色缓存、归档、分页上限、日志降级、规范文档更新等

## 2. 本次 PR 精确验收标准

### #1 channels 修复

- `NotificationHelper` 共 5 处 `publishEvent(new NotificationEvent(...))` 调用全部改用 10 参构造，第 10 个参数传 `template.getChannels()`
- `NotificationEvent` 的 9 参构造**保留**（仅 `NotificationEvent.of(...)` 快捷方法在用），但加 `@Deprecated` 警告注释
- **行为不变**：当模板未配置 `channels`（数据库该字段为 null 或空），`NotificationEvent.channels` 仍为 null，`ChannelDispatcher` 仍走"广播到所有 enabled"分支 — 100% 向后兼容

### #4 去重策略统一

- 在 `NotificationHelper` 抽出私有方法 `checkAndMarkDedup(String templateKey, Long bizId)` → 返回 `true` 表示需要跳过
- 该方法内部使用现有 60 秒内存 `GLOBAL_DEDUP` 策略（保持与原 `notifyUsers(4参)` 一致的行为）
- 所有 6 个重载在构造 userIds 之后、publishEvent 之前统一调用该方法
- `ScheduledNotificationService` 的 24 小时 DB 去重**不动**（其语义与 Helper 去重不同：前者是"同业务同类型 24 小时内不重发"，后者是"同一调用点 60 秒内不重发"）

### 代码约束

- **保持 Java 8 兼容**（项目 memory 约束）：不能用 `List.of()`、`Map.of()`、switch expression、var、text blocks、records
- **不新增依赖**
- **不改数据库 schema**
- **不改前端代码**
- **不改 `ChannelDispatcher` 的分发逻辑**

## 3. 技术方案概要（详见 DESIGN）

### #1 方案

将所有 `eventPublisher.publishEvent(new NotificationEvent(this, userIds, template.getType(), title, content, link, template.getBizType(), bizId, template.getPriority()))` 替换为：

```java
eventPublisher.publishEvent(new NotificationEvent(
    this, userIds, template.getType(), title, content, link,
    template.getBizType(), bizId, template.getPriority(),
    template.getChannels()   // ← 新增
));
```

共 5 处：NotificationHelper.java:118, 199, 241, 282, 344

### #4 方案

1. 将 `notifyUsers(4参)` 中的去重代码（222-227 + 246-250 行）抽出为私有方法：
   ```java
   /** 60 秒内同 templateKey + bizId 的去重检查；true 表示应跳过 */
   private boolean shouldSkipByDedup(String templateKey, Long bizId) { ... }
   private void markDedup(String templateKey, Long bizId) { ... }
   ```
2. 在所有 6 个重载的入口（userIds 集合构造完成、publishEvent 之前）调用：
   ```java
   if (shouldSkipByDedup(templateKey, bizId)) return;
   ...
   eventPublisher.publishEvent(...);
   markDedup(templateKey, bizId);
   ```

### 风险与回退

| 风险 | 缓解 |
|-----|------|
| #1 修复后，若数据库中已有模板配置了 `channels`，行为会从"广播所有渠道"变为"按配置精确分发" | 部署前需 `SELECT key, channels FROM sys_notification_template WHERE channels IS NOT NULL` 确认。当前假设字段全空 |
| #4 给 `notify(3参)` 加去重后，业务层连续重试的场景会被拦住 | 60s 窗口对重试场景足够友好；若误拦，业务方可改为使用不同的 bizId |
| 线程安全 | `GLOBAL_DEDUP` 已是 `ConcurrentHashMap`，`putIfAbsent` 语义天然幂等 |

## 4. 任务范围边界确认

- ✅ 本 PR 只动 `NotificationHelper.java` 一个文件
- ✅ 不动 `NotificationEvent.java`
- ✅ 不动 `NotificationEventListener.java`
- ✅ 不动 `NotificationChannelDispatcher.java`
- ✅ 不动 `NotificationTemplateRegistry.java`
- ✅ 不动任何前端代码
- ✅ 不动数据库

## 5. 最终共识

本 PR 的目标是**最小、安全、向后兼容**的 P0 修复。所有 P1/P2/P3 问题单独文档跟踪，本 PR 不涉及。
