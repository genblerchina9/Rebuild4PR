# 通知系统优化 — DESIGN

> 阶段2：Architect — 系统架构 → 模块设计 → 接口规范
> 日期：2026-04-09

## 1. 全局架构（现状 + 目标）

### 1.1 现状

```mermaid
flowchart LR
    BS[业务 Service] -->|notify| NH[NotificationHelper]
    NH -->|publishEvent 9param<br>channels=null| EVT[NotificationEvent]
    EVT -->|@Async 共享 auditLogExecutor| NEL[NotificationEventListener]
    NEL --> NCD[NotificationChannelDispatcher]
    NCD -->|channels null →<br>广播所有 enabled| IAC[InAppChannel]
    IAC --> NS[NotificationServiceImpl.pushToUser]
    NS --> WS[WebSocket 小程序]
    NS --> SSE[SseEmitterManager]
    NS --> RPS[Redis Pub/Sub sse:notify]

    WF[工作流模块] -.旁路.-> NCT[DefaultNotificationCenter] --> NCD

    style NH fill:#fdd
    style EVT fill:#fdd
    style NCT fill:#ffd
```

- 红色 = 本次 PR 改动点
- 黄色 = 并行入口（本次不动）

### 1.2 目标（本次 PR 后）

```mermaid
flowchart LR
    BS[业务 Service] -->|notify| NH[NotificationHelper<br>+ checkAndMarkDedup]
    NH -->|publishEvent 10param<br>channels=template.getChannels| EVT[NotificationEvent]
    EVT -->|@Async 共享 auditLogExecutor| NEL[NotificationEventListener]
    NEL --> NCD[NotificationChannelDispatcher]
    NCD -->|channels != null →<br>精确分发| IAC[InAppChannel]
    NCD -.channels == null → 广播.-> IAC
    IAC --> NS[NotificationServiceImpl.pushToUser]

    style NH fill:#dfd
    style EVT fill:#dfd
```

**变更点**：
1. `NotificationHelper` 5 处 publishEvent 改为 10 参构造
2. `NotificationHelper` 新增私有去重方法，6 个重载统一调用

**不变点**：
- `NotificationEvent` 签名（保留 9 参构造作为内部便捷）
- `NotificationChannelDispatcher` 分发逻辑（`channels == null` 时仍广播）
- 所有下游链路（Listener、Dispatcher、Channel、Service、WS/SSE/Redis）

## 2. 分层设计

本次 PR 不涉及分层调整，仅在 `NotificationHelper` 内部重构。

## 3. 核心组件变更

### 3.1 NotificationHelper 新增私有方法

```java
/**
 * 60 秒内同 templateKey + bizId 去重检查
 * @return true 表示应跳过本次发送
 */
private boolean shouldSkipByDedup(String templateKey, Long bizId) {
    if (bizId == null) {
        return false;  // 无业务 ID 的场景不做去重
    }
    String dedupKey = templateKey + ":" + bizId;
    long now = System.currentTimeMillis();
    Long lastSent = GLOBAL_DEDUP.get(dedupKey);
    if (lastSent != null && (now - lastSent) < 60_000L) {
        log.warn("通知幂等跳过: template={}, bizId={}, 距上次 {}ms",
                templateKey, bizId, (now - lastSent));
        return true;
    }
    return false;
}

/** 记录本次发送时间，并按需清理过期条目 */
private void markDedup(String templateKey, Long bizId) {
    if (bizId == null) return;
    String dedupKey = templateKey + ":" + bizId;
    GLOBAL_DEDUP.put(dedupKey, System.currentTimeMillis());
    if (GLOBAL_DEDUP.size() > 1000) {
        long cutoff = System.currentTimeMillis() - 60_000L;
        GLOBAL_DEDUP.entrySet().removeIf(e -> e.getValue() < cutoff);
    }
}
```

### 3.2 NotificationHelper 5 处 publishEvent 改动

全部统一为：

```java
eventPublisher.publishEvent(new NotificationEvent(
        this, userIds, template.getType(), title, content, link,
        template.getBizType(), bizId, template.getPriority(),
        template.getChannels()   // ← 新增：传递模板渠道配置
));
```

### 3.3 6 个重载的去重调用点

| 方法 | 调用点 | 说明 |
|------|-------|------|
| `notify(3)` → delegate 到 `notify(4)` | 无需改 | 委托调用 |
| `notify(4)` | 在解析 userIds 之前加去重检查（避免无效 DB 查询） | 改动 |
| `notify(5, extras)` | 在解析 userIds 之前加去重检查 | 改动 |
| `notifyUsers(4)` | 已有（改为调用新方法） | 改动 |
| `notifyUsers(5, customLink)` | 新增去重检查 | 改动 |
| `notifyUsers(5, extras)` → delegate 到 `notifyUsers(6)` | 无需改 | 委托调用 |
| `notifyUsers(6, customLink + extras)` | 新增去重检查 | 改动 |

## 4. 接口契约（不变）

`NotificationHelper` 的**公开 API 签名完全不变**。只是内部行为增强：
- 所有入口现在统一参与 60 秒去重
- 模板 `channels` 配置现在对所有入口生效

## 5. 数据流向

本次 PR 不涉及数据流向变更。模板从 DB 加载 → `NotificationTemplateRegistry` 缓存 → `NotificationHelper` 读取 → `NotificationEvent` 携带 → `Dispatcher` 消费。

## 6. 异常处理策略

- **模板不存在**：现有行为 `log.warn + return`（不变）
- **去重命中**：`log.warn + return`，不抛异常（不变）
- **角色解析失败**：现有行为 `log.warn` 并继续其他角色（不变）
- **发布事件失败**：由 Spring 自身 EventPublisher 处理（不变）

## 7. 兼容性分析

### 7.1 向后兼容性

| 场景 | 变更前 | 变更后 | 兼容 |
|------|-------|-------|------|
| 模板 channels 为 null | 广播所有 enabled 渠道 | 广播所有 enabled 渠道 | ✅ 完全一致 |
| 模板 channels = ["IN_APP"] | 广播所有（配置被忽略） | 仅 IN_APP 分发 | ⚠️ 行为修复（符合预期） |
| 业务层连续 2 次调用（< 60s） | `notifyUsers(4)` 拦截，其他不拦 | 全部拦截 | ⚠️ 语义收紧 |
| 业务层连续 2 次调用（> 60s） | 均通过 | 均通过 | ✅ 完全一致 |

### 7.2 部署前检查清单

1. 执行 SQL 检查线上是否有模板配置了 channels：
   ```sql
   SELECT template_key, channels
   FROM sys_notification_template
   WHERE channels IS NOT NULL AND channels != '[]' AND channels != '';
   ```
2. 若有结果 → 评估这些模板是否真的只希望走特定渠道；若不是（即预期是广播），需清空这些字段
3. 若为空 → 直接合入，行为无感变更

## 8. 测试策略

### 8.1 单元测试（推荐但非本次必需）

由于 `NotificationHelper` 无现有测试，本次 PR 不强制新增，但建议后续补充：
- 去重命中路径
- 去重未命中路径
- 同一 bizId 不同 templateKey 不互相影响
- null bizId 不参与去重

### 8.2 编译验证

```bash
export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH"
cd /d/Rebuild4PR/backend
mvn compile -q
```

### 8.3 冒烟测试（手动）

1. 启动后端，登录管理后台
2. 走一次合同提交/审批流程，确认通知能收到
3. 尝试在 60 秒内重复提交同一合同，确认第二次被去重日志拦截
4. 查看 `logs/backend.log` 搜索 `通知幂等跳过` 关键字

## 9. 后续 PR 规划（本次不做）

| PR | 范围 | 关联问题 |
|----|------|---------|
| PR2 | NotificationCenter 合并、Async executor 拆分、NotificationBell 订阅 SSE 刷新 | #2 #5 #7 #19 |
| PR3 | SSE 心跳改 ScheduledExecutorService、token 转 Authorization Header、SseRedisConfig 去 MessageListenerAdapter 包装 | #17 #18 #16 |
| PR4 | 批量 insert、角色缓存、NotificationController 动态配置商户类型 | #3 #6 #11 |
| PR5 | 归档策略、分页上限、日志降级、规范文档更新 | #8 #12 #13 #9 |
| PR6（功能迭代） | 用户通知偏好、多语言支持 | #14 #15 |
